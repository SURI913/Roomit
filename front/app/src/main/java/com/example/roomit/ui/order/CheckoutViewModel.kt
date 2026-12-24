package com.example.roomit.ui.order

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.compose.runtime.*
import com.example.roomit.data.*

internal data class CheckoutUiState(
    val name: String,
    val phone: String,
    val postal: String,
    val address: String,
    val detailAddress: String,
    val pickup: Boolean,
    val total: Long,
    val store: PickupStore? = null,
) {
    val nameError = CheckoutValidator.name(name)
    val phoneError = CheckoutValidator.phone(phone)
    val postalError = if (pickup) null else CheckoutValidator.postal(postal)
    val addressError = if (pickup) null else CheckoutValidator.address(address)
    val detailError = if (pickup) null else CheckoutValidator.detail(detailAddress)
    val canSubmit = (!pickup || store != null) && total > 0 && nameError == null && phoneError == null &&
        postalError == null && addressError == null && detailError == null
}

internal class CheckoutViewModel(
    state: SavedStateHandle,
    private val cart: CartRepository,
    private val orders: OrderRepository,
) : ViewModel() {

    var name: String by state.saved("name", "")
    var phone: String by state.saved("phone", "")
    var postal: String by state.saved("postal", "")
    var address: String by state.saved("address", "")

    var detailAddress: String by state.saved("detailAddress", "")

    val uiState
        get() = CheckoutUiState(name, phone, postal, address, detailAddress, cart.pickup, cart.total, cart.store)

    var submitting by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
    var completed by mutableStateOf<OrderRecord?>(null)
        private set

    suspend fun submitOrder(): OrderRecord? {
        val input = uiState
        if (!input.canSubmit || submitting || cart.busy || cart.failed) return null
        submitting = true
        error = null
        return try {
            val request = OrderRequest(
                if (input.pickup) null else "${input.address} ${input.detailAddress}".trim(),
                input.postal.takeUnless { input.pickup }, input.phone, input.store?.id,
            )
            val result = orders.create(cart.lines, request)
            completed = result
            cart.resetSnapshot()
            clear()
            result
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            error = when {
                e is CartChanged -> "상품 수량 또는 금액이 변경됐어요. 장바구니를 확인해 주세요."
                e is retrofit2.HttpException && e.code() == 401 -> "다시 로그인해 주세요."
                else -> "주문 결과를 확인할 수 없어요. 다시 시도하기 전에 주문 내역을 확인해 주세요."
            }
            null
        } finally {
            submitting = false
        }
    }

    private fun clear() {
        name = ""
        phone = ""
        postal = ""
        address = ""
        detailAddress = ""
    }
}
