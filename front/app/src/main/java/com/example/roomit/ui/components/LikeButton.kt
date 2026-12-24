package com.example.roomit.ui.components

import androidx.compose.ui.res.painterResource
import com.example.roomit.R
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal const val UnlikeDurationMillis = 220

/** 이미 찜한 상품을 처음 표시할 때는 모션 없이 현재 상태만 보여준다. */
@Composable
internal fun LikeButton(
    productName: String,
    liked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val tint by animateColorAsState(
        if (liked) colors.error else colors.onSurfaceVariant, tween(150), label = "찜 색상",
    )
    val progress = remember { Animatable(1f) }
    var previous by remember { mutableStateOf(liked) }
    LaunchedEffect(liked) {
        if (previous != liked) {
            previous = liked
            progress.snapTo(0f)
            progress.animateTo(1f, tween(if (liked) 420 else UnlikeDurationMillis))
        }
    }
    IconToggleButton(
        checked = liked,
        onCheckedChange = { onToggle() },
        modifier = modifier.size(48.dp),
    ) {
        if (liked) {
            Canvas(Modifier.size(48.dp)) {
                val t = progress.value
                if (t < 1f) {
                    val distance = size.minDimension * (0.23f + 0.24f * t)
                    repeat(8) { index ->
                        val angle = index * PI / 4
                        drawCircle(
                            if (index % 2 == 0) colors.error else colors.tertiaryContainer,
                            radius = 2.dp.toPx() * (1f - t),
                            center = center + Offset(cos(angle).toFloat(), sin(angle).toFloat()) * distance,
                        )
                    }
                }
            }
        }
        Icon(
            painterResource(if (liked) R.drawable.ic_heart_selected else R.drawable.ic_heart),
            contentDescription = "$productName 찜",
            modifier = Modifier.size(21.dp).graphicsLayer {
                val wave = sin(PI * progress.value).toFloat()
                scaleX = 1f + wave * (if (liked) 0.32f else -0.22f)
                scaleY = scaleX
            },
            tint = tint,
        )
    }
}
