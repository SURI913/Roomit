package com.example.roomit.ui.home

import com.example.roomit.ui.components.ScrollToTopButton
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.painter.BitmapPainter
import com.example.roomit.ui.components.ProductCardSkeleton
import com.example.roomit.ui.components.SkeletonPlaceholder
import com.example.roomit.ui.components.blurFocus
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import com.example.roomit.R
import com.example.roomit.data.Product
import com.example.roomit.ui.components.ProductCategoryRow
import com.example.roomit.ui.components.ProductHeader
import com.example.roomit.ui.components.ProductSort
import com.example.roomit.ui.components.RoomitTopBar
import com.example.roomit.ui.components.NotificationButton
import com.example.roomit.ui.components.ProductCard
import com.example.roomit.ui.components.won
import com.example.roomit.ui.theme.RoomitTheme


@Composable
internal fun HomeScreen(
    state: HomeUiState,
    onSearch: () -> Unit,
    onCategory: (String) -> Unit,
    likedIds: List<Long> = emptyList(),
    onToggleLike: ((Long) -> Unit)? = null,
    onProductClick: ((Long) -> Unit)? = null,
    images: HomeImages? = null,
    onRetry: () -> Unit = {},
    bottomInset: Dp = 0.dp,
    onArClick: () -> Unit = {},
    onNotifications: () -> Unit = {},
) {
    val (_, category, local) = state
    var sort by rememberSaveable { mutableStateOf(ProductSort.Latest) }
    val filtered = remember(local, sort) { local.sortedWith(sort.order) }
    var previewId by rememberSaveable { mutableStateOf<Long?>(null) }
    val grid = rememberLazyGridState()
    Scaffold(
        topBar = {
            RoomitTopBar(
                title = "Roomit",
                onSearch = onSearch,
                logo = {
                    Image(painterResource(R.drawable.roomit_home_symbol), null, Modifier.size(32.dp))
                },
                actions = { NotificationButton(onNotifications) },
            )
        },
        floatingActionButton = {
            ScrollToTopButton(grid, Modifier.padding(bottom = bottomInset))
        },
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            state = grid,
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 72.dp + bottomInset),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) { PromotionBanner(images, onArClick) }
            stickyHeader(key = "categories") {
                ProductCategoryRow(state.categories, category) {
                    onCategory(it)
                    if (grid.firstVisibleItemIndex > 0) grid.requestScrollToItem(1)
                }
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                ProductHeader("상품 둘러보기", sort) { sort = it }
            }
            when (state.catalogState) {
                LoadState.Pending, LoadState.Loading -> items(4) {
                    ProductCardSkeleton(state.catalogState == LoadState.Loading)
                }
                is LoadState.Error -> item(span = { GridItemSpan(maxLineSpan) }) {
                    CatalogError(onRetry)
                }
                is LoadState.Ready -> if (filtered.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text("조건에 맞는 상품이 없어요.", modifier = Modifier.padding(vertical = 24.dp))
                    }
                }
            }
            productCards(filtered, likedIds, onToggleLike) { id ->
                if (onProductClick != null) onProductClick(id) else previewId = id
            }
        }
    }

    filtered
        .firstOrNull { it.id == previewId }
        ?.let { product ->
            HomeDialog(product.name, product.category + " · " + won(product.priceWon)) {
                previewId = null
            }
        }
}

// 상단 베너
@Composable
private fun PromotionBanner(images: HomeImages?, onClick: () -> Unit) {
    val size = Modifier.fillMaxWidth().aspectRatio(2061f / 763f)
    Surface(modifier = size, shape = RoundedCornerShape(12.dp)) {
        HomeImageSlot(
            R.drawable.roomit_home_banner, images,
            placeholder = { if (it) SkeletonPlaceholder(Modifier.fillMaxSize()) else Spacer(Modifier.fillMaxSize()) },
            modifier = Modifier.fillMaxSize(),
        ) { bitmap, focus ->
            Surface(onClick = onClick) {
                Image(
                    painter = bitmap?.let { BitmapPainter(it) } ?: painterResource(R.drawable.roomit_home_banner),
                    contentDescription = "사기 전에, 내 방에 놓아보세요. AR로 미리 배치하기",
                    modifier = Modifier.fillMaxSize().blurFocus(focus),
                    contentScale = ContentScale.Fit,
                )
            }
        }
    }
}

@Composable
private fun HomeDialog(title: String, message: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = { TextButton(onClick = onDismiss) { Text("확인") } },
    )
}

@Preview(showBackground = true, apiLevel = 36)
@Composable
private fun HomeScreenPreview() {
    RoomitTheme(dynamicColor = false) {
        HomeScreen(
            HomeUiState("", "전체", emptyList()),
            {},
            {},
        )
    }
}

@Preview(name = "홈 로딩", showBackground = true, widthDp = 360)
@Composable
private fun HomeSkeletonPreview() {
    RoomitTheme(dynamicColor = false) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Surface(shape = RoundedCornerShape(12.dp)) {
                SkeletonPlaceholder(Modifier.fillMaxWidth().aspectRatio(2061f / 763f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(2) { Box(Modifier.weight(1f)) { ProductCardSkeleton(true) } }
            }
        }
    }
}

@Composable
private fun CatalogError(onRetry: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("상품 목록을 불러오지 못했어요.")
        TextButton(onClick = onRetry) { Text("다시 시도") }
    }
}

@Preview(name = "홈 오류", showBackground = true, widthDp = 360)
@Composable
private fun CatalogErrorPreview() {
    RoomitTheme(dynamicColor = false) { CatalogError {} }
}

internal fun LazyGridScope.productCards(
    products: List<Product>,
    likedIds: List<Long>,
    onToggleLike: ((Long) -> Unit)?,
    onProduct: (Long) -> Unit,
) {
    items(products, key = { it.id }) { product ->
        ProductCard(
            product = product,
            liked = product.id in likedIds,
            onToggleLike = onToggleLike,
        ) { onProduct(product.id) }
    }
}
