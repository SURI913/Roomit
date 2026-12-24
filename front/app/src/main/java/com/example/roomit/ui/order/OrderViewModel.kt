package com.example.roomit.ui.order

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import com.example.roomit.data.*
import com.example.roomit.data.remote.RetrofitClient
import okhttp3.HttpUrl.Companion.toHttpUrl
import kotlinx.coroutines.CancellationException

internal class OrderViewModel(
    private val repository: OrderRepository,
    private val catalogImage: (Long) -> String? = { null },
) : ViewModel() {
    private val origin = RetrofitClient.BASE_URL.toHttpUrl()

    fun image(item: OrderItem): String? {
        val url = item.imageUrl?.takeIf { it.isNotBlank() } ?: catalogImage(item.productId)
        return origin.productImageUrl(item.productId, url)
    }

    // Older list responses contain only the order summary. Fetch items for visible cards.
    suspend fun loadItems(order: OrderRecord): Boolean {
        if (!order.items.isNullOrEmpty()) return true
        val items = try {
            detail(order.orderId).items.orEmpty()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emptyList()
        }
        if (items.isEmpty()) return false
        orders = orders.map { if (it === order) it.copy(items = items) else it }
        return true
    }

    var orders by mutableStateOf(emptyList<OrderRecord>())
        private set
    var months by mutableIntStateOf(3)
    var loading by mutableStateOf(false)
        private set
    var more by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    private var page = 0

    suspend fun load(reset: Boolean) {
        if (reset) {
            orders = emptyList()
            page = 0
            more = false
        }
        loading = true
        error = null
        try {
            val result = repository.list(months, page + 1)
            orders = (orders + result.items).distinctBy { it.orderId }
            page = result.page
            more = result.items.isNotEmpty() && page * 20 < result.totalCount
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = orderError(e)
        } finally {
            loading = false
        }
    }

    suspend fun detail(id: Long) = repository.detail(id)
}

internal fun orderError(e: Exception) =
    if (e is retrofit2.HttpException && e.code() == 401) "다시 로그인해 주세요."
    else "주문 정보를 불러오지 못했어요."
