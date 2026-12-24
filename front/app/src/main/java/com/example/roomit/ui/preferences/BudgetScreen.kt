package com.example.roomit.ui.preferences

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.example.roomit.data.*
import com.example.roomit.ui.components.*
import com.example.roomit.ui.home.*

@Composable
internal fun BudgetScreen(
    model: PreferenceFlowViewModel,
    goBack: () -> Unit,
    close: () -> Unit,
    onReset: () -> Unit,
    next: () -> Unit,
) {
    with(model) {
        WizardPage(
            3,
            "필요한 가구",
            "지금 가장 필요한 가구는 무엇인가요?",
            "관심 있는 종류를 모두 선택해 주세요",
            goBack,
            close,
            next,
            onReset,
            enabled = budgetValid,
        ) {
            OptionList(furnitureNeeds, needs) { toggleNeed(it) }
            SectionTitle("예산")
            ChoiceStrip(BudgetRange.entries.map { it.label }, budget?.label.orEmpty()) { label ->
                budget = BudgetRange.entries.first { it.label == label }
            }
        }
    }
}
