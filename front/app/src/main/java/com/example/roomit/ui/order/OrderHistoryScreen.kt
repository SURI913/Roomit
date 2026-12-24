package com.example.roomit.ui.order

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.roomit.R
import com.example.roomit.data.OrderRecord
import com.example.roomit.ui.components.won
import com.example.roomit.data.OrderItem
import com.example.roomit.ui.components.ProductPhoto
import com.example.roomit.data.ReviewRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun OrderHistoryScreen(model: OrderViewModel, reviews: ReviewRepository, onBack: () -> Unit, onProduct: (Long) -> Unit, onReview: (OrderItem) -> Unit) {
    val scope = rememberCoroutineScope()
    val actions = remember(reviews) { OrderReviews(reviews, scope) }
    var selected by remember { mutableStateOf<Long?>(null) }
    var next by remember(model.months) { mutableIntStateOf(0) }
    LaunchedEffect(model.months, next) { model.load(reset = next == 0) }
    selected?.let { id ->
        ModalBottomSheet(onDismissRequest = { selected = null }) {
            OrderDetails(model, id, actions, onProduct = { productId ->
                selected = null
                onProduct(productId)
            }, onReview = onReview)
        }
    }
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("주문 내역", style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_left), modifier = Modifier.size(18.dp), contentDescription = "뒤로 가기")
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(3, 6, 12, 60).forEach { months ->
                        FilterChip(selected = model.months == months,
                            onClick = { model.months = months }, label = { Text("${months}개월") })
                    }
                }
            }
            items(model.orders, key = { it.orderId }) { order ->
                var retry by remember { mutableIntStateOf(0) }
                var failed by remember { mutableStateOf(false) }
                LaunchedEffect(order.orderId, order.items, retry) {
                    failed = false
                    failed = !model.loadItems(order)
                }
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${order.orderedAt.take(10)} · 주문번호 ${order.orderId}")
                        Text("${order.label} · ${order.method}")
                        if (order.items.isNullOrEmpty()) {
                            if (!failed) LinearProgressIndicator(Modifier.fillMaxWidth())
                            else TextButton(onClick = { retry++ }) { Text("주문 상품 다시 불러오기") }
                        }
                        order.items.orEmpty().forEach { product ->
                            OrderProduct(actions, product, model.image(product), order.status != "CANCELLED", onProduct, onReview)
                        }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Text("총 ${won(order.totalAmount)}", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                            TextButton(onClick = { selected = order.orderId }) { Text("주문 정보") }
                        }
                    }
                }
            }
            item {
                when {
                    model.loading -> CircularProgressIndicator()
                    model.error != null -> {
                        Text(model.error.orEmpty())
                        TextButton(onClick = { next++ }) { Text("다시 시도") }
                    }
                    model.orders.isEmpty() -> Text("선택한 기간에 주문 내역이 없어요.")
                    model.more -> TextButton(onClick = { next++ }) { Text("더 보기") }
                }
            }
        }
    }
}

@Composable
private fun OrderDetails(model: OrderViewModel, id: Long, actions: OrderReviews, onProduct: (Long) -> Unit, onReview: (OrderItem) -> Unit) {
    var detail by remember(id) { mutableStateOf<OrderRecord?>(null) }
    var error by remember(id) { mutableStateOf<String?>(null) }
    var retry by remember { mutableIntStateOf(0) }
    LaunchedEffect(id, retry) {
        error = null
        try {
            detail = model.detail(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = orderError(e)
        }
    }
    LazyColumn(Modifier.fillMaxWidth().navigationBarsPadding(), contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("주문 상세 · $id", style = MaterialTheme.typography.titleLarge) }
        val order = detail
        if (order == null) {
            item {
                if (error == null) CircularProgressIndicator()
                else TextButton(onClick = { retry++ }) { Text("${error} 다시 시도") }
            }
        } else {
            item {
                Text(order.orderedAt.take(16).replace('T', ' '))
                Text("${order.method} · ${order.label}")
                order.pickupStoreName?.let { Text(it) }
                order.deliveryAddress?.let { Text("${order.deliveryZipcode.orEmpty()} $it") }
                order.deliveryPhone?.let { Text(it) }
            }
            items(order.items.orEmpty()) { product ->
                OrderProduct(actions, product, model.image(product), order.status != "CANCELLED", onProduct, onReview)
            }
            item { Text("총 ${won(order.totalAmount)}", style = MaterialTheme.typography.titleLarge) }
        }
    }
}

