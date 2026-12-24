package com.example.roomit

import com.example.roomit.data.ServerRepository
import com.example.roomit.data.remote.*
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class PushRegistrationTest {
    @Test fun stockNotificationTargetsOnlyValidProducts() {
        assertEquals(12L, stockProductId("LOW_STOCK", "12"))
        assertEquals(34L, stockProductId("OUT_OF_STOCK", "34"))
        assertNull(stockProductId("OTHER", "12"))
        assertNull(stockProductId("LOW_STOCK", "0"))
        assertNull(stockProductId("OUT_OF_STOCK", "invalid"))
        assertNull(stockProductId("LOW_STOCK", null))
    }

    @Test fun registrationAndWishlistUseAuthenticatedEndpoints() = runBlocking {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val calls = java.util.concurrent.CopyOnWriteArrayList<String>()
        server.createContext("/") { exchange ->
            val body = exchange.requestBody.bufferedReader().use { it.readText() }
            if (exchange.requestHeaders.getFirst("Authorization") == "Bearer fake-session") {
                calls.add("${exchange.requestMethod} ${exchange.requestURI.path} $body".trim())
            }
            val json = when (exchange.requestURI.query?.substringAfter("page=")) {
                "1" -> """{"status":200,"data":{"items":[{"productId":12}],"totalCount":2}}"""
                "2" -> """{"status":200,"data":{"items":[{"productId":34}],"totalCount":2}}"""
                else -> "{}"
            }.toByteArray()
            exchange.sendResponseHeaders(200, json.size.toLong())
            exchange.responseBody.use { it.write(json) }
        }
        server.start()
        try {
            val url = "http://127.0.0.1:${server.address.port}/"
            val api = RetrofitClient.create(url).create(RoomitService::class.java)
            assertTrue(api.registerDevice("Bearer fake-session", DeviceRegistration("fake-device")).isSuccessful)
            val repo = ServerRepository(url)
            assertEquals(listOf(12L, 34L), repo.wishes("fake-session"))
            repo.setWish("fake-session", 12, true)
            repo.setWish("fake-session", 12, false)
            assertEquals(listOf(
                """PUT /users/me/device-token {"fcmToken":"fake-device"}""",
                "GET /wishes", "GET /wishes",
                """POST /wishes {"productId":12}""", "DELETE /wishes/12"
            ), calls)
        } finally {
            server.stop(0)
        }
    }
}