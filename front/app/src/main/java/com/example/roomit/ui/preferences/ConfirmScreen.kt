package com.example.roomit.ui.preferences

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.example.roomit.data.*
import com.example.roomit.ui.components.*
import com.example.roomit.ui.home.*

@Composable
internal fun ConfirmScreen(
    model: PreferenceFlowViewModel,
    goBack: () -> Unit,
    close: () -> Unit,
    onReset: () -> Unit,
    next: () -> Unit,
    edit: () -> Unit,
) {
    with(model) {
        WizardPage(
            4,
            "선택 확인",
            "선택한 조건을 확인해 주세요",
            "이 조건으로 방에 맞는 가구를 추천받습니다",
            goBack,
            close,
            next,
            onReset,
            nextLabel = "AI 추천 요청하기",
        ) {
            SummaryRow("선호 스타일", styles.joinToString(", ").ifBlank { "선택 없음" })
            SummaryRow("공간", "$space · $roomSize")
            SummaryRow("필요한 가구", needs.joinToString(", "))
            SummaryRow("예산", budget?.label.orEmpty())
            OutlinedButton(onClick = edit, modifier = Modifier.fillMaxWidth()) { Text("선택 수정") }
        }
    }
}
