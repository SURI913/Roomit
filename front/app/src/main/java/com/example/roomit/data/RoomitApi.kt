package com.example.roomit.data


internal data class Product(
    val id: Long,
    val name: String,
    val category: String,
    val priceWon: Int,
    val dimensions: String,
    val subcategory: String,
    val imageUrl: String? = null,
    val modelAsset: String? = null,
    val heightMeters: Float? = null,
)

internal interface RoomitApi {
    val categories: Map<String, Map<String, List<String>>> get() = emptyMap()
    fun getProducts(): List<Product>
    suspend fun getModel(id: Long): ByteArray = error("AR 모델을 지원하지 않습니다.")
    suspend fun searchProducts(query: String): List<Product>? = null
    suspend fun requestRecommendation(request: RecommendRequest): Recommendation =
        error("추천을 지원하지 않습니다.")
}

internal enum class BudgetRange(val label: String, val min: Int, val max: Int) {
    LOW("10만 원 이하", 0, 100_000),
    MID("10만 원 초과 30만 원 미만", 100_001, 299_999),
    HIGH("30만 원 이상", 300_000, Int.MAX_VALUE);

    fun matches(price: Int) = price in min..max
}

internal const val TABLE_AND_DESK = "테이블·책상"
internal val tableCategories = listOf("테이블", "책상")

internal data class RecommendRequest(
    val roomType: String,
    val roomSize: String,
    val styleTags: List<String>,
    val furnitureNeeds: List<String>,
    val budgetMin: Int,
    val budgetMax: Int,
)

internal data class Recommendation(val summary: String, val products: List<Product>)
