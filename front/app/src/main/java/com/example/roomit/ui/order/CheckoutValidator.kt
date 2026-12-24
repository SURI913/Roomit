package com.example.roomit.ui.order

internal object CheckoutValidator {
    private val mobile = Regex("010[0-9]{8}")
    private val zip = Regex("[0-9]{5}")

    fun name(value: String): String? = when {
        value.isBlank() -> "받는 분의 이름을 입력해 주세요."
        value.length > 30 -> "이름은 30자까지 입력할 수 있어요."
        value.none { it.isLetter() } -> "이름에 한글이나 영문 등 문자를 포함해 주세요."
        else -> null
    }

    fun phone(value: String): String? =
        if (mobile.matches(value)) null else "010으로 시작하는 휴대전화 번호 11자리를 입력해 주세요."

    fun postal(value: String): String? =
        if (zip.matches(value)) null else "우편번호 5자리를 입력해 주세요."

    fun address(value: String): String? =
        if (value.any { it.isLetter() }) null else "도로명 또는 지번이 포함된 기본 주소를 입력해 주세요."

    fun detail(value: String): String? =
        if (value.length <= 100) null else "상세 주소는 100자까지 입력할 수 있어요."

    // 긴 번호를 잘라 잘못된 연락처로 주문하지 않도록 입력 전체를 검사한다.
    fun phoneInput(value: String): String? =
        value.filterNot { it == '-' || it.isWhitespace() }
            .takeIf { it.length <= 11 && it.all { digit -> digit in '0'..'9' } }

    fun postalInput(value: String): String? =
        value.takeIf { it.length <= 5 && it.all { digit -> digit in '0'..'9' } }
}
