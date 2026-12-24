package com.example.roomit.data

import com.example.roomit.data.remote.*
import com.google.gson.Gson
import okhttp3.HttpUrl
import retrofit2.Response
import java.io.IOException

internal class ServerError(message: String) : Exception(message) {
    val isDuplicateLoginId = message.trim().trimEnd('.') == "이미 사용 중인 아이디입니다"
}

internal fun HttpUrl.productImageUrl(productId: Long, rawUrl: String?): String? =
    (rawUrl?.trim()?.takeIf { it.isNotEmpty() }
        ?.let { resolve(it) }
        ?.takeUnless { it.host == "placehold.co" }
        ?: resolve("/images/products/$productId.png"))?.toString()

internal class ServerRepository(baseUrl: String = RetrofitClient.BASE_URL) : RoomitApi {
    private val retrofit = RetrofitClient.create(baseUrl)
    fun reviews(session: Session) = ReviewRepository(retrofit.create(ReviewApi::class.java), session)
    private val api = retrofit.create(RoomitService::class.java)

    private class Failure(val error: Detail?, val message: String?)
    private class Detail(val message: String?)
    override var categories: Map<String, Map<String, List<String>>> = emptyMap()
        private set
    private val catalog = androidx.compose.runtime.mutableStateOf<List<Product>?>(null)
    val ready get() = catalog.value != null
    override fun getProducts() = checkNotNull(catalog.value)

    override suspend fun requestRecommendation(request: RecommendRequest): Recommendation {
        val categories = request.furnitureNeeds.flatMap {
            if (it == TABLE_AND_DESK) tableCategories else listOf(it)
        }
        val result = api.recommend(request.copy(furnitureNeeds = categories)).data ?: throw IOException("추천 응답이 비어 있습니다.")
        val products = getProducts().associateBy { it.id }
        val matches = result.items.mapNotNull { products[it.productId] }
        if (result.items.isNotEmpty() && matches.isEmpty()) throw IOException("상품 정보를 찾지 못했습니다.")
        return Recommendation(result.summary.orEmpty(), matches)
    }

    suspend fun stores(productId: Long, latitude: Double?, longitude: Double?): List<StoreInfo> {
        if (latitude == null || longitude == null) return emptyList()
        val result = mutableListOf<StoreInfo>()
        var page = 1
        do {
            val data = api.stores(productId, latitude, longitude, radiusKm = 100, page = page++).data
                ?: throw IOException("매장 응답이 비어 있습니다.")
            result.addAll(data.items)
        } while (data.items.isNotEmpty() && result.size < data.totalCount)
        return result
    }

    override suspend fun getModel(id: Long): ByteArray = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val bytes = api.getModel(id).use { it.bytes() }
        val header = java.nio.ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.LITTLE_ENDIAN)
        // GLB 2.0 header and first JSON chunk
        if (bytes.size < 20 || header.int != 0x46546C67 || header.int != 2 ||
            header.int != bytes.size || header.int !in 1..(bytes.size - 20) ||
            header.int != 0x4E4F534A) invalid()
        bytes
    }

    private fun invalid(): Nothing = throw ServerError("서버 응답을 확인할 수 없습니다.")

    private fun Response<Envelope<Profile>>.profile(): Profile {
        if (!isSuccessful) {
            val failure = errorBody()?.use { Gson().fromJson(it.charStream(), Failure::class.java) }
            throw ServerError(failure?.error?.message ?: failure?.message ?: "요청을 처리하지 못했습니다.")
        }
        return body()?.takeIf { it.status in 200..299 }?.data ?: invalid()
    }

    suspend fun signup(id: String, password: String, name: String, email: String) {
        api.signup(Registration(id, password, name, email)).profile()
    }

    suspend fun login(id: String, password: String): Session {
        val user = api.login(Credentials(id, password)).profile()
        return Session(user.name ?: invalid(), user.email ?: invalid(),
            user.token?.takeIf { it.isNotBlank() } ?: invalid(), user.userId)
    }

    suspend fun updateProfile(token: String, name: String, email: String): Session {
        val user = api.updateMe("Bearer $token", ProfileUpdate(name, email)).profile()
        return Session(user.name ?: invalid(), user.email ?: invalid(), token, user.userId)
    }

    suspend fun restore(token: String): Session? {
        val response = api.me("Bearer $token")
        if (response.code() in listOf(401, 403, 404)) {
            response.errorBody()?.close()
            return null
        }
        val user = response.profile()
        return Session(user.name ?: invalid(), user.email ?: invalid(), token, user.userId)
    }

    suspend fun loadCatalog() {
        val groups = mutableMapOf<Long, String>()
        val tree = linkedMapOf<String, Map<String, List<String>>>()
        for (root in api.getCategories().data ?: invalid()) {
            val branches = linkedMapOf<String, List<String>>()
            for (group in root.children) {
                val label = when (group.name) {
                    in tableCategories -> TABLE_AND_DESK
                    else -> group.name
                }
                branches[label] = (branches[label] ?: listOf("전체")) + group.children.map { it.name }
                groups[group.id] = label
                group.children.forEach { groups[it.id] = label }
            }
            if (branches.isNotEmpty()) tree[root.name] = branches
        }
        val products = fetchProducts(groups) { api.getProducts(it) }
        categories = tree
        categoryLabels = groups
        catalog.value = products
    }

    private var categoryLabels: Map<Long, String> = emptyMap()

    override suspend fun searchProducts(query: String) =
        fetchProducts(categoryLabels) { api.searchProducts(query.trim(), it) }

    private suspend fun fetchProducts(
        groups: Map<Long, String>,
        request: suspend (Int) -> Envelope<ProductPage>,
    ): List<Product> {
        val result = mutableListOf<Product>()
        var page = 1
        do {
            val batch = request(page++).takeIf { it.status in 200..299 }?.data ?: invalid()
            if (batch.items.isEmpty() && result.size < batch.totalCount) invalid()
            for (item in batch.items) {
                val dimensions = listOf(item.width, item.depth, item.height)
                val size = if (dimensions.contains(null)) "크기 정보 없음"
                    else dimensions.joinToString(" × ", postfix = " cm") { it.toString().removeSuffix(".0") }
                val imageUrl = retrofit.baseUrl().productImageUrl(item.id, item.imageUrl)
                result += Product(item.id, item.name, groups[item.categoryId] ?: item.categoryName,
                    item.price, size, item.categoryName, imageUrl,
                    modelAsset = item.modelAssetUrl?.trim()?.takeIf { item.arSupported && it.isNotEmpty() },
                    heightMeters = item.height?.takeIf { it > 0 }?.div(100)?.toFloat())
            }
        } while (result.size < batch.totalCount)
        return result
    }

    suspend fun wishes(token: String): ArrayList<Long> {
        val ids = arrayListOf<Long>()
        var page = 1
        while (true) {
            val data = api.wishes("Bearer $token", page++).data ?: invalid()
            ids.addAll(data.items.map { it.productId })
            if (ids.size >= data.totalCount || data.items.isEmpty()) return ArrayList(ids.distinct())
        }
    }

    suspend fun setWish(token: String, id: Long, enabled: Boolean) {
        val auth = "Bearer $token"
        val response = if (enabled) api.addWish(auth, Wish(id)) else api.removeWish(auth, id)
        if (!response.isSuccessful && (enabled || response.code() != 404)) invalid()
    }

    suspend fun logout(session: Session): Boolean = try {
        api.logout("Bearer ${session.token}").isSuccessful
    } catch (e: IOException) {
        false
    }
}
