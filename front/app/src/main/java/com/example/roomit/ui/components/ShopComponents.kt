package com.example.roomit.ui.components

import androidx.compose.ui.res.painterResource
import com.example.roomit.R
import androidx.compose.foundation.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import com.example.roomit.ui.theme.RoomitBrown
import com.example.roomit.ui.theme.RoomitWhite
import com.example.roomit.ui.theme.RoomitGray100
import coil.compose.SubcomposeAsyncImage
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.roomit.data.*
import com.example.roomit.ui.components.*
import java.text.NumberFormat
import java.util.Locale

internal val LocalTabBarInset = compositionLocalOf { 0.dp }

internal fun won(value: Number) = NumberFormat.getIntegerInstance(Locale.KOREA).format(value) + "원"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun Frame(
    title: String,
    back: (() -> Unit)? = null,
    action: (@Composable () -> Unit)? = null,
    topActions: @Composable RowScope.() -> Unit = {},
    horizontalPadding: androidx.compose.ui.unit.Dp = 16.dp,
    scrollToTopInset: androidx.compose.ui.unit.Dp? = null,
    bottomPadding: androidx.compose.ui.unit.Dp = 12.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val tabInset = LocalTabBarInset.current
    val scroll = rememberScrollState()
    Scaffold(
        floatingActionButton = {
            if (scrollToTopInset != null) {
                ScrollToTopButton(scroll, Modifier.padding(bottom = scrollToTopInset))
            }
        },
        topBar = {
            if (back == null) {
                RoomitTopBar(title, actions = topActions)
            } else {
                TopAppBar(
                    title = { Text(title) },
                    actions = topActions,
                    navigationIcon = { IconButton(onClick = back) { Icon(painterResource(R.drawable.ic_left), "뒤로 가기", Modifier.size(18.dp)) } },
                )
            }
        },
        bottomBar = {
            if (action != null) {
                Surface(
                    modifier = Modifier.padding(bottom = tabInset),
                    tonalElevation = 3.dp,
                ) {
                    Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp)) {
                        action()
                    }
                }
            }
        },
    ) { insets ->
        // 탭 화면에서는 고정 버튼과 하단바 뒤로 스크롤하고 마지막 항목은 그 위에 멈춘다.
        val overlay = if (action == null) tabInset else insets.calculateBottomPadding()
        val direction = androidx.compose.ui.platform.LocalLayoutDirection.current
        val viewport = if (tabInset > 0.dp) {
            Modifier.padding(
                start = insets.calculateStartPadding(direction),
                top = insets.calculateTopPadding(),
                end = insets.calculateEndPadding(direction),
            )
        } else Modifier.padding(insets)
        Column(
            Modifier.fillMaxSize()
                .then(viewport)
                .verticalScroll(scroll)
                .padding(bottom = if (tabInset > 0.dp) overlay else 0.dp)
                .padding(horizontal = horizontalPadding)
                .padding(top = 12.dp, bottom = bottomPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}

@Composable
internal fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
}

@Composable
internal fun SummaryRow(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, Modifier.weight(1.4f), fontWeight = FontWeight.Medium)
    }
    HorizontalDivider()
}

@Composable
internal fun MenuRow(label: String, emphasized: Boolean = false, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = if (emphasized) RoomitBrown else MaterialTheme.colorScheme.surfaceVariant,
        contentColor = if (emphasized) RoomitWhite else contentColorFor(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label)
            Icon(painterResource(R.drawable.ic_right), null, Modifier.size(15.dp))
        }
    }
}

@Composable
internal fun categoryChipBorder(selected: Boolean) = BorderStroke(
    1.dp,
    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
)

@Composable
internal fun categoryChipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = RoomitBrown,
    selectedLabelColor = RoomitWhite,
)

@Composable
internal fun ProductCategoryRow(options: List<String>, selected: String, onSelect: (String) -> Unit) {
    LazyRow(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(options) { option ->
            FilterChip(
                selected = selected == option,
                onClick = { onSelect(option) },
                label = { Text(option) },
                colors = categoryChipColors(),
                shape = CircleShape,
            )
        }
    }
}

@Composable
internal fun Choices(options: List<String>, selected: List<String>, select: (String) -> Unit) {
    TwoColumnRows(options, 8.dp) { option ->
        FilterChip(
            selected = option in selected,
            colors = categoryChipColors(),
            border = categoryChipBorder(option in selected),
            onClick = { select(option) },
            label = { Text(option) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun <T> TwoColumnRows(items: List<T>, gap: androidx.compose.ui.unit.Dp, content: @Composable (T) -> Unit) {
    items.chunked(2).forEach { row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            row.forEach { item -> Box(Modifier.weight(1f)) { content(item) } }
            if (row.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
internal fun ProductImage(product: Product, modifier: Modifier) {
    ProductPhoto(product.imageUrl, product.name, modifier.clip(RoundedCornerShape(12.dp)))
}

@Composable
internal fun ProductPhoto(url: String?, name: String, modifier: Modifier) {
    SubcomposeAsyncImage(
        model = url,
        contentDescription = name,
        modifier = modifier.background(RoomitGray100).wrapContentSize(Alignment.Center).fillMaxSize(0.86f),
        contentScale = ContentScale.Fit,
        loading = {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
            }
        },
        error = {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("이미지 없음", style = MaterialTheme.typography.labelSmall)
            }
        },
    )
}

@Composable
internal fun ProductRows(
    items: List<Product>,
    onProduct: (Long) -> Unit,
    likedIds: Set<Long> = emptySet(),
    onUnlike: ((Long) -> Unit)? = null,
) {
    TwoColumnRows(items, 12.dp) { product ->
        ProductCard(product, liked = product.id in likedIds, onToggleLike = onUnlike) {
            onProduct(product.id)
        }
    }
}
