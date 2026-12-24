package com.example.roomit.data

internal class ProductRepository(private val api: RoomitApi) {
    val categories get() = api.categories
    val categoryNames get() = categories.values.flatMap { it.keys }.distinct()
    private val cached = lazy { api.getProducts() }
    val products by cached
    val cachedProducts get() = if (cached.isInitialized()) products else null

    private val searchItems = mutableMapOf<Long, Product>()

    suspend fun search(query: String): List<Product>? {
        if (query.isBlank()) return null
        val matches = api.searchProducts(query.trim()) ?: return null
        matches.associateByTo(searchItems) { it.id }
        return matches
    }

    fun product(id: Long) = searchItems[id] ?: products.firstOrNull { it.id == id }

    suspend fun getModel(id: Long) = api.getModel(id)

    suspend fun recommend(request: RecommendRequest) = api.requestRecommendation(request)
}
