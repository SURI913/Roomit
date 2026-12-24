package com.example.roomit.ui.navigation

import androidx.annotation.DrawableRes
import com.example.roomit.R

/** 하단 탭의 표시 순서와 이름, 아이콘을 정의한다. */
internal enum class MainDestination(
    val label: String,
    @DrawableRes val icon: Int,
    @DrawableRes val selectedIcon: Int,
) {
    Home("홈", R.drawable.ic_tab_home, R.drawable.ic_tab_home_selected),
    Category("카테고리", R.drawable.ic_tab_category, R.drawable.ic_tab_category_selected),
    Cart("장바구니", R.drawable.ic_tab_cart, R.drawable.ic_tab_cart_selected),
    Recommendation("AI 추천", R.drawable.ic_tab_ai, R.drawable.ic_tab_ai_selected),
    Account("내 정보", R.drawable.ic_tab_account, R.drawable.ic_tab_account_selected),
}
