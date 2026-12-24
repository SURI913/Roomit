package com.example.roomit.ui.product

import androidx.compose.foundation.Image
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.example.roomit.ui.order.ReviewFields
import com.example.roomit.ui.theme.RoomitYellow
import kotlinx.coroutines.launch
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.*
import androidx.compose.ui.res.painterResource
import com.example.roomit.R
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import com.example.roomit.data.*
import com.example.roomit.ui.components.*
import com.example.roomit.ui.home.*

@Composable
internal fun ProductDetailScreen(
    product: Product,
    reviews: ReviewRepository,
    liked: Boolean,
    toggleLike: () -> Unit,
    back: () -> Unit,
    ar: () -> Unit,
    cart: () -> Unit,
    stores: () -> Unit,
) {

    ActionBottomSheet(
        actions = {
            SheetOutlinedButton(
                enabled = product.modelAsset != null,
                onClick = ar,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (product.modelAsset != null) "내 방에 AR로 배치해 보기" else "AR 모델 준비 중")
            }
            Button(onClick = cart, modifier = Modifier.fillMaxWidth()) { Text("장바구니 담기") }
        },
    ) { bottomInset ->
        Frame(
            "상품 상세", back,
            horizontalPadding = 0.dp,
            scrollToTopInset = bottomInset,
            bottomPadding = bottomInset,
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ProductImage(product, Modifier.fillMaxWidth().aspectRatio(1.2f))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        product.name,
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    LikeButton(product.name, liked, toggleLike)
                }
                Text(product.category)
                SummaryRow("크기", product.dimensions)
                SummaryRow("가격", won(product.priceWon))
                MenuRow("가까운 매장 찾기", emphasized = true, onClick = stores)
            }
            ProductDetailTabs(product, reviews)
        }
    }
}

private enum class DetailTab(val label: String) {
    Info("상품정보"), Reviews("리뷰")
}

@Composable
private fun ProductDetailTabs(product: Product, reviews: ReviewRepository) {
    var selected by rememberSaveable(product.id) { mutableStateOf(DetailTab.Info) }
    var summary by remember(product.id) { mutableStateOf<ReviewSummary?>(null) }
    var count by remember(product.id) { mutableStateOf<Int?>(null) }
    var refresh by remember(product.id) { mutableIntStateOf(0) }
    var summaryFailed by remember(product.id) { mutableStateOf(false) }
    LaunchedEffect(product.id, reviews, refresh) {
        summaryFailed = false
        try {
            val result = reviews.summary(product.id)
            summary = result
            count = result.reviewCount
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            summaryFailed = true
        }
    }
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().selectableGroup()) {
        DetailTab.entries.forEach { tab ->
            val active = selected == tab
            Tab(
                selected = active,
                onClick = { selected = tab },
                modifier = Modifier.weight(1f),
                selectedContentColor = colors.onSurface,
                unselectedContentColor = colors.onSurfaceVariant,
            ) {
                Box(Modifier.heightIn(min = 52.dp), contentAlignment = Alignment.Center) {
                    Text(
                        if (tab == DetailTab.Reviews && count != null) "리뷰 ($count)" else tab.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                    )
                }
                HorizontalDivider(
                    thickness = 2.dp,
                    color = if (active) colors.onSurface else colors.outlineVariant,
                )
            }
        }
    }
    when (selected) {
        DetailTab.Info -> Image(
            painter = painterResource(R.drawable.roomit_chair_full),
            contentDescription = "룸잇 스타일링 예시. 크림색 의자의 소재와 공간별 배치, 추천 색상, AR로 미리 배치하는 모습",
            contentScale = ContentScale.FillWidth,
            modifier = Modifier.fillMaxWidth(),
        )
        DetailTab.Reviews -> Column(Modifier.fillMaxWidth()) {
            when {
                summaryFailed -> TextButton(onClick = { refresh++ }) { Text("평균 별점 다시 불러오기") }
                summary != null -> AverageRating(checkNotNull(summary).averageRating)
                else -> LinearProgressIndicator(Modifier.fillMaxWidth())
            }
            ProductReviews(product.id, reviews) { total, changed ->
                count = total
                if (changed || summary?.reviewCount?.let { it != total } == true) {
                    summary = null
                    refresh++
                }
            }
        }
    }
}

