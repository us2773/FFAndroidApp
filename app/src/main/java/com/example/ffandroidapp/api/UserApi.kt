package com.example.ffandroidapp.api

import com.google.gson.JsonObject
import com.google.gson.JsonParser

data class UserIdentity(val userId: String, val name: String)

sealed interface UserResult<out T> {
    data class Success<T>(val value: T) : UserResult<T>
    data object Duplicate : UserResult<Nothing>
    data object InvalidName : UserResult<Nothing>
    data class Failure(val message: String) : UserResult<Nothing>
}

class UserApi(private val client: ApiClient = ApiClient()) {
    suspend fun list(): UserResult<List<UserIdentity>> = when (val response = client.get("/v2/users", JsonObject::class.java)) {
        is ApiResult.Success -> try {
            val array = response.value.getAsJsonArray("users") ?: throw IllegalArgumentException()
            UserResult.Success(array.map { parseUser(it.asJsonObject) })
        } catch (_: Exception) { UserResult.Failure("ユーザ一覧を読み取れませんでした") }
        else -> failure(response)
    }

    /** Refresh before registering; never send a registration if the duplicate check fails. */
    suspend fun register(rawName: String): UserResult<UserIdentity> {
        val name = rawName.trim()
        if (name.isEmpty() || name.codePointCount(0, name.length) > 100) return UserResult.InvalidName
        when (val users = list()) {
            is UserResult.Success -> if (users.value.any { it.name == name }) return UserResult.Duplicate
            is UserResult.Failure -> return users
            else -> return UserResult.Failure("ユーザ一覧を確認できませんでした")
        }
        return when (val response = client.postJson("/v2/users", mapOf("name" to name, "allow_duplicate" to false), JsonObject::class.java)) {
            is ApiResult.Success -> try { UserResult.Success(parseUser(response.value)) }
                catch (_: Exception) { UserResult.Failure("登録結果を読み取れませんでした") }
            is ApiResult.HttpError -> if (response.statusCode == 409 && duplicateCode(response.body)) UserResult.Duplicate else failure(response)
            else -> failure(response)
        }
    }

    private fun parseUser(json: JsonObject): UserIdentity {
        fun field(key: String): String {
            val value = json.get(key) ?: throw IllegalArgumentException()
            require(value.isJsonPrimitive && value.asJsonPrimitive.isString && value.asString.isNotBlank())
            return value.asString
        }
        return UserIdentity(field("user_id"), field("name"))
    }

    private fun duplicateCode(body: String): Boolean = try {
        JsonParser.parseString(body).asJsonObject.getAsJsonObject("error").get("code").asString == "USER_NAME_EXISTS"
    } catch (_: Exception) { false }

    private fun failure(result: ApiResult<*>): UserResult.Failure = when (result) {
        is ApiResult.HttpError -> UserResult.Failure("サーバエラー（HTTP ${result.statusCode}）")
        is ApiResult.NetworkError -> UserResult.Failure("サーバに接続できませんでした")
        is ApiResult.InvalidResponse -> UserResult.Failure("サーバの応答を読み取れませんでした")
        else -> UserResult.Failure("ユーザ情報を取得できませんでした")
    }
}
