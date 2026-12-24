package com.example.roomit.data

import com.example.roomit.data.remote.Envelope
import retrofit2.http.*

internal data class OrderRequest(
    val deliveryAddress: String?, val deliveryZipcode: String?,
    val deliveryPhone: String, val pickupStoreId: Long?,
)

internal data class OrderItem(val productId: Long, val productName: String, val quantity: Int,
    val unitPrice: Long, val subtotal: Long,
    val imageUrl: String? = null)

internal data class OrderRecord(
    val orderId: Long, val totalAmount: Long, val status: String, val fulfillmentChoice: String,
    val orderedAt: String, val itemCount: Int = 0, val items: List<OrderItem>? = null,
    val pickupStoreName: String? = null, val deliveryAddress: String? = null,
    val deliveryZipcode: String? = null, val deliveryPhone: String? = null,
) {
    val method get() = if (fulfillmentChoice == "PICKUP") "매장 픽업" else "택배 배송"
    val label get() = when (status) {
        "PENDING" -> "주문 접수"
        "PAID" -> "결제 완료"
        "PREPARING" -> "준비 중"
        "SHIPPING" -> "배송 중"
        "DELIVERED" -> "배송 완료"
        "CANCELLED" -> "주문 취소"
        else -> status
    }
}

internal class OrderPage(val items: List<OrderRecord>, val totalCount: Int, val page: Int)
internal data class CartAmount(val productId: Long, val quantity: Int)
internal data class CartItem(
    val cartItemId: Long, val productId: Long, val productName: String,
    val price: Int, val quantity: Int, val imageUrl: String?,
)
internal data class CartQuantity(val quantity: Int)
internal data class ServerCart(val items: List<CartItem>, val totalPrice: Long)

internal interface OrderApi {
    @GET("cart")
    suspend fun cart(@Header("Authorization") auth: String): Envelope<ServerCart>

    @POST("cart/items")
    suspend fun add(@Header("Authorization") auth: String, @Body item: CartAmount): Envelope<ServerCart>

    @PUT("cart/items/{cartItemId}")
    suspend fun updateQuantity(
        @Header("Authorization") auth: String, @Path("cartItemId") id: Long, @Body body: CartQuantity,
    ): Envelope<ServerCart>

    @DELETE("cart/items/{cartItemId}")
    suspend fun removeItem(@Header("Authorization") auth: String, @Path("cartItemId") id: Long): retrofit2.Response<Unit>

    @DELETE("cart")
    suspend fun clear(@Header("Authorization") auth: String)

    @POST("orders")
    suspend fun create(@Header("Authorization") auth: String, @Body request: OrderRequest): Envelope<OrderRecord>

    @GET("orders")
    suspend fun list(@Header("Authorization") auth: String, @Query("months") months: Int,
        @Query("page") page: Int, @Query("size") size: Int, @Query("sort") sort: String): Envelope<OrderPage>

    @GET("orders/{orderId}")
    suspend fun detail(@Header("Authorization") auth: String, @Path("orderId") id: Long): Envelope<OrderRecord>
}

internal class CartChanged : Exception()

internal class OrderRepository(private val api: OrderApi, private val token: () -> String) {
    private val auth get() = "Bearer ${token()}"

    suspend fun list(months: Int, page: Int) =
        checkNotNull(api.list(auth, months, page, 20, "createdAt,desc").data)

    suspend fun detail(id: Long) = checkNotNull(api.detail(auth, id).data)

    suspend fun create(lines: List<CartLine>, request: OrderRequest): OrderRecord {
        val header = auth
        require(lines.isNotEmpty())
        val current = checkNotNull(api.cart(header).data)
        val expected = lines.associateBy { it.cartItemId }
        if (current.items.size != lines.size || current.totalPrice != lines.cartTotal() ||
            current.items.any { item ->
                val line = expected[item.cartItemId]
                line == null || line.quantity != item.quantity || line.product.id != item.productId ||
                    line.product.priceWon != item.price
            }
        ) throw CartChanged()
        check(header == auth)
        return checkNotNull(api.create(header, request).data)
    }
}
