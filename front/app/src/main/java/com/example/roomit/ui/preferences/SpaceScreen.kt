package com.example.roomit.ui.preferences

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.example.roomit.data.*
import com.example.roomit.ui.components.*
import com.example.roomit.ui.home.*

@Composable
internal fun SpaceScreen(
    model: PreferenceFlowViewModel,
    goBack: () -> Unit,
    close: () -> Unit,
    onReset: () -> Unit,
    next: () -> Unit,
) {
    with(model) {
        WizardPage(
            2,
            "방 조건",
            "어떤 공간에 놓을 가구를 찾으세요?",
            "해당하는 항목을 하나씩 선택해 주세요",
            goBack,
            close,
            next,
            onReset,
            enabled = spaceValid,
        ) {
            SectionTitle("공간 유형")
            OptionList(listOf("원룸 / 오피스텔", "거실", "침실", "서재"), listOf(space)) { space = it }
            SectionTitle("방 크기")
            ChoiceStrip(listOf("6평 이하", "6–10평", "10평 이상"), roomSize) { roomSize = it }
        }
    }
}
