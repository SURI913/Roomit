package com.example.roomit

import androidx.lifecycle.SavedStateHandle
import com.example.roomit.data.ProductRepository
import com.example.roomit.ui.account.MyPageViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LikeTest {
    @Test fun likesSurviveViewModelRecreationAndCanBeRemovedIndividually() {
        val state = SavedStateHandle()
        val products = ProductRepository(TestProductApi)
        val account = MyPageViewModel(state, products)
        account.toggle(1L)
        account.toggle(2L)
        val restored = MyPageViewModel(state, products)
        assertEquals(setOf(1L, 2L), restored.likedProducts.map { it.id }.toSet())
        restored.toggle(1L)
        assertEquals(listOf(2L), restored.likedProducts.map { it.id })
        restored.toggle(2L)
        assertTrue(restored.likedProducts.isEmpty())
    }
}
