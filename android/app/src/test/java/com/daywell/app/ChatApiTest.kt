package com.daywell.app

import com.daywell.app.core.network.ApiClient
import com.daywell.app.feature.chat.Question
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.net.InetSocketAddress
import java.util.concurrent.atomic.AtomicInteger

/** Local transport fixture, no provider credentials. @author lycalyc */
class ChatApiTest {
    @Test fun chatUsesSessionTokenAndOnlySessionFailureSignsOut() = runBlocking {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val codes = listOf(200, 503, 401).iterator()
        server.createContext("/api/v1/chat/messages") { request ->
            request.use {
                val valid = it.requestMethod == "POST" &&
                    it.requestHeaders.getFirst("Authorization") == "Bearer test-session" &&
                    it.requestBody.bufferedReader().readText() == """{"message":"Sleep?"}"""
                val code = if (valid) codes.next() else 400
                val data = """{"reply":"Fixture answer"}""".toByteArray()
                it.sendResponseHeaders(code, data.size.toLong())
                it.responseBody.write(data)
            }
        }
        server.start()
        try {
            val unauthorized = AtomicInteger()
            val api = ApiClient("http://127.0.0.1:${server.address.port}/api/v1/")
                .signedIn("test-session") { unauthorized.incrementAndGet() }.chat
            val question = Question("Sleep?")
            assertEquals("Fixture answer", api.ask(question).body()?.reply)
            assertEquals(503, api.ask(question).code())
            assertEquals(0, unauthorized.get())
            assertEquals(401, api.ask(question).code())
            assertEquals(1, unauthorized.get())
        } finally {
            server.stop(0)
        }
    }
}
