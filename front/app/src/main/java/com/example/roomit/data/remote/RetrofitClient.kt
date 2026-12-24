package com.example.roomit.data.remote

import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*

internal class Credentials(val loginId: String, val password: String)
internal class Registration(val loginId: String, val password: String, val name: String, val email: String)
internal class Envelope<T>(val status: Int, val data: T?)
internal class ProfileUpdate(val name: String, val email: String)
internal class Profile(val name: String?, val email: String?, val token: String?, val userId: Long? = null)
internal class Category(val id: Long, val name: String, val children: List<Category>)
internal class ProductPage(val items: List<Item>, val totalCount: Int)
internal class Item(
    val id: Long, val name: String, val price: Int, val categoryId: Long,
    val categoryName: String, val width: Double?, val depth: Double?, val height: Double?,
    val imageUrl: String?, val modelAssetUrl: String?, val arSupported: Boolean,
)

internal class DeviceRegistration(val fcmToken: String)

internal class Wish(val productId: Long)
internal class WishPage(val items: List<Wish>, val totalCount: Int)

internal class StorePage(val items: List<StoreInfo>, val totalCount: Int)
internal class StoreInfo(
    val storeId: Long, val name: String, val address: String,
    val latitude: Double, val longitude: Double, val distanceKm: Double?,
    val quantity: Int?, val stockStatus: String?,
)

internal class RecommendationResponse(val summary: String?, val items: List<RecommendationItem>)
internal class RecommendationItem(val productId: Long)

private const val RECOMMEND_PATH = "ai/interior-recommend"

internal interface RoomitService {
    @POST(RECOMMEND_PATH)
    suspend fun recommend(
        @Body request: com.example.roomit.data.RecommendRequest,
    ): Envelope<RecommendationResponse>

    @GET("stores")
    suspend fun stores(
        @Query("productId") productId: Long,
        @Query("lat") latitude: Double?,
        @Query("lng") longitude: Double?,
        @Query("radiusKm") radiusKm: Int,
        @Query("page") page: Int,
        @Query("size") size: Int = 100,
    ): Envelope<StorePage>

    @GET("wishes?size=100")
    suspend fun wishes(@Header("Authorization") auth: String, @Query("page") page: Int): Envelope<WishPage>

    @POST("wishes")
    suspend fun addWish(@Header("Authorization") auth: String, @Body wish: Wish): Response<Unit>

    @DELETE("wishes/{id}")
    suspend fun removeWish(@Header("Authorization") auth: String, @Path("id") id: Long): Response<Unit>

    @PUT("users/me/device-token")
    suspend fun registerDevice(
        @Header("Authorization") authorization: String,
        @Body request: DeviceRegistration,
    ): Response<Unit>

    @GET("categories")
    suspend fun getCategories(): Envelope<List<Category>>

    @GET("products")
    suspend fun getProducts(@Query("page") page: Int, @Query("size") size: Int = 20): Envelope<ProductPage>

    @GET("products/{id}/model")
    suspend fun getModel(@Path("id") id: Long): okhttp3.ResponseBody

    @GET("products/search")
    suspend fun searchProducts(
        @Query("q") query: String,
        @Query("page") page: Int,
        @Query("size") size: Int = 100,
    ): Envelope<ProductPage>

    @POST("auth/signup")
    suspend fun signup(@Body request: Registration): Response<Envelope<Profile>>

    @POST("auth/login")
    suspend fun login(@Body request: Credentials): Response<Envelope<Profile>>

    @GET("users/me")
    suspend fun me(@Header("Authorization") authorization: String): Response<Envelope<Profile>>

    @PUT("users/me")
    suspend fun updateMe(
        @Header("Authorization") authorization: String,
        @Body profile: ProfileUpdate,
    ): Response<Envelope<Profile>>

    @DELETE("auth/logout")
    suspend fun logout(@Header("Authorization") authorization: String): Response<Unit>
}

internal object RetrofitClient {
    const val BASE_URL = com.example.roomit.BuildConfig.BASE_URL

    fun create(baseUrl: String): Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(okhttp3.OkHttpClient.Builder().addInterceptor { chain ->
            val request = chain.request()
            // Allow time for the server's AI call and fallback response.
            val configured = if (request.url.encodedPath.endsWith("/$RECOMMEND_PATH")) {
                chain.withReadTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
            } else chain
            configured.proceed(request)
        }.build())
        .addConverterFactory(GsonConverterFactory.create())
        .build()
}
