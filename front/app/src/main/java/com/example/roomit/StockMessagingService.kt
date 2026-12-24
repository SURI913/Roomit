package com.example.roomit

import android.Manifest
import com.example.roomit.data.InboxItem
import com.example.roomit.data.NotificationInbox
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class StockMessagingService : FirebaseMessagingService() {
    override fun onNewToken(token: String) {
        DeviceRegistrationWorker.schedule(this)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val id = stockProductId(message.data["type"], message.data["productId"]) ?: return
        val title = message.notification?.title ?: message.data["title"] ?: "관심상품 재고 알림"
        val body = message.notification?.body ?: message.data["body"] ?: return
        val key = message.messageId ?: java.util.UUID.randomUUID().toString()
        val item = InboxItem(key, id, title, body, System.currentTimeMillis())
        showAlert(item, AlertCategory.EVENTS, message.data.getValue("type"))
    }

    companion object {
        fun createChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= 26) {
                val manager = context.getSystemService(NotificationManager::class.java)
                AlertCategory.entries.forEach {
                    manager.createNotificationChannel(
                        NotificationChannel(it.channel, it.label, NotificationManager.IMPORTANCE_DEFAULT)
                    )
                }
            }
        }
    }
}

internal fun Context.showOrderAlert(order: com.example.roomit.data.OrderRecord) {
    val productId = order.items?.firstOrNull()?.productId ?: return
    val item = InboxItem(java.util.UUID.randomUUID().toString(), productId,
        "주문 완료", "주문 ${order.orderId}이 접수됐어요.", System.currentTimeMillis(), orderId = order.orderId.toString())
    showAlert(item, AlertCategory.ORDERS, "ORDER_COMPLETED")
}

private fun Context.showAlert(item: InboxItem, category: AlertCategory, type: String) {
    if (!NotificationInbox.record(this, item) || !category.enabled(this)) return
    if (Build.VERSION.SDK_INT >= 33 && !hasPermission(Manifest.permission.POST_NOTIFICATIONS)) return
    val manager = getSystemService(NotificationManager::class.java)
    if (!manager.areNotificationsEnabled()) return
    StockMessagingService.createChannel(this)
    val intent = Intent(this, MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        .putExtra("inboxId", item.id)
        .putExtra("orderId", item.orderId)
        .putExtra("type", type).putExtra("productId", item.productId.toString())
    val request = item.id.hashCode()
    val pending = PendingIntent.getActivity(this, request, intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    val notification = NotificationCompat.Builder(this, category.channel)
        .setSmallIcon(R.drawable.ic_stock_notification)
        .setContentTitle(item.title)
        .setContentText(item.body)
        .setContentIntent(pending)
        .setAutoCancel(true)
        .build()
    manager.notify(request, notification)
}

internal fun stockProductId(type: String?, productId: String?): Long? = when (type) {
    "LOW_STOCK", "OUT_OF_STOCK" -> productId?.toLongOrNull()?.takeIf { it > 0 }
    else -> null
}
