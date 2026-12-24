package com.example.roomit.ui.account

import androidx.compose.ui.res.painterResource
import com.example.roomit.R
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.roomit.ui.theme.RoomitBrown
import com.example.roomit.ui.theme.RoomitYellow
import com.example.roomit.data.*
import com.example.roomit.ui.order.OrderViewModel
import com.example.roomit.ui.components.*

@Composable
internal fun MyPageScreen(
    likedProducts: List<Product>,
    orderModel: OrderViewModel,
    orderMessage: String?,
    detail: (Long) -> Unit,
    settings: () -> Unit,
    orders: () -> Unit,
    likes: () -> Unit,
    userName: String,
    onNotifications: () -> Unit,
    diagnosis: List<String>,
    onDiagnose: () -> Unit,
    onResult: () -> Unit,
    onUnlike: (Long) -> Unit,
) {
    Frame("내 정보", topActions = {
        NotificationButton(onNotifications)
        IconButton(onClick = settings) {
            Icon(painterResource(R.drawable.ic_settings), "앱 설정", Modifier.size(21.dp))
        }
    }) {
        Text(
            "안녕하세요 ${userName}님!",
            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
        HorizontalDivider()
        if (diagnosis.isEmpty()) {
            val colors = MaterialTheme.colorScheme
            OutlinedButton(
                onClick = onDiagnose,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = CardDefaults.outlinedShape,
                border = BorderStroke(1.dp, colors.outlineVariant),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = colors.surface),
            ) {
                Text("내 방 진단 받기")
                Spacer(Modifier.width(8.dp))
                Icon(painterResource(R.drawable.ic_forward), null, Modifier.size(16.dp))
            }
        } else {
            DiagnosisCard(diagnosis, onResult, onDiagnose)
        }
        HorizontalDivider()
        ProfileSectionTitle("주문 내역", orders)
        val orderHistory = orderModel.orders
        if (orderHistory.isEmpty()) {
            Text(orderMessage ?: "주문 내역이 없어요.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            LazyRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                items(orderHistory, key = { it.orderId }) { order ->
                    LaunchedEffect(order.orderId, order.items) { orderModel.loadItems(order) }
                    val product = order.items?.firstOrNull()
                    OutlinedCard(
                        onClick = orders,
                        modifier = Modifier.fillParentMaxWidth(0.84f),
                    ) {
                        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            if (product != null) {
                                ProductPhoto(orderModel.image(product), product.productName, Modifier.size(64.dp))
                            }
                            Column(Modifier.weight(1f)) {
                                Text(product?.productName ?: "주문번호 ${order.orderId}", maxLines = 1)
                                Text("${order.orderedAt.take(10)} · ${order.label}", style = MaterialTheme.typography.bodySmall)
                                Text(won(order.totalAmount), style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    }
                }
            }
        }
        HorizontalDivider(Modifier.padding(top = 12.dp))
        ProfileSectionTitle("찜한 상품", likes)
        LikedProductRows(likedProducts, detail, onUnlike)
    }
}

@Composable
private fun ProfileSectionTitle(title: String, onViewAll: () -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SectionTitle(title)
        TextButton(onClick = onViewAll) {
            Text("전체 보기")
            Spacer(Modifier.width(6.dp))
            Icon(painterResource(R.drawable.ic_right), null, Modifier.size(14.dp))
        }
    }
}

@Composable
private fun DiagnosisCard(tags: List<String>, onResult: () -> Unit, onDiagnose: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        border = BorderStroke(1.dp, colors.outlineVariant),
        colors = CardDefaults.outlinedCardColors(containerColor = colors.surface),
    ) {
        Column(Modifier.padding(horizontal = 12.dp).padding(bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.weight(1f).heightIn(min = 48.dp).clickable(onClick = onResult),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("내 방 진단 결과", fontWeight = FontWeight.Bold, color = colors.primary)
                    Icon(painterResource(R.drawable.ic_right), null, Modifier.size(12.dp), tint = colors.primary)
                }
                TextButton(onClick = onDiagnose, contentPadding = PaddingValues(horizontal = 4.dp)) {
                    Text("다시 진단", style = MaterialTheme.typography.labelMedium)
                    Icon(painterResource(R.drawable.ic_right), null, Modifier.size(12.dp))
                }
            }
            tags.chunked(3).forEachIndexed { index, row ->
                if (index > 0) Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { tag ->
                        Box(
                            Modifier.weight(1f).background(RoomitYellow, androidx.compose.foundation.shape.CircleShape)
                                .padding(horizontal = 4.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                tag, style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold, color = RoomitBrown,
                            )
                        }
                    }
                }
            }
        }
    }
}
