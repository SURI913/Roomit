package com.example.roomit.ui.account

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.roomit.ui.components.ProductCard
import androidx.compose.runtime.*
import com.example.roomit.data.Product
import com.example.roomit.ui.components.UnlikeDurationMillis
import kotlinx.coroutines.delay

/** 찜 상태는 즉시 반영하고 해제 모션이 끝난 뒤에만 목록을 재배치한다. */
@Composable
internal fun rememberDisplayedLikes(products: List<Product>): List<Product> {
    var displayed by remember { mutableStateOf(products) }
    val likedIds = products.mapTo(mutableSetOf()) { it.id }
    LaunchedEffect(products) {
        if (displayed.any { it.id !in likedIds }) delay(UnlikeDurationMillis.toLong())
        displayed = products
    }
    return displayed
}

@Composable
internal fun LikedProductRows(
    products: List<Product>,
    detail: (Long) -> Unit,
    toggle: (Long) -> Unit,
) {
    val displayed = rememberDisplayedLikes(products)
    val likedIds = products.mapTo(mutableSetOf()) { it.id }
    if (displayed.isEmpty()) {
        Text("찜한 상품이 없어요.")
    } else {
        LazyRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(displayed, key = { it.id }) { product ->
                Box(Modifier.width(156.dp)) {
                    ProductCard(product, liked = product.id in likedIds, onToggleLike = toggle) {
                        detail(product.id)
                    }
                }
            }
        }
    }
}
