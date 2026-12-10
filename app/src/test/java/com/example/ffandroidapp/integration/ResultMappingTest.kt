package com.example.ffandroidapp.integration

import com.example.ffandroidapp.api.AnalysisResponse
import com.example.ffandroidapp.api.ApiClient
import com.example.ffandroidapp.api.ApiResult
import com.example.ffandroidapp.ui.integration.loadResultPages
import com.example.ffandroidapp.ui.integration.mapResults
import com.example.ffandroidapp.ui.result.ResultMode
import com.google.gson.Gson
import com.google.gson.JsonParser
import org.junit.Assert.*
import org.junit.Test
import java.net.ServerSocket
import kotlin.concurrent.thread
import kotlinx.coroutines.runBlocking

class ResultMappingTest {
    private val analysis = Gson().fromJson("""{"schema_version":"2.0","analysis_id":"a","status":"succeeded","result":{"features":[{"id":"AU05_trend_mean","value":0.4}],"summary":{}},"metadata":{},"measurement":{"measurement_id":"m","user_id":"u","captured_at":"2026-12-01T00:00:00Z"}}""", AnalysisResponse::class.java)

    @Test fun `initial measurement maps to initial page and omits missing baseline`() {
        val json = JsonParser.parseString("""{"measurement_id":"m","previous":null,"baseline":null}""").asJsonObject
        val result = mapResults(analysis, json)
        assertTrue(result.pages.single().initial)
        assertEquals("AU05_trend_mean", result.pages.single().features.single().id)
        assertNull(result.pages.single().features.single().reference)
        assertTrue(result.failedComparisons.isEmpty())
    }

    @Test fun `comparison response carries descriptions and preserves independent failures`() {
        val json = JsonParser.parseString("""{"measurement_id":"m","previous":{"status":"succeeded","features":[{"id":"AU05_trend_mean","reference":0.5,"target":0.4,"describe":"前回より変化"}]},"baseline":{"status":"failed","error":{"message":"値が不正"}}}""").asJsonObject
        val result = mapResults(analysis, json)
        assertEquals(2, result.pages.size)
        assertEquals("前回より変化", result.pages[0].features.single().description)
        assertEquals(0.5, result.pages[0].features.single().reference!!, 0.001)
        assertEquals(ResultMode.Baseline, result.pages[1].mode)
        assertEquals("値が不正", result.pages[1].error)
        assertEquals(listOf("baseline"), result.failedComparisons)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `missing comparison fields are not mistaken for first measurement`() {
        mapResults(analysis, JsonParser.parseString("""{"measurement_id":"m","baseline":null}""").asJsonObject)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `comparison for a different measurement is rejected`() {
        mapResults(analysis, JsonParser.parseString("""{"measurement_id":"other","previous":null,"baseline":null}""").asJsonObject)
    }

    @Test fun `measurement identity is used to load and map comparison response`() = runBlocking {
        val body = """{"measurement_id":"m","previous":{"status":"succeeded","features":[{"id":"AU05_trend_mean","reference":0.5,"target":0.4,"describe":"前回より変化"}]},"baseline":null}"""
        ServerSocket(0).use { server ->
            var request = ""
            val worker = thread {
                server.accept().use { socket ->
                    val reader = socket.getInputStream().bufferedReader()
                    request = reader.readLine()
                    while (!reader.readLine().isNullOrEmpty()) { }
                    val bytes = body.toByteArray(Charsets.UTF_8)
                    socket.getOutputStream().apply {
                        write("HTTP/1.1 200 OK\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n".toByteArray())
                        write(bytes)
                        flush()
                    }
                }
            }
            try {
                val result = loadResultPages(ApiClient("http://127.0.0.1:${server.localPort}"), analysis) as ApiResult.Success
                assertEquals("GET /v2/users/u/measurements/m/comparisons HTTP/1.1", request)
                assertEquals("前回より変化", result.value.pages.single().features.single().description)
            } finally { worker.join(5000) }
        }
    }
}
