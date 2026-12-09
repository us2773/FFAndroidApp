package com.example.ffandroidapp.api

import java.net.ServerSocket
import kotlin.concurrent.thread
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class SampleAnalysisApiTest {
    @Test fun `sample request sends delay and parses response`() = runBlocking {
        val body = """{"schema_version":"2.0","analysis_id":"a","status":"succeeded","result":{"features":[{"id":"f","label":"Feature","value":2.18,"describe":null,"error":null}],"summary":{"message":null,"advise":null}},"error":null,"metadata":{"pipeline":"daily","analysis_version":"sample","parameter_set_id":null},"measurement":{"measurement_id":"a","user_id":"u","captured_at":"2026-12-01T00:00:00Z"}}"""
        withServer(200, body) { url, request ->
            val result = SampleAnalysisApi(ApiClient(url)).analyze(3) as ApiResult.Success
            assertEquals("POST /v2/sample-analyses?delay_seconds=3 HTTP/1.1", request())
            assertEquals("a", result.value.measurement?.measurementId)
            assertEquals(2.18, result.value.result!!.features.single().value!!, 0.001)
        }
    }

    @Test fun `http errors remain distinguishable`() = runBlocking {
        withServer(404, """{"error":{"code":"SAMPLE_MEASUREMENT_NOT_FOUND"}}""") { url, _ ->
            val result = SampleAnalysisApi(ApiClient(url)).analyze() as ApiResult.HttpError
            assertEquals(404, result.statusCode)
            assertTrue(result.body.contains("SAMPLE_MEASUREMENT_NOT_FOUND"))
        }
    }

    private suspend fun withServer(status: Int, body: String, block: suspend (String, () -> String) -> Unit) {
        ServerSocket(0).use { server ->
            var requestLine = ""
            val worker = thread {
                server.accept().use { socket ->
                    val reader = socket.getInputStream().bufferedReader()
                    requestLine = reader.readLine()
                    while (!reader.readLine().isNullOrEmpty()) { }
                    val bytes = body.toByteArray()
                    socket.getOutputStream().apply {
                        write("HTTP/1.1 $status Test\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n".toByteArray())
                        write(bytes)
                        flush()
                    }
                }
            }
            try { block("http://127.0.0.1:${server.localPort}") { requestLine } }
            finally { worker.join(5000) }
        }
    }

    @Test fun `delay outside server limits is rejected`() = runBlocking {
        for (delay in listOf(-1, 301)) {
            try {
                SampleAnalysisApi(ApiClient("http://127.0.0.1")).analyze(delay)
                fail("Expected invalid delay to be rejected")
            } catch (_: IllegalArgumentException) { }
        }
    }
}
