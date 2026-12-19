package com.daywell.app

import com.daywell.app.core.model.LoginRequest
import com.daywell.app.core.model.LoginResponse
import com.daywell.app.core.network.ApiClient
import com.daywell.app.feature.auth.isUsable
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.net.InetSocketAddress
import java.time.Instant
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.atomic.AtomicInteger

/** @author A */
class AuthTest {
    @Test
    fun sessionRequiresTokenAndFutureExpiry() {
        val now = Instant.parse("2026-01-01T00:00:00Z")
        assertTrue(LoginResponse("test", "2026-01-01T08:00:01+08:00").isUsable(now))
        assertFalse(LoginResponse("test", now.toString()).isUsable(now))
        assertFalse(LoginResponse("test", "invalid").isUsable(now))
        assertFalse(LoginResponse("", now.plusSeconds(1).toString()).isUsable(now))
    }

    @Test
    fun loginIsAnonymousAndProtectedCallsStayBoundToTheirOriginalAccount() = runBlocking {
        val requests = LinkedBlockingQueue<Pair<String, String?>>()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/api/v1/") { exchange ->
            exchange.use {
                requests.add(it.requestURI.path to it.requestHeaders.getFirst("Authorization"))
                it.sendResponseHeaders(if (it.requestURI.path.endsWith("/logout")) 204 else 401, -1)
            }
        }
        server.start()
        try {
            val client = ApiClient("http://127.0.0.1:${server.address.port}/api/v1/")
            val unauthorized = AtomicInteger()
            val first = client.signedIn("first") { unauthorized.incrementAndGet() }
            val second = client.signedIn("second") { fail("Wrong account notified") }
            assertEquals(401, first.auth.login(LoginRequest("user@example.com", "sample")).code())
            assertEquals(0, unauthorized.get())
            assertEquals(401, first.records.getRecord(1).code())
            assertEquals(1, unauthorized.get())
            assertEquals(204, second.auth.logout().code())
            assertEquals("/api/v1/auth/login" to null, requests.poll())
            assertEquals("/api/v1/records/1" to "Bearer first", requests.poll())
            assertEquals("/api/v1/auth/logout" to "Bearer second", requests.poll())
        } finally {
            server.stop(0)
        }
    }
}
