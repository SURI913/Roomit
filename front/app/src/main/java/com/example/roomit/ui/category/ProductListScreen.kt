package com.example.roomit.ui.category

import androidx.compose.ui.res.painterResource
import com.example.roomit.R
import com.example.roomit.ui.components.ProductCategoryRow
import com.example.roomit.ui.components.ScrollToTopButton
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import com.example.roomit.data.Product
import com.example.roomit.data.product.filterByProductName
import com.example.roomit.ui.components.ProductHeader
import com.example.roomit.ui.components.ProductSort
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.roomit.ui.components.LocalTabBarInset
import com.example.roomit.ui.components.RoomitTopBar
import com.example.roomit.ui.components.rememberSearchResults
import com.example.roomit.data.ProductRepository
import com.example.roomit.ui.home.productCards
import com.example.roomit.ui.account.rememberDisplayedLikes

internal enum class ProductListMode { SEARCH, CATEGORY, LIKED }

@Composable
internal fun ProductListScreen(
    state: CategoryUiState,
    catalog: ProductRepository,
    mode: ProductListMode,
    onSearch: () -> Unit,
    categories: List<String>,
    likedIds: List<Long>,
    onToggleLike: (Long) -> Unit,
    onProduct: (Long) -> Unit,
    onBack: () -> Unit,
) {
    val searchMode = mode == ProductListMode.SEARCH
    var query by rememberSaveable { mutableStateOf("") }
    var selected by rememberSaveable { mutableStateOf("전체") }
    var sort by rememberSaveable { mutableStateOf(ProductSort.Latest) }
    val matches = when (mode) {
        ProductListMode.SEARCH -> rememberSearchResults(query, catalog)
            ?: remember(query, catalog) { catalog.products.filterByProductName(query, Product::name) }
        ProductListMode.CATEGORY -> state.found
        ProductListMode.LIKED -> rememberDisplayedLikes(catalog.products.filter { it.id in likedIds })
    }
    val options = remember(mode, matches, categories) {
        val available = matches.map { it.category }.distinct()
        listOf("전체") + if (mode == ProductListMode.LIKED) {
            categories.filter { it in available } + (available - categories.toSet())
        } else categories
    }
    val grid = rememberLazyGridState()
    LaunchedEffect(options, selected) {
        if (selected !in options) {
            selected = "전체"
            grid.requestScrollToItem(0)
        }
    }
    val products = remember(matches, selected, sort) {
        matches.filter { selected == "전체" || it.category == selected }.sortedWith(sort.order)
    }
    val inset = LocalTabBarInset.current
    Scaffold(
        topBar = {
            RoomitTopBar(
                title = when (mode) {
                    ProductListMode.SEARCH -> "상품 검색"
                    ProductListMode.CATEGORY -> state.listTitle
                    ProductListMode.LIKED -> "찜한 상품"
                },
                contentPadding = PaddingValues(end = 16.dp),
                onSearch = if (mode == ProductListMode.CATEGORY) onSearch else null,
                query = query,
                onQueryChange = if (!searchMode) null else { value ->
                    query = value
                    grid.requestScrollToItem(0)
                },
                logo = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_left), modifier = Modifier.offset(x = (-3.5).dp).size(18.dp), contentDescription = "뒤로 가기")
                    }
                },
            )
        },
        floatingActionButton = {
            ScrollToTopButton(grid, Modifier.padding(bottom = inset))
        },
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            state = grid,
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = inset + 72.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (mode != ProductListMode.CATEGORY) {
                stickyHeader(key = "searchCategories") {
                    ProductCategoryRow(options, selected) {
                        selected = it
                        grid.requestScrollToItem(0)
                    }
                }
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                ProductHeader("상품 ${products.size}개", sort) {
                    sort = it
                    grid.requestScrollToItem(0)
                }
            }
            if (products.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(when (mode) {
                        ProductListMode.SEARCH -> "검색 결과가 없어요."
                        ProductListMode.CATEGORY -> "이 카테고리에 등록된 상품이 없어요."
                        ProductListMode.LIKED -> "찜한 상품이 없어요."
                    })
                }
            }
            productCards(products, likedIds, onToggleLike, onProduct)
        }
    }
}
