package com.example.roomit

import androidx.compose.ui.text.AnnotatedString
import androidx.lifecycle.SavedStateHandle
import com.example.roomit.data.*
import com.example.roomit.ui.components.PhoneNumberFormat
import com.example.roomit.ui.order.*
import org.junit.Assert.*
import org.junit.Test

class CheckoutFormTest {
    private val valid = CheckoutUiState("김", "01000000000", "01234", "가상시 예시로 1", "", false, 100L)

    @Test fun validatesRecipientAndMobile() {
        assertTrue(valid.canSubmit)
        assertTrue(valid.copy(name = "Jean-Luc").canSubmit)
        listOf("", "  ", "123!", "김".repeat(31)).forEach {
            assertFalse(valid.copy(name = it).canSubmit)
        }
        listOf("01112345678", "010123", "0101234567a", "010123456789").forEach {
            assertFalse(valid.copy(phone = it).canSubmit)
        }
        assertFalse(valid.copy(total = 0).canSubmit)
    }

    @Test fun pickupOnlyNeedsContactAndDeliveryRequiresAddress() {
        listOf("1234", "123456", "a1234").forEach { assertFalse(valid.copy(postal = it).canSubmit) }
        assertFalse(valid.copy(address = "123").canSubmit)
        assertTrue(valid.copy(detailAddress = "가".repeat(100)).canSubmit)
        assertFalse(valid.copy(detailAddress = "가".repeat(101)).canSubmit)
        val pickup = valid.copy(pickup = true, postal = "", address = "", store = PickupStore(1, "테스트점"))
        assertFalse(pickup.copy(store = null).canSubmit)
        assertTrue(pickup.canSubmit)
        assertFalse(pickup.copy(phone = "").canSubmit)
    }

    @Test fun normalizesPastedNumbersAndPreservesCursorPositions() {
        val digits = "01000000000"
        assertEquals(digits, CheckoutValidator.phoneInput("010-0000-0000"))
        assertNull(CheckoutValidator.phoneInput(digits + "9"))
        assertNull(CheckoutValidator.phoneInput("010a"))
        assertEquals("01234", CheckoutValidator.postalInput("01234"))
        assertNull(CheckoutValidator.postalInput("012345"))
        for (length in 0..11) {
            val result = PhoneNumberFormat.filter(AnnotatedString(digits.take(length)))
            if (length == 11) assertEquals("010-0000-0000", result.text.text)
            val offsets = result.offsetMapping
            for (i in 0..length) assertEquals(i, offsets.transformedToOriginal(offsets.originalToTransformed(i)))
            for (i in 0..result.text.length) assertTrue(offsets.transformedToOriginal(i) in 0..length)
        }
    }

    @Test fun invalidSubmissionPreservesCartAndSuccessClearsDetails() = kotlinx.coroutines.runBlocking {
        val server = OrderServer()
        val cart = server.connectedCart()
        cart.add(1)!!.join()
        val orders = server.repository
        val checkout = CheckoutViewModel(SavedStateHandle(), cart, orders)
        with(checkout) {
            name = valid.name
            phone = "abc"
            address = valid.address
            postal = valid.postal
            detailAddress = "101호"
            assertNull(submitOrder())
            assertTrue(server.created == 0)
            assertEquals(1, cart.lines.size)
            phone = valid.phone
            assertNotNull(submitOrder())
            assertTrue(server.body.contains(valid.address + " 101호"))
            assertTrue(server.body.contains(valid.postal))
            assertFalse(server.body.contains("pickupStoreId"))
            assertEquals("", detailAddress)
            assertFalse(uiState.canSubmit)
        }
    }
}
