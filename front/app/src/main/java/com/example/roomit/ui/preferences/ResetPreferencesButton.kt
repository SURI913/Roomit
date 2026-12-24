package com.example.roomit.ui.preferences

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable

@Composable
internal fun ResetPreferencesButton(onReset: () -> Unit) {
    var confirmReset by rememberSaveable { mutableStateOf(false) }
    TextButton(onClick = { confirmReset = true }) { Text("초기화") }
    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("추천 조건을 초기화할까요?") },
            text = { Text("선택한 취향이 초기화돼요. 처음부터 다시 선택할 수 있어요.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmReset = false
                    onReset()
                }) { Text("초기화") }
            },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("취소") } },
        )
    }
}
