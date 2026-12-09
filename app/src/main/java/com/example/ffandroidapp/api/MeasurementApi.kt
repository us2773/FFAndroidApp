package com.example.ffandroidapp.api

import com.example.ffandroidapp.BuildConfig
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed interface MeasurementResult {
    data class Response(val httpStatus: Int, val body: AnalysisResponse) : MeasurementResult
    data class HttpFailure(val httpStatus: Int, val analysisStatus: String?) : MeasurementResult
    data class InvalidResponse(val httpStatus: Int) : MeasurementResult
    data class NetworkFailure(val cause: IOException) : MeasurementResult
    data object InvalidInput : MeasurementResult
}

class MeasurementApi(private val baseUrl: String = BuildConfig.API_BASE_URL) {
    /** Send the MP4 as a streaming request, without automatic retries. */
    suspend fun analyze(file: File, userId: String, capturedAt: Instant): MeasurementResult = withContext(Dispatchers.IO) {
        if (userId.isBlank() || !file.isFile || file.length() == 0L ||
            !(baseUrl.startsWith("https://") || baseUrl.startsWith("http://"))) return@withContext MeasurementResult.InvalidInput
        val time = DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(capturedAt.atZone(ZoneId.of("Asia/Tokyo")))
        val query = "user_id=${encode(userId)}&captured_at=${encode(time)}"
        var connection: HttpURLConnection? = null
        try {
            connection = URL(baseUrl.trimEnd('/') + "/v2/analyses?$query").openConnection() as HttpURLConnection
            connection.requestMethod = "POST"
            connection.connectTimeout = 10_000
            connection.readTimeout = 30 * 60 * 1_000
            connection.instanceFollowRedirects = false
            connection.doOutput = true
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("Content-Type", "video/mp4")
            connection.setFixedLengthStreamingMode(file.length())
            file.inputStream().use { input -> connection.outputStream.use { output -> input.copyTo(output) } }
            val httpStatus = connection.responseCode
            val body = (if (httpStatus in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (httpStatus !in 200..299) {
                MeasurementResult.HttpFailure(httpStatus, parseStatus(body))
            } else {
                val parsed = parseResponse(body)
                if (parsed == null) MeasurementResult.InvalidResponse(httpStatus)
                else MeasurementResult.Response(httpStatus, parsed)
            }
        } catch (e: IOException) {
            MeasurementResult.NetworkFailure(e)
        } catch (_: IllegalArgumentException) {
            MeasurementResult.InvalidInput
        } finally {
            connection?.disconnect()
        }
    }

    private fun encode(value: String) = URLEncoder.encode(value, Charsets.UTF_8.name())

    private fun parseStatus(body: String): String? = try {
        val value = JsonParser.parseString(body).asJsonObject.get("status")
        if (value != null && value.isJsonPrimitive && value.asJsonPrimitive.isString && value.asString in allowedStatuses) value.asString else null
    } catch (_: RuntimeException) { null }

    private fun parseResponse(body: String): AnalysisResponse? = try {
        val json = JsonParser.parseString(body).asJsonObject
        require(stringField(json, "schema_version") == "2.0")
        require(stringField(json, "analysis_id").isNotBlank())
        val status = stringField(json, "status")
        require(status in allowedStatuses && json.get("metadata")?.isJsonObject == true)
        if (status != "failed") {
            val result = json.get("result")?.asJsonObject ?: throw IllegalArgumentException()
            require(result.get("features")?.isJsonArray == true && result.get("summary")?.isJsonObject == true)
        }
        Gson().fromJson(json, AnalysisResponse::class.java)
    } catch (_: RuntimeException) { null }

    private fun stringField(json: JsonObject, key: String): String {
        val value = json.get(key) ?: throw IllegalArgumentException()
        require(value.isJsonPrimitive && value.asJsonPrimitive.isString)
        return value.asString
    }

    companion object { private val allowedStatuses = setOf("succeeded", "partial", "failed") }
}
