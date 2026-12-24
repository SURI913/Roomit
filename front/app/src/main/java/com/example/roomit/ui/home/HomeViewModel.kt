package com.example.roomit.ui.home

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.roomit.data.*
import com.example.roomit.data.product.filterByProductName

internal data class HomeUiState(
    val query: String,
    val category: String,
    val filtered: List<Product>,
    val categories: List<String> = listOf("전체"),
    val catalogState: LoadState<List<Product>> = LoadState.Ready(filtered),
)

internal class HomeViewModel(state: SavedStateHandle, private val catalog: ProductRepository) :
    ViewModel() {
    val images by lazy { HomeImages(viewModelScope) }
    private val initial = catalog.cachedProducts?.let { LoadState.Ready(it) }
    private val requests by lazy { LoadCache<List<Product>>(viewModelScope) }

    fun loadCatalog() {
        if (initial != null) return
        requests.request(0, retry = true) { withContext(Dispatchers.IO) { catalog.products } }
    }

    private var query by state.saved("query", "")
    private var category by state.saved("category", "전체")

    val uiState: HomeUiState
        get() {
            val result = initial ?: requests[0]
            val homeCategories = listOf("전체") + catalog.categoryNames
            val selected = category.takeIf { it in homeCategories } ?: "전체"
            return HomeUiState(
                query,
                selected,
                (result as? LoadState.Ready)?.value.orEmpty()
                    .filter { selected == "전체" || it.category == selected }
                    .filterByProductName(query, Product::name),
                homeCategories,
                result,
            )
        }

    fun updateQuery(value: String) {
        query = value
    }

    fun selectCategory(value: String) {
        category = value
    }
}
