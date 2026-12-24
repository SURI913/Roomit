package com.example.roomit.ui.cart

import androidx.compose.ui.platform.LocalContext
import com.example.roomit.hasLocationPermission
import com.example.roomit.ui.store.currentLocation
import kotlinx.coroutines.CancellationException
import androidx.compose.ui.res.painterResource
import com.example.roomit.R
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.roomit.data.*
import com.example.roomit.ui.components.*

@Composable
internal fun CartScreen(
    model: CartViewModel,
    server: ServerRepository,
    checkout: () -> Unit,
) {
    with(model.uiState) {
        val context = LocalContext.current
        var retry by remember { mutableIntStateOf(0) }
        val active = pickup && lines.isNotEmpty()
        val allowed = context.hasLocationPermission()
        var selected by remember(active, lines, allowed, retry) { mutableStateOf<PickupStore?>(null) }
        var message by remember(active, lines, allowed, retry) { mutableStateOf("픽업 매장을 찾고 있어요.") }
        LaunchedEffect(active, lines, allowed, retry) {
            if (!active) return@LaunchedEffect
            try {
                val location = if (allowed) currentLocation(context) else null
                if (location == null) {
                    message = "100km 이내 매장을 찾으려면 위치 권한과 위치 설정을 확인해 주세요."
                    return@LaunchedEffect
                }
                val store = findPickupStore(lines) { id ->
                    server.stores(id, location.latitude, location.longitude)
                }
                selected = store?.let { PickupStore(it.storeId, it.name) }
                message = when {
                    store == null -> "100km 이내에 모든 상품을 픽업할 수 있는 매장이 없어요."

                    else -> "현재 위치에서 ${store.distanceKm} km · 전 상품 픽업 가능"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                message = "매장 재고를 확인하지 못했어요."
            }
        }
        LaunchedEffect(model) { model.refresh() }
        var confirmClear by remember { mutableStateOf(false) }
        val enabled = !model.busy && !model.failed
        if (confirmClear) {
            AlertDialog(
                onDismissRequest = { confirmClear = false },
                title = { Text("장바구니를 비울까요?") },
                text = { Text("담아 둔 상품을 모두 삭제합니다.") },
                confirmButton = {
                    TextButton(onClick = { confirmClear = false; model.clearAll() }, enabled = enabled) {
                        Text("전체 삭제")
                    }
                },
                dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("취소") } },
            )
        }
        Frame("장바구니") {
            if (model.busy && lines.isEmpty()) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            } else if (model.failed && !model.busy) {
                Text("장바구니 요청에 실패했어요. 목록을 다시 불러와 주세요.", color = MaterialTheme.colorScheme.error)
                TextButton(onClick = { model.refresh() }) { Text("다시 불러오기") }
            }
            if (lines.isNotEmpty()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically) {
                    Text("총 ${itemCount}개")
                    TextButton(onClick = { confirmClear = true }, enabled = enabled) { Text("전체 삭제") }
                }
            } else if (enabled) {
                Text("장바구니가 비어 있어요.")
            }
            lines.forEach { line ->
                val product = line.product
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        ProductImage(product, Modifier.size(88.dp))
                        Column(Modifier.weight(1f)) {
                            Row(Modifier.fillMaxWidth()) {
                                Text(product.name, Modifier.weight(1f).padding(end = 8.dp), fontWeight = FontWeight.Bold)
                                IconButton(
                                    onClick = { model.remove(line) },
                                    enabled = enabled,
                                    modifier = Modifier.size(24.dp),
                                ) {
                                    Icon(
                                        painterResource(R.drawable.ic_plus),
                                        "${product.name} 장바구니에서 삭제",
                                        Modifier.size(18.dp).rotate(45f),
                                    )
                                }
                            }
                            if (product.dimensions.isNotBlank()) Text(product.dimensions)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { model.decrease(line) }, enabled = enabled) {
                                    Icon(painterResource(R.drawable.ic_minus), "수량 감소", Modifier.size(16.dp))
                                }
                                Text(line.quantity.toString())
                                IconButton(onClick = { model.increase(line) }, enabled = enabled) {
                                    Icon(painterResource(R.drawable.ic_plus), "수량 증가", Modifier.size(16.dp))
                                }
                            }
                            Text(won(line.subtotal), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            SectionTitle("수령 방법")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(false, true).forEach { store ->
                    Surface(
                        selected = pickup == store,
                        onClick = { model.selectPickup(store) },
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        color =
                            if (pickup == store) MaterialTheme.colorScheme.secondaryContainer
                            else MaterialTheme.colorScheme.surface,
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Text(if (store) "매장 픽업" else "택배 배송", fontWeight = FontWeight.Bold)
                            Text(
                                if (store) selected?.name ?: "가까운 매장 찾기" else "배송지 입력",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }
            if (active) {
                Text(message)
                TextButton(onClick = { retry++ }) { Text("매장 다시 찾기") }
            }
            SummaryRow("상품 금액", won(total))
            SummaryRow("배송비", "무료")
            SummaryRow("결제 금액", won(total))
            Button(
                onClick = { model.selectStore(selected); checkout() },
                enabled = enabled && lines.isNotEmpty() && (!pickup || selected != null),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(won(total) + " 주문하기")
            }
        }
    }
}
