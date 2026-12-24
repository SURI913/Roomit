package com.example.roomit.ui.category

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.example.roomit.data.*
import com.example.roomit.data.product.filterByProductName

internal data class CategoryUiState(
    val group: String,
    val category: String,
    val subcategory: String,
    val query: String,
    val found: List<Product>,
) {
    val listTitle get() = if (subcategory == "전체") category else subcategory
    fun searchWithin(query: String) = found.filterByProductName(query, Product::name)
}

/** 상품 분류와 검색어에 맞는 목록을 제공한다. */
internal class CategoryViewModel(
    state: SavedStateHandle,
    val catalog: ProductRepository,
) : ViewModel() {
    val groupCategories = catalog.categories.filterValues { it.isNotEmpty() }

    private var group by state.saved("group", "")
    private var category by state.saved("category", "")
    private var subcategory by state.saved("subcategory", "전체")
    private var query by state.saved("query", "")
    private val products
        get() = catalog.products

    init {
        if (group !in groupCategories) group = groupCategories.keys.firstOrNull().orEmpty()
        val categories = groupCategories[group].orEmpty()
        if (category !in categories) {
            selectCategory(categories.keys.firstOrNull().orEmpty())
        } else if (subcategory !in categories.getValue(category)) {
            subcategory = "전체"
        }
    }

    val uiState
        get(): CategoryUiState {
            val found =
                if (query.isNotBlank()) products.filterByProductName(query, Product::name)
                else if (category.isEmpty()) emptyList()
                else
                    products.filter {
                        it.category == category &&
                            (subcategory == "전체" || it.subcategory == subcategory)
                    }

            return CategoryUiState(group, category, subcategory, query, found)
        }

    fun selectGroup(value: String) {
        group = value
        selectCategory(groupCategories.getValue(value).keys.first())
    }

    fun selectCategory(value: String) {
        category = value
        subcategory = "전체"
    }

    fun selectSubcategory(value: String) {
        subcategory = value
    }

    fun updateQuery(value: String) {
        query = value
    }
}
