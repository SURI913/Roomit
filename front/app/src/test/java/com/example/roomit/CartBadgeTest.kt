package com.example.roomit

import com.example.roomit.ui.cart.CartViewModel
import com.example.roomit.ui.components.cartBadgeText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CartBadgeTest {
    @Test fun allCartEndpointsUpdateBadge() = kotlinx.coroutines.runBlocking {
        val server = OrderServer()
        val cart = server.connectedCart()
        val model = CartViewModel(cart)
        cart.add(2)!!.join()
        model.increase(cart.lines.single())!!.join()
        assertEquals(2, model.uiState.itemCount)
        model.decrease(cart.lines.single())!!.join()
        assertEquals(1, model.uiState.itemCount)
        model.remove(cart.lines.single())!!.join()
        assertEquals(0, model.uiState.itemCount)
        cart.add(2)!!.join()
        model.clearAll()!!.join()
        assertEquals(0, model.uiState.itemCount)
        assertEquals(listOf("GET /cart", "POST /cart/items", "PUT /cart/items/71",
            "PUT /cart/items/71", "DELETE /cart/items/71", "POST /cart/items", "DELETE /cart"), server.calls)
    }

    @Test fun failedDeleteKeepsItemAndRefreshRestoresServerState() = kotlinx.coroutines.runBlocking {
        val server = OrderServer()
        val cart = server.connectedCart()
        cart.add(2)!!.join()
        server.rejectDelete = true
        cart.remove(cart.lines.single())!!.join()
        assertEquals(true, cart.failed)
        assertEquals(1, cart.lines.size)
        cart.bind(null)
        assertEquals(0, cart.lines.size)
        assertEquals(1, server.connectedCart().lines.size)
    }

    @Test fun decreasingLastUnitDeletesOnlyThatRow() = kotlinx.coroutines.runBlocking {
        val server = OrderServer()
        val cart = server.connectedCart()
        cart.add(2)!!.join()
        CartViewModel(cart).decrease(cart.lines.single())!!.join()
        assertEquals("DELETE /cart/items/71", server.calls.last())
        assertEquals(0, cart.lines.size)
    }

    @Test fun hidesEmptyBadgeAndCapsLargeQuantities() {
        assertNull(cartBadgeText(0))
        assertEquals("1", cartBadgeText(1))
        assertEquals("99", cartBadgeText(99))
        assertEquals("99+", cartBadgeText(100))
    }
}
