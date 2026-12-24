package com.example.roomit

import com.example.roomit.data.*
import kotlinx.coroutines.runBlocking
import okhttp3.*
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.*
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class ReviewRepositoryTest {
    @Test fun reviewLifecycle() = runBlocking {
        val calls = mutableListOf<String>()
        val bodies = mutableListOf<String>()
        var mine: String? = null
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            val request = chain.request()
            calls.add(request.method + " " + request.url.encodedPath)
            if (request.method != "GET") check(request.header("Authorization") == "Bearer test")
            val data = if (request.url.encodedPath == "/products/9") {
                """{"reviewCount":101,"averageRating":4.6}"""
            } else when (request.method) {
                "GET" -> {
                    val other = """{"reviewId":7,"userId":1,"userName":"동명","rating":2,"content":"다른 글"}"""
                    val second = request.url.queryParameter("page") == "2"
                    val rows = if (second) mine.orEmpty() else List(100) { other }.joinToString()
                    val total = if (mine == null) 100 else 101
                    """{"items":[$rows],"totalCount":$total}"""
                }
                "DELETE" -> {
                    mine = null
                    null
                }
                else -> {
                    val body = Buffer().also { request.body!!.writeTo(it) }.readUtf8()
                    bodies.add(body)
                    mine = """{"reviewId":8,"userId":2,"userName":"동명",""" + body.drop(1)
                    mine
                }
            }
            val status = when (request.method) {
                "DELETE" -> 204
                "POST" -> 201
                else -> 200
            }
            Response.Builder().request(request).protocol(Protocol.HTTP_1_1).code(status).message("OK")
                .body((if (data == null) "" else """{"data":$data}""").toResponseBody()).build()
        }.build()
        val api = Retrofit.Builder().baseUrl("http://localhost/").client(client)
            .addConverterFactory(GsonConverterFactory.create()).build().create(ReviewApi::class.java)
        val repo = ReviewRepository(api, Session("동명", "", "test", 2))
        assertNull(repo.mine(9))
        repo.save(9, null, 5, " 좋아요 ")
        val saved = checkNotNull(repo.mine(9))
        assertEquals(ReviewSummary(101, 4.6), repo.summary(9))
        assertTrue(repo.isMine(saved))
        assertFalse(repo.isMine(saved.copy(userId = 1)))
        assertEquals("좋아요", saved.content)
        repo.save(9, saved.reviewId, 4, "수정")
        assertEquals(4, repo.mine(9)?.rating)
        repo.delete(9, saved.reviewId)
        assertNull(repo.mine(9))
        assertEquals(listOf("POST /products/9/reviews", "PUT /products/9/reviews/8",
            "DELETE /products/9/reviews/8"), calls.filterNot { it.startsWith("GET") })
        assertEquals(listOf("""{"rating":5,"content":"좋아요"}""", """{"rating":4,"content":"수정"}"""), bodies)
    }
}
