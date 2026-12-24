package com.example.roomit.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.roomit.data.Product

/** 상품 이미지와 카테고리, 이름, 가격을 표시하고 클릭을 호출 화면에 전달한다. */
@Composable
internal fun ProductCard(
    product: Product,
    liked: Boolean = false,
    onToggleLike: ((Long) -> Unit)? = null,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Box(
            modifier =
                Modifier.fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center,
        ) {
            ProductPhoto(product.imageUrl, product.name, Modifier.fillMaxSize())
            if (product.modelAsset != null) {
                Surface(
                    modifier = Modifier.align(Alignment.BottomStart).padding(8.dp),
                    color = colors.primaryContainer,
                    contentColor = colors.onPrimaryContainer,
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text("AR 지원", Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall)
                }
            }
            if (onToggleLike != null) {
                key(product.id) {
                    LikeButton(product.name, liked, { onToggleLike(product.id) }, Modifier.align(Alignment.TopEnd))
                }
            }
        }
        Column(Modifier.padding(horizontal = 2.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = product.category,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = product.name,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = won(product.priceWon),
                style = MaterialTheme.typography.titleSmall,
                color = colors.primary,
            )
        }
    }
}
