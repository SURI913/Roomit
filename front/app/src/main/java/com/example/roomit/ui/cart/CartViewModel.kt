package com.example.roomit.ui.cart

import androidx.lifecycle.ViewModel
import com.example.roomit.data.*

internal data class CartUiState(val lines: List<CartLine>, val pickup: Boolean) {
    val total = lines.cartTotal()
    val itemCount = lines.sumOf { it.quantity }
}

internal class CartViewModel(private val cart: CartRepository) : ViewModel() {
    val busy get() = cart.busy
    val failed get() = cart.failed
    fun refresh() = cart.refresh()
    fun remove(line: CartLine) = cart.remove(line)
    fun clearAll() = cart.clearAll()

    val uiState
        get() = CartUiState(cart.lines, cart.pickup)

    fun selectPickup(value: Boolean) {
        if (!value) cart.selectStore(null)
        cart.pickup = value
    }

    fun selectStore(store: PickupStore?) = cart.selectStore(store)

    fun increase(line: CartLine) = cart.setQuantity(line, line.quantity + 1)

    fun decrease(line: CartLine) = cart.setQuantity(line, line.quantity - 1)
}
