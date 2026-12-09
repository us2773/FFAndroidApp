package com.example.ffandroidapp.api

import com.example.ffandroidapp.BuildConfig
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** HTTP errors and connection errors remain distinct for callers. */
sealed interface ApiResult<out T> {
    data class Success<T>(val value: T, val statusCode: Int) : ApiResult<T>
    data class HttpError(val statusCode: Int, val body: String) : ApiResult<Nothing>
    data class NetworkError(val cause: IOException) : ApiResult<Nothing>
    data class InvalidResponse(val cause: Exception) : ApiResult<Nothing>
}

class ApiClient(
    private val baseUrl: String = BuildConfig.API_BASE_URL,
    private val gson: Gson = Gson(),
) {
    /** Executes off the main thread. The timeout includes the server's requested wait. */
    suspend fun <T> post(path: String, responseType: Class<T>, readTimeoutMillis: Int): ApiResult<T> =
        request("POST", path, responseType, readTimeoutMillis)

    suspend fun <T> get(path: String, responseType: Class<T>): ApiResult<T> =
        request("GET", path, responseType, 30_000)

    suspend fun <T> postJson(path: String, payload: Any, responseType: Class<T>): ApiResult<T> =
        request("POST", path, responseType, 30_000, gson.toJson(payload))

    private suspend fun <T> request(method: String, path: String, responseType: Class<T>, readTimeoutMillis: Int, json: String? = null): ApiResult<T> =
        withContext(Dispatchers.IO) {
            require(baseUrl.startsWith("https://") || baseUrl.startsWith("http://")) {
                "Set api.baseUrl in local.properties to an HTTP(S) base URL"
            }
            require(path.startsWith("/") && !path.startsWith("//"))
            require(readTimeoutMillis > 0)
            var connection: HttpURLConnection? = null
            try {
                connection = URL(baseUrl.trimEnd('/') + path).openConnection() as HttpURLConnection
                connection.requestMethod = method
                connection.connectTimeout = 10_000
                connection.readTimeout = readTimeoutMillis
                connection.setRequestProperty("Accept", "application/json")
                if (json != null) {
                    connection.doOutput = true
                    connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    connection.outputStream.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                }
                val status = connection.responseCode
                if (status !in 200..299) {
                    ApiResult.HttpError(status, connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty())
                } else {
                    val body = connection.inputStream.bufferedReader().use { it.readText() }
                    try {
                        val value = gson.fromJson(body, responseType)
                            ?: throw IllegalArgumentException("Empty JSON response")
                        ApiResult.Success(value, status)
                    } catch (e: RuntimeException) {
                        ApiResult.InvalidResponse(e)
                    }
                }
            } catch (e: IOException) {
                ApiResult.NetworkError(e)
            } finally {
                connection?.disconnect()
            }
        }
}
