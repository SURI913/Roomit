package com.example.roomit.ui.product

import androidx.lifecycle.ViewModel
import com.example.roomit.data.*

/** 상품 정보를 조회하고 장바구니에 추가한다. */
internal class ProductDetailViewModel(
    private val catalog: ProductRepository,
    private val cart: CartRepository,
) : ViewModel() {
    fun product(id: Long) = catalog.product(id)

    fun addToCart(id: Long) = cart.add(id)
}
