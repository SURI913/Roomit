package com.example.roomit.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.clip

@Composable
internal fun SkeletonPlaceholder(modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val pulse by rememberInfiniteTransition(label = "로딩").animateFloat(
        0f, 1f, infiniteRepeatable(tween(1200), RepeatMode.Reverse), label = "밝기",
    )
    Spacer(modifier.drawBehind {
        drawRect(lerp(colors.outlineVariant, colors.surfaceVariant, pulse), alpha = .55f + .35f * pulse)
    })
}

@Composable
internal fun ProductCardSkeleton(visible: Boolean) {
    Column(Modifier.fillMaxWidth().alpha(if (visible) 1f else 0f).clearAndSetSemantics {
        if (visible) contentDescription = "상품 불러오는 중"
    }) {
        val image = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(14.dp))
        if (visible) SkeletonPlaceholder(image) else Spacer(image)
        val type = MaterialTheme.typography
        Column(Modifier.padding(horizontal = 2.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            // 실제 카드와 같은 글꼴 높이를 예약해 글꼴 배율이 달라도 위치를 유지한다.
            listOf(type.labelMedium to .35f, type.bodyMedium to .85f, type.titleSmall to .55f).forEach { (style, width) ->
                Box(Modifier.fillMaxWidth(width), contentAlignment = Alignment.CenterStart) {
                    Text(" ", style = style)
                    if (visible) SkeletonPlaceholder(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)))
                }
            }
        }
    }
}
