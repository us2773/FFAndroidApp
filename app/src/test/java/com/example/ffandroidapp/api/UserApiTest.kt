package com.example.ffandroidapp.api

import java.net.ServerSocket
import java.net.SocketException
import kotlin.concurrent.thread
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class UserApiTest {
    private fun server(handler: (String, String) -> Pair<Int, String>, block: suspend (UserApi) -> Unit) = runBlocking {
        val server = ServerSocket(0)
        val worker = thread {
            try {
                while (!server.isClosed) server.accept().use { socket ->
                    val input = socket.getInputStream()
                    val header = StringBuilder()
                    while (!header.endsWith("\r\n\r\n")) {
                        val byte = input.read()
                        if (byte < 0) break
                        header.append(byte.toChar())
                    }
                    val lines = header.toString().split("\r\n")
                    val method = lines.first().substringBefore(' ')
                    val length = lines.firstOrNull { it.startsWith("Content-Length:", true) }
                        ?.substringAfter(':')?.trim()?.toInt() ?: 0
                    val requestBody = ByteArray(length)
                    var read = 0
                    while (read < length) { val n = input.read(requestBody, read, length - read); if (n < 0) break; read += n }
                    val (status, body) = handler(method, requestBody.toString(Charsets.UTF_8))
                    val bytes = body.toByteArray(Charsets.UTF_8)
                    socket.getOutputStream().apply {
                        write("HTTP/1.1 $status Test\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n".toByteArray())
                        write(bytes); flush()
                    }
                }
            } catch (_: SocketException) { }
        }
        try { block(UserApi(ApiClient("http://127.0.0.1:${server.localPort}"))) }
        finally { server.close(); worker.join(5000) }
    }

    @Test fun `empty list and registration send valid JSON`() {
        var sent = ""
        server({ method, body ->
            if (method == "GET") 200 to """{"users":[]}"""
            else { sent = body; 201 to """{"user_id":"u1","name":"田中"}""" }
        }) { api ->
            assertEquals(emptyList<UserIdentity>(), (api.list() as UserResult.Success).value)
            assertEquals(UserIdentity("u1", "田中"), (api.register(" 田中 ") as UserResult.Success).value)
            assertTrue(sent.contains("田中")); assertTrue(sent.contains("\"allow_duplicate\":false"))
        }
    }

    @Test fun `existing name never sends registration`() {
        var posts = 0
        server({ method, _ ->
            if (method == "POST") posts++
            200 to """{"users":[{"user_id":"u1","name":"田中"}]}"""
        }) { api -> assertEquals(UserResult.Duplicate, api.register("田中")); assertEquals(0, posts) }
    }

    @Test fun `failed duplicate check never sends registration`() {
        var posts = 0
        server({ method, _ -> if (method == "POST") posts++; 500 to "{}" }) { api ->
            assertTrue(api.register("田中") is UserResult.Failure); assertEquals(0, posts)
        }
    }

    @Test fun `server duplicate after precheck is reported`() {
        server({ method, _ -> if (method == "GET") 200 to """{"users":[]}""" else 409 to """{"error":{"code":"USER_NAME_EXISTS"}}""" }) { api ->
            assertEquals(UserResult.Duplicate, api.register("田中"))
        }
    }

    @Test fun `malformed or missing user fields fail safely`() {
        for (body in listOf("{}", """{"users":[{"name":"田中"}]}""", "not json")) {
            server({ _, _ -> 200 to body }) { api -> assertTrue(api.list() is UserResult.Failure) }
        }
    }

    @Test fun `connection failure is reported`() = runBlocking {
        val port = ServerSocket(0).use { it.localPort }
        assertTrue(UserApi(ApiClient("http://127.0.0.1:$port")).list() is UserResult.Failure)
    }
}
