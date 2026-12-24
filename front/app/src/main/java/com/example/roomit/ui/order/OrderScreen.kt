package com.example.roomit.ui.order

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.roomit.R
import com.example.roomit.data.OrderRecord
import com.example.roomit.ui.components.Frame
import com.example.roomit.ui.components.won

@Composable
internal fun OrderScreen(order: OrderRecord?, onOrders: () -> Unit, onHome: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    val button = Modifier.fillMaxWidth().heightIn(min = 48.dp)
    Frame(
        title = "주문 완료",
        action = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onOrders, modifier = button, shape = shape) {
                    Text("주문 내역 보기")
                }
                Button(onClick = onHome, modifier = button, shape = shape) {
                    Text("홈으로")
                }
            }
        },
    ) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                shape = CircleShape,
                border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.06f),
            ) {
                Icon(
                    painterResource(R.drawable.ic_check), contentDescription = null,
                    modifier = Modifier.padding(16.dp).size(28.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(Modifier.height(18.dp))
            Text("주문이 완료되었습니다", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text(
                order?.let { "주문 번호  ${it.orderId}" } ?: "주문 내역에서 상세 정보를 확인해 주세요.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (order == null) return@Frame
        val items = order.items.orEmpty()
        OutlinedCard(Modifier.fillMaxWidth(), shape = shape) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                val count = if (items.isEmpty()) order.itemCount else items.sumOf { it.quantity }
                ReceiptRow("주문 상품", if (count > 0) "총 ${count}개" else "", bold = true)
                HorizontalDivider()
                if (items.isEmpty()) {
                    Text("주문 내역에서 상품을 확인해 주세요.", style = MaterialTheme.typography.bodyMedium)
                }
                items.forEach { item ->
                    ReceiptRow("${item.productName}  × ${item.quantity}", won(item.subtotal))
                }
            }
        }
        OutlinedCard(Modifier.fillMaxWidth(), shape = shape) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                ReceiptRow("수령 방법", order.method)
                if (order.fulfillmentChoice == "PICKUP") {
                    order.pickupStoreName?.takeIf { it.isNotBlank() }?.let { ReceiptRow("수령 매장", it) }
                } else if (items.isNotEmpty()) {
                    val fee = order.totalAmount - items.sumOf { it.subtotal }
                    if (fee >= 0) ReceiptRow("배송비", if (fee == 0L) "무료" else won(fee))
                }
                HorizontalDivider()
                ReceiptRow("결제 금액", won(order.totalAmount), bold = true)
            }
        }
    }
}

@Composable
private fun ReceiptRow(label: String, value: String, bold: Boolean = false) {
    val style = if (bold) MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
        else MaterialTheme.typography.bodyMedium
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, Modifier.weight(1f), style = style)
        Text(value, style = style)
    }
}
