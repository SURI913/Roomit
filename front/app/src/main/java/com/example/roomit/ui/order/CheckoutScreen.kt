package com.example.roomit.ui.order

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.example.roomit.ui.components.*

@Composable
internal fun CheckoutScreen(model: CheckoutViewModel, back: () -> Unit, onComplete: () -> Unit) {
    val state = model.uiState
    val scope = rememberCoroutineScope()
    fun submit() {
        scope.launch { if (model.submitOrder() != null) onComplete() }
    }
    model.error?.let { message ->
        AlertDialog(onDismissRequest = { model.error = null }, text = { Text(message) },
            confirmButton = { TextButton(onClick = { model.error = null }) { Text("확인") } })
    }
    if (model.submitting) {
        androidx.compose.ui.window.Dialog(onDismissRequest = {}) { CircularProgressIndicator() }
    }
    Box(Modifier.fillMaxSize().imePadding()) {
        Frame(
            "주문서",
            back,
            action = {
                Button(
                    onClick = { submit() },
                    enabled = state.canSubmit && !model.submitting,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("주문하기")
                }
            },
        ) {
            Text("주문에는 수령인 이름이 저장되지 않습니다.")
            SectionTitle("수령 방법")
            Text(if (state.pickup) "매장 픽업 · ${state.store?.name.orEmpty()}" else "택배 배송")
            SectionTitle("수령 정보")
            Text("* 필수 입력 항목", style = MaterialTheme.typography.labelMedium)
            RoomitTextField(
                state.name, { model.name = it }, "받는 분 *", state.nameError,
                placeholder = "이름을 입력해 주세요",
                maxLength = 30,
            )
            RoomitTextField(
                state.phone, { model.phone = it }, "연락처 *", state.phoneError,
                placeholder = "010-0000-0000",
                keyboard = KeyboardType.Number,
                imeAction = if (state.pickup) ImeAction.Done else ImeAction.Next,
                transformation = PhoneNumberFormat,
                normalize = CheckoutValidator::phoneInput,
                rejectedMessage = "휴대전화 번호는 숫자 11자리까지 입력해 주세요.",
            )
            if (!state.pickup) {
                SectionTitle("배송지 정보")
                RoomitTextField(
                    state.postal, { model.postal = it }, "우편번호 *", state.postalError,
                    placeholder = "숫자 5자리",
                    keyboard = KeyboardType.Number,
                    normalize = CheckoutValidator::postalInput,
                    rejectedMessage = "우편번호는 숫자 5자리까지 입력해 주세요.",
                )
                RoomitTextField(
                    state.address, { model.address = it }, "기본 주소 *", state.addressError,
                    placeholder = "도로명 또는 지번 주소",
                )
                RoomitTextField(
                    state.detailAddress, { model.detailAddress = it }, "상세 주소 (선택)", state.detailError,
                    placeholder = "아파트, 동·호수 등",
                    imeAction = ImeAction.Done,
                    maxLength = 100,
                )
            }
            SummaryRow("결제 금액", won(state.total))
            Text("주문 접수 시 실제 결제는 진행되지 않습니다.")
        }
    }
}
