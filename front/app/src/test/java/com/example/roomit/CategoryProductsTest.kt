package com.example.roomit

import androidx.lifecycle.SavedStateHandle
import com.example.roomit.data.ProductRepository
import com.example.roomit.ui.category.CategoryViewModel
import org.junit.Assert.*
import org.junit.Test

class CategoryProductsTest {
    private val saved = SavedStateHandle()
    private val repo = ProductRepository(TestProductApi)
    private val model = CategoryViewModel(saved, repo)

    @Test fun emptyCatalogClearsSavedSelectionWithoutInventingCategories() {
        val api = object : com.example.roomit.data.RoomitApi {
            override fun getProducts() = TestProductApi.getProducts()
        }
        val state = SavedStateHandle(mapOf("group" to "가구", "category" to "소파"))
        val empty = CategoryViewModel(state, ProductRepository(api))
        assertTrue(empty.groupCategories.isEmpty())
        assertEquals("", empty.uiState.category)
        assertTrue(empty.uiState.found.isEmpty())
    }

    @Test fun allAndSubcategorySearchStayWithinSelection() {
        model.selectCategory("소파")
        assertEquals("소파", model.uiState.listTitle)
        assertEquals(2, model.uiState.searchWithin("").size)
        model.selectSubcategory("1인 소파")
        assertTrue(model.uiState.searchWithin("로우").isEmpty())
        assertEquals(listOf(6L), model.uiState.searchWithin(" 소파 ").map { it.id })
        val restored = CategoryViewModel(saved, repo).uiState
        assertEquals("1인 소파", restored.listTitle)
        assertEquals("", restored.query)
        assertEquals(model.uiState, restored)
    }

    @Test fun changingCategoryClearsPreviousSubcategory() {
        model.selectCategory("소파")
        model.selectSubcategory("1인 소파")
        model.selectCategory("의자")
        assertEquals("의자", model.uiState.listTitle)
        assertEquals(listOf(7L), model.uiState.found.map { it.id })
    }

    @Test fun mergedTableCategoryShowsExistingTableProducts() {
        model.selectCategory("테이블·책상")
        assertEquals(listOf(3L, 5L), model.uiState.found.map { it.id })
        model.selectSubcategory("사이드 테이블")
        assertEquals(listOf(5L), model.uiState.found.map { it.id })
    }

    @Test fun resetsSelectionsRemovedFromTheCategoryStructure() {
        val previousTable = SavedStateHandle(mapOf("category" to "테이블"))
        assertEquals("수납장", CategoryViewModel(previousTable, repo).uiState.category)

        val previousStorage = SavedStateHandle(mapOf("subcategory" to "원목 수납장"))
        val restored = CategoryViewModel(previousStorage, repo).uiState
        assertEquals("전체", restored.subcategory)
        assertEquals(listOf(1L, 4L), restored.found.map { it.id })
    }

    @Test fun everyTestProductHasAValidCategoryAndSubcategory() {
        val categories = model.groupCategories.values.flatMap { it.entries }.associate { it.toPair() }
        assertTrue(repo.products.all { it.subcategory in categories.getValue(it.category) })
        model.selectSubcategory("진열장")
        assertEquals(listOf(1L), model.uiState.found.map { it.id })
    }
}