@Composable
private fun OrderProduct(actions: OrderReviews, product: OrderItem, image: String?, canReview: Boolean, onProduct: (Long) -> Unit, onReview: (OrderItem) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HorizontalDivider()
        Row(
            Modifier.fillMaxWidth().clickable { onProduct(product.productId) },
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        ) {
            ProductPhoto(image, product.productName, Modifier.size(72.dp))
            Column(Modifier.weight(1f)) {
                Text(product.productName, style = MaterialTheme.typography.titleSmall)
                Text("${won(product.unitPrice)} × ${product.quantity}개", style = MaterialTheme.typography.bodySmall)
                Text(won(product.subtotal), style = MaterialTheme.typography.titleMedium)
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            ) {
                Text("상세 보기", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                Icon(painterResource(R.drawable.ic_right), null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
            }
        }
        if (canReview) ReviewButtons(actions, product) { onReview(product) }
    }
}

private data class ReviewStatus(val id: Long? = null, val busy: Boolean = false, val failed: Boolean = false)

// Share one lookup and deletion state across repeated purchases and the detail sheet.
private class OrderReviews(private val reviews: ReviewRepository, private val scope: CoroutineScope) {
    private val states = mutableStateMapOf<Long, ReviewStatus>()
    operator fun get(product: Long) = states[product]

    fun load(product: Long) {
        if (states[product]?.busy == true) return
        states[product] = ReviewStatus(busy = true)
        scope.launch {
            states[product] = try {
                ReviewStatus(reviews.mine(product)?.reviewId)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                ReviewStatus(failed = true)
            }
        }
    }

    fun delete(product: Long, id: Long) {
        if (states[product] != ReviewStatus(id)) return
        states[product] = ReviewStatus(id, busy = true)
        scope.launch {
            states[product] = try {
                reviews.delete(product, id)
                ReviewStatus()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                ReviewStatus(id, failed = true)
            }
        }
    }
}

@Composable
private fun ReviewButtons(actions: OrderReviews, product: OrderItem, edit: () -> Unit) {
    val key = product.productId
    val status = actions[key]
    val id = status?.id
    var confirm by remember(key) { mutableStateOf(false) }
    LaunchedEffect(actions, key) {
        if (actions[key] == null) actions.load(key)
    }
    when {
        status == null || status.busy -> OutlinedButton({}, Modifier.fillMaxWidth(), enabled = false) {
            Text(if (id == null) "후기 확인 중…" else "삭제 중…")
        }
        status.failed -> OutlinedButton({ actions.load(key) }, Modifier.fillMaxWidth()) {
            Text(if (id == null) "후기 조회 실패 · 다시 시도" else "삭제 결과 확인 실패 · 다시 조회")
        }
        id == null -> OutlinedButton(edit, Modifier.fillMaxWidth()) { Text("후기쓰기") }
        else -> {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(edit, Modifier.weight(1f)) { Text("후기 수정") }
                OutlinedButton({ confirm = true }, Modifier.weight(1f)) {
                    Text("후기 삭제", color = MaterialTheme.colorScheme.error)
                }
            }
            if (confirm) AlertDialog(
                onDismissRequest = { confirm = false },
                title = { Text("후기를 삭제할까요?") },
                text = { Text("‘${product.productName}’ 후기를 삭제하면 복구할 수 없어요.") },
                confirmButton = {
                    TextButton(onClick = {
                        confirm = false
                        actions.delete(key, id)
                    }) { Text("삭제") }
                },
                dismissButton = { TextButton(onClick = { confirm = false }) { Text("취소") } },
            )
        }
    }
}
