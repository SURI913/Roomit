package com.example.roomit.ui.preferences

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.example.roomit.data.*

internal class RecommendationResultViewModel(private val repository: ProductRepository) :
    ViewModel() {
    var result by mutableStateOf<Recommendation?>(null)
        private set
    var failed by mutableStateOf(false)
        private set

    fun reset() {
        result = null
        failed = false
    }

    suspend fun request(input: RecommendRequest) {
        reset()
        try {
            result = repository.recommend(input)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            failed = true
        }
    }
}
