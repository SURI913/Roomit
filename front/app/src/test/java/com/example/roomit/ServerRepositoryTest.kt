package com.example.roomit

import com.example.roomit.data.ServerRepository
import com.example.roomit.data.ProductRepository
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class ServerRepositoryTest {
    @Test fun arProductDownloadsBinaryOnlyWhenRequested() = runBlocking {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val glb = java.nio.ByteBuffer.allocate(40).order(java.nio.ByteOrder.LITTLE_ENDIAN)
            .putInt(0x46546C67).putInt(2).putInt(40).putInt(20).putInt(0x4E4F534A)
            .put("""{"asset":{}}        """.toByteArray()).array()
        val requests = mutableListOf<String>()
        server.createContext("/") { exchange ->
            val path = exchange.requestURI.path
            requests += path
            val bytes = when (path) {
                "/categories" -> """{"status":200,"data":[]}""".toByteArray()
                "/products/77/model" -> glb
                "/products/78/model" -> "invalid".toByteArray()
                else -> """{"status":200,"data":{"totalCount":2,"items":[
                    {"id":77,"name":"램프","categoryName":"조명","arSupported":true,"modelAssetUrl":"models/new.glb","height":48},
                    {"id":78,"name":"책상","categoryName":"가구","arSupported":false,"modelAssetUrl":"models/old.glb"}
                ]}}""".toByteArray()
            }
            exchange.sendResponseHeaders(200, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        server.start()
        try {
            val repo = ServerRepository("http://127.0.0.1:${server.address.port}/")
            repo.loadCatalog()
            val catalog = ProductRepository(repo)
            assertEquals("models/new.glb", catalog.product(77)?.modelAsset)
            assertEquals(0.48f, catalog.product(77)?.heightMeters)
            assertNull(catalog.product(78)?.modelAsset)
            assertEquals("models/new.glb", catalog.search("램프")?.first()?.modelAsset)
            assertFalse(requests.any { it.endsWith("/model") })
            assertArrayEquals(glb, catalog.getModel(77))
            assertEquals("/products/77/model", requests.last())
            assertTrue(runCatching { repo.getModel(78) }.exceptionOrNull() is com.example.roomit.data.ServerError)
        } finally {
            server.stop(0)
        }
    }

    @Test fun sessionAndCatalog() {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val requests = mutableListOf<String>()
        server.createContext("/") { exchange ->
            requests += "${exchange.requestMethod} ${exchange.requestURI} ${exchange.requestHeaders.getFirst("Authorization")}"
            val body = exchange.requestBody.bufferedReader().readText()
            val data = when (exchange.requestURI.path) {
                "/ai/interior-recommend" -> {
                    requests += body
                    """{"summary":"추천 설명","items":[{"productId":2},{"productId":1}]}"""
                }
                "/users/me" -> if (exchange.requestMethod == "PUT") body
                    else """{"name":"테스트유저","email":"test@example.com"}"""
                "/categories" -> """[{"name":"가구","children":[{"name":"책상","id":15,"children":[{"id":117,"name":"일반 책상","children":[]}]}]}]"""
                "/products/search" -> {
                    val id = if ("page=1" in exchange.requestURI.query) 3 else 4
                    """{"items":[{"id":$id,"name":"검색 상품","categoryId":117,"categoryName":"일반 책상","price":10000}],"totalCount":2}"""
                }
                "/products" -> {
                    val id = if ("page=1" in exchange.requestURI.query) 1 else 2
                    val image = if (id == 1) "/images/products/31.png" else ""
                    """{"items":[{"id":$id,"imageUrl":"$image","name":"상품","categoryId":117,"categoryName":"일반 책상","price":12000}],"totalCount":2}"""
                }
                else -> """{"name":"테스트","email":"test@example.com","token":"example"}"""
            }
            val status = when {
                exchange.requestURI.path == "/auth/signup" && body.contains("\"taken\"") -> 400
                exchange.requestHeaders.getFirst("Authorization") == "Bearer expired" -> 401
                exchange.requestHeaders.getFirst("Authorization") == "Bearer retry" -> 503
                exchange.requestMethod == "DELETE" -> 204
                exchange.requestURI.path == "/ai/interior-recommend" -> 200
                !body.contains("loginId") && exchange.requestMethod == "POST" -> 400
                exchange.requestURI.path == "/auth/signup" -> 201
                else -> 200
            }
            val bytes = if (status == 400 && body.contains("\"taken\"")) {
                """{"status":400,"data":null,"error":{"message":"이미 사용 중인 아이디입니다"}}""".toByteArray()
            } else """{"status":$status,"data":$data}""".toByteArray()
            exchange.sendResponseHeaders(status, if (status == 204) -1L else bytes.size.toLong())
            exchange.responseBody.use { if (status != 204) it.write(bytes) }
        }
        server.start()
        try {
            runBlocking {
                val origin = "http://127.0.0.1:${server.address.port}"
                val repo = ServerRepository("$origin/")
                val duplicate = runCatching {
                    repo.signup("taken", "sample", "테스트", "test@example.com")
                }.exceptionOrNull()
                assertTrue(duplicate is com.example.roomit.data.ServerError && duplicate.isDuplicateLoginId)
                assertEquals(listOf("POST /auth/signup null"), requests)
                repo.signup("test", "sample", "테스트", "test@example.com")
                val session = repo.login("test", "sample")
                val restored = requireNotNull(repo.restore(session.token))
                assertEquals("GET /users/me Bearer example", requests.last())
                assertEquals("테스트유저", restored.name)
                assertEquals(session.token, restored.token)
                val updated = repo.updateProfile(session.token, "새이름", "new@example.com")
                assertEquals("PUT /users/me Bearer example", requests.last())
                assertEquals("새이름", updated.name)
                assertEquals("new@example.com", updated.email)
                assertEquals(session.token, updated.token)
                assertNull(repo.restore("expired"))
                assertTrue(runCatching { repo.restore("retry") }.isFailure)
                repo.loadCatalog()
                assertEquals(listOf(1L, 2L), repo.getProducts().map { it.id })
                assertEquals("테이블·책상", repo.getProducts().first().category)
                assertEquals("$origin/images/products/31.png", repo.getProducts().first().imageUrl)
                assertEquals("$origin/images/products/2.png", repo.getProducts().last().imageUrl)
                val products = ProductRepository(repo)
                val before = requests.size
                assertNull(products.search("   "))
                val matches = requireNotNull(products.search(" 책상 "))
                assertEquals(listOf(3L, 4L), matches.map { it.id })
                assertEquals("테이블·책상", matches.first().category)
                assertEquals(matches.first(), products.product(3L))
                assertEquals(listOf(1L, 2L), products.products.map { it.id })
                assertEquals((1..2).map {
                    "GET /products/search?q=%EC%B1%85%EC%83%81&page=$it&size=100 null"
                }, requests.drop(before))
                val prefs = com.example.roomit.ui.preferences.PreferenceFlowViewModel(androidx.lifecycle.SavedStateHandle())
                prefs.space = "거실"
                prefs.roomSize = "10평"
                prefs.toggleStyle("모던")
                prefs.toggleNeed("테이블·책상")
                prefs.budget = com.example.roomit.data.BudgetRange.LOW
                val result = products.recommend(requireNotNull(prefs.recommendationRequest()))
                assertEquals("POST /ai/interior-recommend null", requests[requests.lastIndex - 1])
                val expected = """{"roomType":"거실","roomSize":"10평","styleTags":["모던"],
                    "furnitureNeeds":["테이블","책상"],"budgetMin":0,"budgetMax":100000}"""
                assertEquals(com.google.gson.JsonParser.parseString(expected), com.google.gson.JsonParser.parseString(requests.last()))
                assertEquals("추천 설명", result.summary)
                assertEquals(listOf(2L, 1L), result.products.map { it.id })
                assertTrue(repo.logout(session))
                assertEquals("DELETE /auth/logout Bearer example", requests.last())
            }
        } finally {
            server.stop(0)
        }
    }
}
