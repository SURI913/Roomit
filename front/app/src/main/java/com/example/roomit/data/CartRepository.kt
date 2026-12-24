package com.example.roomit.data

import androidx.compose.runtime.*
import androidx.lifecycle.SavedStateHandle
import com.example.roomit.data.remote.RetrofitClient
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.HttpUrl.Companion.toHttpUrl

internal data class CartLine(val cartItemId: Long, val product: Product, val quantity: Int) {
    val subtotal get() = product.priceWon.toLong() * quantity
}

internal class CartRepository(
    state: SavedStateHandle,
    private val catalog: ProductRepository,
    private val api: OrderApi,
    private val scope: CoroutineScope,
) {
    private var header: String? = null
    private var generation = 0
    private val mutex = Mutex()
    private var rows by mutableStateOf<List<CartItem>>(emptyList())
    private var pending by mutableIntStateOf(0)
    val busy get() = pending > 0
    var failed by mutableStateOf(false)
        private set
    var pickup by state.saved("pickup", false)
    private var selected by state.saved("pickupStore", PickupStore(0, ""))
    val store get() = selected.takeIf { pickup && it.name.isNotBlank() }

    fun selectStore(store: PickupStore?) {
        selected = store ?: PickupStore(0, "")
    }

    val lines get() = rows.map { row ->
        val product = catalog.product(row.productId)
        val image = product?.imageUrl ?: RetrofitClient.BASE_URL.toHttpUrl()
            .productImageUrl(row.productId, row.imageUrl)
        val item = product?.copy(priceWon = row.price, name = row.productName, imageUrl = image)
            ?: Product(row.productId, row.productName, "", row.price, "", "", image)
        CartLine(row.cartItemId, item, row.quantity)
    }
    val total get() = lines.cartTotal()

    fun bind(session: Session?): Job? {
        generation++
        pending = 0
        failed = false
        header = session?.let { "Bearer ${it.token}" }
        resetSnapshot()
        pickup = false
        return refresh()
    }

    // Serialize responses and ignore requests from a previous account.
    private fun request(load: suspend (String) -> List<CartItem>): Job? {
        val auth = header ?: return null
        val version = generation
        pending++
        return scope.launch {
            try {
                mutex.withLock {
                    if (version != generation) return@withLock
                    val result = load(auth)
                    if (version != generation) return@withLock
                    if (rows != result) selectStore(null)
                    rows = result
                    failed = false
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (version == generation) failed = true
            } finally {
                if (version == generation) pending--
            }
        }
    }

    fun refresh() = if (busy) null else request { checkNotNull(api.cart(it).data).items }

    fun add(productId: Long) = request { auth ->
        val added = checkNotNull(api.add(auth, CartAmount(productId, 1)).data)
        if (added.items.any { it.cartItemId == 0L }) checkNotNull(api.cart(auth).data).items
        else added.items
    }

    fun setQuantity(line: CartLine, quantity: Int): Job? {
        if (quantity <= 0) return remove(line)
        return request { auth ->
            checkNotNull(api.updateQuantity(auth, line.cartItemId, CartQuantity(quantity)).data).items
        }
    }

    fun remove(line: CartLine) = request { auth ->
        val response = api.removeItem(auth, line.cartItemId)
        if (response.code() == 404) checkNotNull(api.cart(auth).data).items
        else {
            if (!response.isSuccessful) throw retrofit2.HttpException(response)
            rows.filterNot { it.cartItemId == line.cartItemId }
        }
    }

    fun clearAll() = request { auth ->
        api.clear(auth)
        emptyList()
    }

    // The order endpoint already empties the server cart.
    fun resetSnapshot() {
        rows = emptyList()
        selectStore(null)
    }
}

internal fun List<CartLine>.cartTotal() = sumOf { it.subtotal }