@Composable
private fun AverageRating(rating: Double) {
    val score = "%.1f".format(java.util.Locale.ROOT, rating)
    Row(
        Modifier.fillMaxWidth().padding(vertical = 20.dp)
            .clearAndSetSemantics { contentDescription = "평균 별점 5점 중 ${score}점" },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(5) { index ->
            val fraction = (rating - index).coerceIn(0.0, 1.0).toFloat()
            val style = MaterialTheme.typography.headlineMedium
            Box {
                Text("★", style = style, color = MaterialTheme.colorScheme.outlineVariant)
                Text("★", style = style, color = RoomitYellow, modifier = Modifier.drawWithContent {
                    clipRect(right = size.width * fraction) { this@drawWithContent.drawContent() }
                })
            }
        }
        Spacer(Modifier.width(12.dp))
        Text("$score / 5", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    }
    HorizontalDivider()
}

@Composable
private fun ProductReviews(product: Long, reviews: ReviewRepository, onCount: (Int, Boolean) -> Unit) {
    var items by remember(product) { mutableStateOf(emptyList<Review>()) }
    var page by remember(product) { mutableIntStateOf(1) }
    var total by remember(product) { mutableIntStateOf(0) }
    var retry by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(product, page, retry) {
        loading = true
        failed = false
        try {
            val result = reviews.page(product, page)
            items = (items + result.items).distinctBy { it.reviewId }
            total = result.totalCount
            onCount(total, false)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            failed = true
        } finally {
            loading = false
        }
    }
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items.forEach { review ->
            key(review.reviewId) {
                Row(Modifier.clearAndSetSemantics { contentDescription = "별점 5점 중 ${review.rating}점" }) {
                    for (score in 1..5) {
                        Text("★", style = MaterialTheme.typography.titleLarge,
                            color = if (score <= review.rating) RoomitYellow else MaterialTheme.colorScheme.outlineVariant)
                    }
                }
                Text(review.userName, style = MaterialTheme.typography.titleSmall)
                Text(review.content, style = MaterialTheme.typography.bodyMedium)
                if (reviews.isMine(review)) {
                    ReviewActions(product, review, reviews, loading) { saved ->
                        if (saved == null) {
                            items = items.filterNot { it.reviewId == review.reviewId }
                            total--
                            onCount(total, true)
                            if (page * 20 <= total) {
                                items = emptyList()
                                page = 1
                                retry++
                            }
                        } else {
                            onCount(total, true)
                            items = items.map { if (it.reviewId == saved.reviewId) saved else it }
                        }
                    }
                }
            }
            HorizontalDivider()
        }
        when {
            loading -> CircularProgressIndicator()
            failed -> TextButton(onClick = { retry++ }) { Text("리뷰를 불러오지 못했어요. 다시 시도") }
            total == 0 -> Text("아직 등록된 리뷰가 없어요.")
            page * 20 < total -> TextButton(onClick = { page++ }) { Text("리뷰 더 보기") }
        }
    }
}

@Composable
private fun ReviewActions(
    product: Long, review: Review, reviews: ReviewRepository, loading: Boolean,
    onChanged: (Review?) -> Unit,
) {
    var editing by rememberSaveable { mutableStateOf(false) }
    var rating by rememberSaveable(review.rating) { mutableIntStateOf(review.rating) }
    var content by rememberSaveable(review.content) { mutableStateOf(review.content) }
    var confirm by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun submit(delete: Boolean) {
        if (busy) return
        busy = true
        error = null
        scope.launch {
            try {
                if (delete) {
                    reviews.delete(product, review.reviewId)
                    onChanged(null)
                } else {
                    onChanged(reviews.save(product, review.reviewId, rating, content))
                    editing = false
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                error = if (delete) "리뷰 삭제에 실패했어요. 다시 시도해 주세요."
                    else "수정 내용을 저장하지 못했어요. 다시 시도해 주세요."
            } finally {
                busy = false
            }
        }
    }

    if (editing) ReviewFields(rating, content, busy, { rating = it }, { content = it })
    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (editing) {
            OutlinedButton(onClick = { editing = false; error = null },
                enabled = !busy, modifier = Modifier.weight(1f)) { Text("취소") }
            Button(onClick = { submit(false) }, enabled = !busy && !loading && content.isNotBlank(),
                modifier = Modifier.weight(1f)) { Text(if (busy) "저장 중…" else "저장") }
        } else {
            OutlinedButton(onClick = {
                rating = review.rating
                content = review.content
                error = null
                editing = true
            }, enabled = !busy, modifier = Modifier.weight(1f)) { Text("리뷰 수정") }
            OutlinedButton(onClick = { confirm = true }, enabled = !busy && !loading,
                modifier = Modifier.weight(1f)) {
                Text(if (busy) "삭제 중…" else "리뷰 삭제", color = MaterialTheme.colorScheme.error)
            }
        }
    }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text("리뷰를 삭제할까요?") },
        text = { Text("삭제한 리뷰는 복구할 수 없어요.") },
        confirmButton = {
            TextButton(onClick = { confirm = false; submit(true) }) { Text("삭제") }
        },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("취소") } },
    )
}
