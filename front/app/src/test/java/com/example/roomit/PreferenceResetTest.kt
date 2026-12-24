package com.example.roomit

import androidx.lifecycle.SavedStateHandle
import com.example.roomit.ui.preferences.PreferenceFlowViewModel
import org.junit.Assert.*
import org.junit.Test

class PreferenceResetTest {
    @Test fun resetClearsRecommendationConditionsAcrossRecreation() {
        val state = SavedStateHandle()
        val prefs = PreferenceFlowViewModel(state)
        prefs.toggleStyle("모던")
        prefs.space = "거실"
        prefs.roomSize = "10평"
        prefs.toggleNeed("소파")
        prefs.budget = com.example.roomit.data.BudgetRange.HIGH
        assertTrue(prefs.spaceValid && prefs.budgetValid)

        prefs.resetPreferences()

        for (model in listOf(prefs, PreferenceFlowViewModel(state))) {
            assertTrue(model.styles.isEmpty())
            assertTrue(model.space.isEmpty())
            assertTrue(model.roomSize.isEmpty())
            assertTrue(model.needs.isEmpty())
            assertNull(model.budget)
            assertFalse(model.spaceValid || model.budgetValid)
        }
    }
}
