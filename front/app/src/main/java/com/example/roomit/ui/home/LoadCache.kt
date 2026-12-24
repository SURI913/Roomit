package com.example.roomit.ui.home

import androidx.compose.runtime.mutableStateMapOf
import kotlinx.coroutines.*

internal sealed interface LoadState<out T> {
    data object Pending : LoadState<Nothing>
    data object Loading : LoadState<Nothing>
    data class Error(val cause: Exception) : LoadState<Nothing>
    data class Ready<T>(val value: T) : LoadState<T>
}

// UI 스레드에서 요청한다. 같은 키의 요청과 결과를 화면 재진입 시에도 공유한다.
internal class LoadCache<T>(private val scope: CoroutineScope) {
    private val states = mutableStateMapOf<Int, LoadState<T>>()

    operator fun get(id: Int): LoadState<T> = states[id] ?: LoadState.Pending

    fun request(id: Int, retry: Boolean = false, load: suspend () -> T) {
        if (id in states && !(retry && states[id] is LoadState.Error)) return
        states[id] = LoadState.Pending
        scope.launch {
            val timer = launch {
                delay(150)
                states[id] = LoadState.Loading
            }
            try {
                states[id] = LoadState.Ready(load())
            } catch (cancelled: CancellationException) {
                states.remove(id)
                throw cancelled
            } catch (error: Exception) {
                states[id] = LoadState.Error(error)
            } finally {
                timer.cancel()
            }
        }
    }
}
