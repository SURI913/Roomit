package com.example.roomit

import androidx.lifecycle.SavedStateHandle
import com.example.roomit.data.*
import com.example.roomit.ui.category.CategoryViewModel
import com.example.roomit.ui.product.ProductDetailViewModel
import com.example.roomit.ui.home.HomeViewModel
import com.example.roomit.ui.order.CheckoutViewModel
import org.junit.Assert.*
import org.junit.Test

class ShoppingFlowTest {
    private val products = ProductRepository(TestProductApi)
    private val server = OrderServer()
    private val cart = server.connectedCart(products)
    private val orders = server.repository
    private val checkout = CheckoutViewModel(SavedStateHandle(), cart, orders)

    @Test fun homeReadsCategoriesAfterCatalogLoads() {
        val api = object : RoomitApi by TestProductApi {
            override var categories = emptyMap<String, Map<String, List<String>>>()
        }
        val catalog = ProductRepository(api)
        catalog.products
        val home = HomeViewModel(SavedStateHandle(mapOf("category" to "소파")), catalog)
        assertEquals(listOf("전체"), home.uiState.categories)
        api.categories = TestProductApi.categories
        assertEquals(listOf("전체", "수납장", "소파", "테이블·책상", "의자"), home.uiState.categories)
        assertEquals("소파", home.uiState.category)
    }

    @Test fun homeCombinesSearchAndCategory() {
        assertTrue(products.products.isNotEmpty())
        val home = HomeViewModel(SavedStateHandle(), products)
        home.updateQuery("로우")
        home.selectCategory("소파")
        assertEquals(listOf(2L), home.uiState.filtered.map { it.id })
        home.selectCategory("테이블·책상")
        assertTrue(home.uiState.filtered.isEmpty())
    }

    @Test fun categorySearchOverridesFiltersAndClearingRestoresThem() {
        val category = CategoryViewModel(SavedStateHandle(), products)
        category.selectCategory("소파")
        category.selectSubcategory("1인 소파")
        val filtered = category.uiState.found
        assertTrue(filtered.isNotEmpty())
        assertTrue(filtered.all { it.subcategory == "1인 소파" })
        category.updateQuery("로우")
        assertEquals(listOf(2L), category.uiState.found.map { it.id })
        category.updateQuery(" 로우 ")
        assertEquals(listOf(2L), category.uiState.found.map { it.id })
        category.updateQuery("")
        assertEquals(filtered, category.uiState.found)
    }

    @Test fun repeatedProductAddsAccumulateOnServer() = kotlinx.coroutines.runBlocking {
        val detail = ProductDetailViewModel(products, cart)
        repeat(3) { detail.addToCart(2L)!!.join() }
        assertEquals(3, cart.lines.single().quantity)
        assertEquals(957000L, cart.total)
    }

    @Test fun invalidDeliveryKeepsCartAndPickupCannotSubmitTwice() = kotlinx.coroutines.runBlocking {
        cart.add(2)!!.join()
        checkout.name = "test"
        checkout.phone = "01000000000"
        assertNull(checkout.submitOrder())
        assertEquals(319000L, cart.total)
        cart.pickup = true
        cart.selectStore(PickupStore(1, "테스트점"))
        assertNotNull(checkout.submitOrder())
        assertNull(checkout.submitOrder())
        assertTrue(cart.lines.isEmpty())
        assertEquals(1, server.created)
    }
}
