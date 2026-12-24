package com.example.roomit.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.example.roomit.ui.navigation.MainDestination
import kotlin.math.abs

@Composable
internal fun RoomitBottomBar(
    selected: MainDestination,
    cartCount: Int,
    backdrop: GraphicsLayer?,
    onSelect: (MainDestination) -> Unit,
) {
    val tabs = MainDestination.entries
    val target = selected.ordinal.toFloat()
    // 두 점이 서로 다른 속도로 따라가며 방향이 바뀌어도 자연스럽게 이어진다.
    val lead by animateFloatAsState(
        target, spring(dampingRatio = .78f, stiffness = 520f), label = "선택 배경 앞쪽",
    )
    val trail by animateFloatAsState(
        target, spring(dampingRatio = .72f, stiffness = 220f), label = "선택 배경 뒤쪽",
    )
    val colors = MaterialTheme.colorScheme
    val dark = colors.surface.luminance() < .5f
    val glass = if (dark) colors.surface else Color(0xFFFFFDF4)
    val alpha = when {
        backdrop == null -> .94f
        dark -> .82f
        else -> .68f
    }
    Box(
        Modifier.navigationBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp)
            .fillMaxWidth().shadow(6.dp, CircleShape)
            .border(1.dp, Color.White.copy(alpha = if (dark) .2f else .6f), CircleShape),
    ) {
        if (backdrop != null) {
            var origin by remember { mutableStateOf(Offset.Zero) }
            Spacer(Modifier.matchParentSize().onGloballyPositioned { origin = it.positionInRoot() }
                .blur(17.dp).drawBehind {
                    translate(-origin.x, -origin.y) { drawLayer(backdrop) }
                })
        }
        Box(Modifier.fillMaxWidth().background(glass.copy(alpha = alpha)).padding(7.dp)) {
            // 같은 안쪽 영역을 기준으로 탭과 선택 배경의 너비를 계산한다.
            Spacer(
                Modifier.matchParentSize().drawBehind {
                    val w = size.width / tabs.size
                    val middle = (lead + trail) / 2f
                    val position = if (layoutDirection == LayoutDirection.Rtl) tabs.lastIndex - middle else middle
                    // 먼 탭으로 이동할 때도 옆 탭 전체를 덮지 않도록 늘어나는 길이를 제한한다.
                    val stretch = abs(lead - trail).coerceAtMost(.65f)
                    val width = w * (1f + stretch)
                    val left = (position * w - (width - w) / 2f).coerceIn(0f, size.width - width)
                    val right = left + width
                    val h = size.height
                    val r = minOf(w, h) / 2f
                    val neck = h * stretch * .32f
                    val path = Path().apply {
                        moveTo(left + r, 0f)
                        cubicTo(left + r, neck, right - r, neck, right - r, 0f)
                        cubicTo(right - r * .45f, 0f, right, h * .22f, right, h / 2f)
                        cubicTo(right, h * .78f, right - r * .45f, h, right - r, h)
                        cubicTo(right - r, h - neck, left + r, h - neck, left + r, h)
                        cubicTo(left + r * .45f, h, left, h * .78f, left, h / 2f)
                        cubicTo(left, h * .22f, left + r * .45f, 0f, left + r, 0f)
                        close()
                    }
                    drawPath(
                        path,
                        Brush.verticalGradient(listOf(Color(0xEDFFEAA9), colors.primaryContainer.copy(alpha = .9f))),
                    )
                },
            )
            Row(Modifier.fillMaxWidth().selectableGroup().height(IntrinsicSize.Min)) {
                tabs.forEach { tab ->
                    BottomTab(tab, selected == tab, if (tab == MainDestination.Cart) cartCount else 0,
                        { onSelect(tab) }, Modifier.weight(1f).fillMaxHeight())
                }
            }
        }
    }
}

@Composable
private fun BottomTab(
    destination: MainDestination,
    selected: Boolean,
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val emphasis by animateFloatAsState(
        if (selected) 1f else 0f, spring(dampingRatio = .52f, stiffness = 380f), label = "선택 아이콘",
    )
    val tint by animateColorAsState(
        if (selected) colors.onPrimaryContainer else colors.onSurface, tween(180), label = "탭 색상",
    )
    Box(
        modifier.heightIn(min = 50.dp)
            .selectable(
                selected = selected,
                interactionSource = null,
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            )
            .semantics {
                contentDescription = destination.label
                if (count > 0) stateDescription = "상품 ${count}개"
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Icon(
                painterResource(if (selected) destination.selectedIcon else destination.icon),
                contentDescription = null, modifier = Modifier.size(24.dp).graphicsLayer {
                    scaleX = 1f + .09f * emphasis
                    scaleY = scaleX
                    translationY = -1.5.dp.toPx() * emphasis
                }, tint = tint,
            )
            Text(
                destination.label, modifier = Modifier.clearAndSetSemantics {},
                style = MaterialTheme.typography.labelSmall, fontSize = 11.sp, lineHeight = 14.sp,
                fontWeight = FontWeight.SemiBold, color = tint, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        cartBadgeText(count)?.let { label ->
            Badge(
                modifier = Modifier.align(Alignment.TopEnd).padding(end = 2.dp).clearAndSetSemantics {},
                containerColor = colors.primary,
                contentColor = colors.onPrimary,
            ) { Text(label, maxLines = 1) }
        }
    }
}

internal fun cartBadgeText(count: Int): String? = when {
    count <= 0 -> null
    count > 99 -> "99+"
    else -> count.toString()
}
