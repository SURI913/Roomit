package com.example.roomit.ui.account

import androidx.compose.ui.platform.LocalContext
import com.example.roomit.checkNotificationAccess
import com.example.roomit.AlertCategory
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.roomit.ui.components.*
import com.example.roomit.ui.home.*

@Composable
internal fun SettingsScreen(
    back: () -> Unit,
    onLogout: () -> Unit,
    onProfile: () -> Unit,
) {
    val context = LocalContext.current
    Frame("앱 설정", back) {
        SectionTitle("알림 설정")
        AlertCategory.entries.forEach { category ->
            var enabled by remember(category) { mutableStateOf(category.enabled(context)) }
            LifecycleResumeEffect(context, category) {
                enabled = category.enabled(context) && NotificationManagerCompat.from(context).areNotificationsEnabled()
                onPauseOrDispose { }
            }
            SwitchRow(category.label, enabled) {
                if (it && !context.checkNotificationAccess()) return@SwitchRow
                category.setEnabled(context, it)
                enabled = it
            }
        }
        SectionTitle("계정")
        MenuRow("개인정보 관리") { onProfile() }
        MenuRow("로그아웃") { onLogout() }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, change: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label)
        Switch(checked, change)
    }
}
