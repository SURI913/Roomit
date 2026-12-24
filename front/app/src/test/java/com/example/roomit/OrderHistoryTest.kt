package com.example.roomit

import androidx.lifecycle.SavedStateHandle
import com.example.roomit.data.*
import com.example.roomit.ui.order.CheckoutViewModel
import kotlinx.coroutines.runBlocking
import okhttp3.*
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.*
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

internal class OrderServer {
    var cart = """{"items":[],"totalPrice":0}"""
    var created = 0
    var body = ""
    var rejectDelete = false
    private var count = 0
    private fun snapshot(id: Long, quantity: Int): String {
        count = quantity
        val product = TestProductApi.getProducts().first { it.id == id }
        cart = if (quantity == 0) """{"items":[],"totalPrice":0}"""
        else """{"items":[{"cartItemId":71,"productId":$id,"productName":"${product.name}","price":${product.priceWon},"quantity":$quantity}],"totalPrice":${product.priceWon * quantity}}"""
        return cart
    }
    val calls = mutableListOf<String>()
    private val order = """{"orderId":42,"totalAmount":957000,"status":"PENDING","fulfillmentChoice":"PICKUP","orderedAt":"2026-12-23T10:30:00","items":[{"productId":2,"productName":"소파","quantity":3,"subtotal":957000}]}"""
    private val client = OkHttpClient.Builder().addInterceptor { chain ->
        val request = chain.request()
        val path = request.method + " " + request.url.encodedPath
        calls.add(path + (request.url.query?.let { "?$it" } ?: ""))
        val json = Buffer().also { request.body?.writeTo(it) }.readUtf8()
        val result = when (path) {
            "GET /cart" -> cart
            "DELETE /cart/items/71" -> if (rejectDelete) "null" else snapshot(2, 0)
            "DELETE /cart" -> snapshot(2, 0)
            "PUT /cart/items/71" -> snapshot(2, com.google.gson.Gson().fromJson(json, CartQuantity::class.java).quantity)
            "POST /cart/items" -> {
                val item = com.google.gson.Gson().fromJson(json, CartAmount::class.java)
                snapshot(item.productId, count + item.quantity)
            }
            "POST /orders" -> { created++; body = json; snapshot(2, 0); order }
            "GET /orders" -> """{"items":[$order],"totalCount":1,"page":1,"size":20}"""
            "GET /orders/42" -> order
            else -> throw java.io.IOException(path)
        }
        val code = when {
            request.header("Authorization") != "Bearer test" -> 401
            request.method == "DELETE" && rejectDelete -> 500
            request.method == "DELETE" -> 204
            request.method == "POST" -> 201
            else -> 200
        }
        Response.Builder().request(request).protocol(Protocol.HTTP_1_1).code(code).message("test")
            .body((if (code == 204) "" else """{"status":$code,"data":$result}""").toResponseBody()).build()
    }.build()
    private val api = Retrofit.Builder().baseUrl("http://localhost/").client(client)
        .addConverterFactory(GsonConverterFactory.create()).build().create(OrderApi::class.java)
    val repository = OrderRepository(api) { "test" }

    fun connectedCart(products: ProductRepository = ProductRepository(TestProductApi)): CartRepository {
        val repo = CartRepository(SavedStateHandle(), products, api,
            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined))
        runBlocking { repo.bind(Session("test", "test", "test"))!!.join() }
        return repo
    }
}

class OrderHistoryTest {
    @Test fun orderImagesUseCatalogUrlRules() {
        val model = com.example.roomit.ui.order.OrderViewModel(OrderServer().repository) { "/cached.png" }
        val base = com.example.roomit.data.remote.RetrofitClient.BASE_URL.trimEnd('/')
        val item = OrderItem(2, "소파", 1, 100, 100)
        assertEquals("$base/custom.png", model.image(item.copy(imageUrl = " /custom.png ")))
        assertEquals("https://cdn.example.com/a.png", model.image(item.copy(imageUrl = "https://cdn.example.com/a.png")))
        assertEquals("$base/images/products/2.png", model.image(item.copy(imageUrl = "https://placehold.co/600")))
        assertEquals("$base/cached.png", model.image(item))
    }

    private val server = OrderServer()
    private val cart = server.connectedCart().apply {
        runBlocking { repeat(3) { add(2)!!.join() } }
        pickup = true
        selectStore(PickupStore(1, "테스트점"))
    }
    private val checkout = CheckoutViewModel(SavedStateHandle(), cart, server.repository).apply {
        name = "테스트"
        phone = "01000000000"
    }

    @Test fun pickupOrdersServerCartAndReadsHistoryAndDetail() = runBlocking {
        assertEquals(42L, checkout.submitOrder()?.orderId)
        assertEquals(1, server.created)
        assertTrue(server.body.contains(""""pickupStoreId":1"""))
        assertFalse(server.body.contains("deliveryAddress"))
        assertTrue(cart.lines.isEmpty())
        val row = server.repository.list(3, 1).items.single()
        assertEquals("GET /orders?months=3&page=1&size=20&sort=createdAt,desc", server.calls.last())
        assertEquals("소파", server.repository.detail(row.orderId).items!!.single().productName)
    }

    @Test fun changedPriceBlocksOrderAndKeepsCart() = runBlocking {
        server.cart = server.cart.replace("957000", "957001")
        assertNull(checkout.submitOrder())
        assertEquals(0, server.created)
        assertEquals(3, cart.lines.single().quantity)
    }

    @Test fun differentServerCartBlocksOrderWithoutOverwriting() = runBlocking {
        server.calls.clear()
        server.cart = """{"items":[],"totalPrice":0}"""
        assertNull(checkout.submitOrder())
        assertEquals(listOf("GET /cart"), server.calls)
        assertEquals(0, server.created)
    }
}
