package com.example.roomit

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

internal fun Context.hasPermission(permission: String) =
    ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

internal fun Context.hasLocationPermission() =
    hasPermission(Manifest.permission.ACCESS_COARSE_LOCATION) ||
        hasPermission(Manifest.permission.ACCESS_FINE_LOCATION)

internal fun Context.checkCameraAccess() =
    checkAccess(hasPermission(Manifest.permission.CAMERA), "카메라")

internal fun Context.checkNotificationAccess() =
    checkAccess(NotificationManagerCompat.from(this).areNotificationsEnabled(), "알림")

private fun Context.checkAccess(granted: Boolean, name: String): Boolean {
    if (!granted) {
        Toast.makeText(this, "$name 권한 허용이 필요합니다.", Toast.LENGTH_SHORT).show()
    }
    return granted
}

internal enum class AlertCategory(val key: String, val label: String, val channel: String) {
    ORDERS("orders", "주문·배송 알림", "roomit_orders"),
    EVENTS("events", "이벤트·혜택 알림", "roomit_stock");

    fun enabled(context: Context): Boolean {
        val prefs = context.getSharedPreferences("notifications", Context.MODE_PRIVATE)
        return prefs.getBoolean(key, prefs.getBoolean("enabled", true))
    }

    fun setEnabled(context: Context, value: Boolean) {
        context.getSharedPreferences("notifications", Context.MODE_PRIVATE).edit().putBoolean(key, value).apply()
    }
}
