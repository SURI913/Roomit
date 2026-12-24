package com.example.roomit.ui.preferences

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.roomit.data.*
import com.example.roomit.ui.components.*
import com.example.roomit.ui.home.*

@Composable
internal fun WizardPage(
    step: Int,
    section: String,
    title: String,
    subtitle: String,
    back: () -> Unit,
    close: () -> Unit,
    next: () -> Unit,
    onReset: () -> Unit,
    enabled: Boolean = true,
    nextLabel: String = "다음",
    content: @Composable ColumnScope.() -> Unit,
) {
    Frame(
        "취향 찾기",
        back,
        topActions = { ResetPreferencesButton(onReset) },
        action = {
            Button(onClick = next, modifier = Modifier.fillMaxWidth(), enabled = enabled) {
                Text(nextLabel)
            }
        },
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("$step / 4 · $section")
            TextButton(onClick = close) { Text(if (step == 1) "건너뛰기" else "닫기") }
        }
        LinearProgressIndicator(progress = { step / 4f }, modifier = Modifier.fillMaxWidth())
        Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(subtitle)
        Spacer(Modifier.height(4.dp))
        content()
    }
}
