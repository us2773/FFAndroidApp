package com.example.ffandroidapp.api

import java.net.ServerSocket
import java.net.URLDecoder
import java.time.Instant
import kotlin.concurrent.thread
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.Assume.assumeTrue
import org.junit.rules.TemporaryFolder

class MeasurementApiTest {
    @get:Rule val temporary = TemporaryFolder()
    private val captured = Instant.parse("2026-12-09T17:55:00Z")
    private val response = """{"schema_version":"2.0","analysis_id":"a1","status":"succeeded","result":{"features":[],"summary":{"message":null,"advise":null}},"error":null,"metadata":{"pipeline":"daily"},"measurement":{"measurement_id":"a1","user_id":"u1","captured_at":"2026-12-09T17:55:00Z"}}"""

    private fun exchange(status: Int, body: String, test: suspend (MeasurementApi, () -> Pair<String, ByteArray>) -> Unit) = runBlocking {
        ServerSocket(0).use { server ->
            var header = ""
            var bytes = byteArrayOf()
            val worker = thread {
                server.accept().use { socket ->
                    val input = socket.getInputStream()
                    val text = StringBuilder()
                    while (!text.endsWith("\r\n\r\n")) {
                        val byte = input.read()
                        if (byte < 0) break
                        text.append(byte.toChar())
                    }
                    header = text.toString()
                    val length = header.split("\r\n").first { it.startsWith("Content-Length:", true) }.substringAfter(':').trim().toInt()
                    bytes = ByteArray(length)
                    var count = 0
                    while (count < length) { val n = input.read(bytes, count, length - count); if (n < 0) break; count += n }
                    val output = body.toByteArray(Charsets.UTF_8)
                    socket.getOutputStream().apply {
                        write("HTTP/1.1 $status Test\r\nContent-Length: ${output.size}\r\nConnection: close\r\n\r\n".toByteArray())
                        write(output); flush()
                    }
                }
            }
            try { test(MeasurementApi("http://127.0.0.1:${server.localPort}")) { header to bytes } }
            finally { worker.join(5000) }
        }
    }

    @Test fun `uploads video with user id and Japan time and reads result`() {
        val video = temporary.newFile().apply { writeBytes(byteArrayOf(0, 1, -1, 10, 13)) }
        exchange(200, response) { api, request ->
            val result = api.analyze(video, "u1", captured) as MeasurementResult.Response
            assertEquals("succeeded", result.body.status)
            assertEquals("a1", result.body.measurement?.measurementId)
            val (header, bytes) = request()
            val line = URLDecoder.decode(header.lineSequence().first(), "UTF-8")
            assertTrue(line.contains("/v2/analyses?user_id=u1&captured_at=2026-12-10T02:55:00+09:00"))
            assertTrue(header.contains("Content-Type: video/mp4", ignoreCase = true))
            assertArrayEquals(video.readBytes(), bytes)
        }
    }

    @Test fun `partial response is not interpreted as success status`() {
        val video = temporary.newFile().apply { writeText("video") }
        exchange(200, response.replace("\"succeeded\"", "\"partial\"").replace(
            "\"measurement\":{\"measurement_id\":\"a1\",\"user_id\":\"u1\",\"captured_at\":\"2026-12-09T17:55:00Z\"}", "\"measurement\":null")) { api, _ ->
            val result = api.analyze(video, "u1", captured) as MeasurementResult.Response
            assertEquals("partial", result.body.status)
            assertNull(result.body.measurement)
        }
    }

    @Test fun `http error status and invalid response remain distinct`() {
        val video = temporary.newFile().apply { writeText("video") }
        exchange(409, """{"status":"failed"}""") { api, _ ->
            assertEquals(MeasurementResult.HttpFailure(409, "failed"), api.analyze(video, "u1", captured))
        }
        exchange(200, """{"status":"succeeded"}""") { api, _ ->
            assertEquals(MeasurementResult.InvalidResponse(200), api.analyze(video, "u1", captured))
        }
    }

    @Test fun `empty video and blank user are rejected before sending`() = runBlocking {
        val video = temporary.newFile()
        assertEquals(MeasurementResult.InvalidInput, MeasurementApi("http://127.0.0.1").analyze(video, "u1", captured))
        video.writeText("video")
        assertEquals(MeasurementResult.InvalidInput, MeasurementApi("http://127.0.0.1").analyze(video, " ", captured))
    }

    @Test fun `connection failure remains distinct from HTTP error`() = runBlocking {
        val video = temporary.newFile().apply { writeText("video") }
        val port = ServerSocket(0).use { it.localPort }
        assertTrue(MeasurementApi("http://127.0.0.1:$port").analyze(video, "u1", captured) is MeasurementResult.NetworkFailure)
    }

    @Test fun `optional isolated server accepts streamed analysis`() = runBlocking {
        val baseUrl = System.getenv("MEASUREMENT_TEST_BASE_URL")
        val video = System.getenv("MEASUREMENT_TEST_VIDEO")
        val userId = System.getenv("MEASUREMENT_TEST_USER_ID")
        assumeTrue("Set isolated server, video and test user to run", !baseUrl.isNullOrBlank() && !video.isNullOrBlank() && !userId.isNullOrBlank())
        val result = MeasurementApi(baseUrl!!).analyze(java.io.File(video!!), userId!!, captured) as MeasurementResult.Response
        assertEquals(200, result.httpStatus)
        assertEquals("succeeded", result.body.status)
        assertEquals(userId, result.body.measurement?.userId)
        assertEquals(captured, Instant.parse(result.body.measurement?.capturedAt))
    }
}
