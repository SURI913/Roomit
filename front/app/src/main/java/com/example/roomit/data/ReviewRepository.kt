package com.example.roomit.data

import com.example.roomit.data.remote.Envelope
import retrofit2.http.*

internal data class Review(
    val reviewId: Long, val userId: Long, val userName: String,
    val rating: Int, val content: String,
)
internal data class ReviewSummary(val reviewCount: Int, val averageRating: Double)
internal data class ReviewPage(val items: List<Review>, val totalCount: Int)
internal data class ReviewBody(val rating: Int, val content: String)

private const val PATH = "products/{productId}/reviews"

internal interface ReviewApi {
    @GET("products/{productId}")
    suspend fun summary(@Path("productId") product: Long): Envelope<ReviewSummary>

    @GET(PATH)
    suspend fun list(@Path("productId") product: Long, @Query("page") page: Int,
        @Query("size") size: Int): Envelope<ReviewPage>

    @POST(PATH)
    suspend fun create(@Header("Authorization") auth: String, @Path("productId") product: Long,
        @Body body: ReviewBody): Envelope<Review>

    @PUT("$PATH/{id}")
    suspend fun update(@Header("Authorization") auth: String, @Path("productId") product: Long,
        @Path("id") id: Long, @Body body: ReviewBody): Envelope<Review>

    @DELETE("$PATH/{id}")
    suspend fun delete(@Header("Authorization") auth: String, @Path("productId") product: Long,
        @Path("id") id: Long)
}

internal class ReviewRepository(private val api: ReviewApi, private val session: Session) {
    private val auth get() = "Bearer ${session.token}"

    suspend fun summary(product: Long) = checkNotNull(api.summary(product).data)

    fun isMine(review: Review) = review.userId == session.userId

    suspend fun page(product: Long, page: Int, size: Int = 20) =
        checkNotNull(api.list(product, page, size).data)

    suspend fun mine(product: Long): Review? {
        val user = checkNotNull(session.userId)
        var number = 1
        do {
            val result = page(product, number, 100)
            result.items.firstOrNull { it.userId == user }?.let { return it }
            if (result.items.isEmpty() || number * 100 >= result.totalCount) return null
            number++
        } while (true)
    }

    suspend fun save(product: Long, id: Long?, rating: Int, content: String): Review {
        val body = ReviewBody(rating, content.trim())
        require(rating in 1..5 && body.content.length in 1..1000)
        return checkNotNull(if (id == null) api.create(auth, product, body).data
            else api.update(auth, product, id, body).data)
    }

    suspend fun delete(product: Long, id: Long) = api.delete(auth, product, id)
}
