package com.example.roomit.ui.preferences

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.example.roomit.data.*
import com.example.roomit.ui.components.*

internal val furnitureNeeds = listOf("수납장", "소파", TABLE_AND_DESK, "의자")

internal class PreferenceFlowViewModel(private val state: SavedStateHandle) : ViewModel() {
    var styles: ArrayList<String> by state.saved("styles", arrayListOf<String>())
    var space: String by state.saved("space", "")
    var roomSize: String by state.saved("roomSize", "")
    var needs: ArrayList<String> by state.saved("needs", arrayListOf<String>())
    private var budgetKey by state.saved("budgetRange", "")
    var budget: BudgetRange?
        get() = BudgetRange.entries.find { it.name == budgetKey }
        set(value) { budgetKey = value?.name.orEmpty() }

    fun recommendationRequest(): RecommendRequest? {
        val range = budget ?: return null
        return RecommendRequest(space, roomSize, styles.toList(), needs.toList(), range.min, range.max)
    }

    init {
        if (needs.any { it !in furnitureNeeds }) {
            needs = ArrayList(needs.filter { it in furnitureNeeds })
        }
    }

    val spaceValid
        get() = space.isNotBlank() && roomSize.isNotBlank()

    val budgetValid
        get() = needs.isNotEmpty() && budget != null

    fun resetPreferences() {
        styles = arrayListOf()
        space = ""
        roomSize = ""
        needs = arrayListOf()
        budget = null
    }

    fun toggleStyle(style: String) {
        styles = ArrayList(if (style in styles) styles - style else styles + style)
    }

    fun toggleNeed(need: String) {
        needs = ArrayList(if (need in needs) needs - need else needs + need)
    }
}
