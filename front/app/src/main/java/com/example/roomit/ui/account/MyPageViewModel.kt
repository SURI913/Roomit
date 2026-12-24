package com.example.roomit.ui.account

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import com.example.roomit.data.*
import com.example.roomit.ui.components.*

internal class MyPageViewModel(
    state: SavedStateHandle,
    private val catalog: ProductRepository,
    private val server: ServerRepository? = null,
    private val session: () -> Session? = { null },
    private val report: (String) -> Unit = {},
) : ViewModel() {
    private val wishLock = Mutex()
    private var loaded = false
    val likedProducts get() = catalog.products.filter { it.id in liked }

    var liked: ArrayList<Long> by state.saved("liked", arrayListOf<Long>())

    fun toggle(id: Long) {
        if (server == null) {
            updateLocal(id)
        } else {
            syncWishes(id)
        }
    }

    init {
        if (server != null) syncWishes(null)
    }

    private fun syncWishes(id: Long?) {
        val remote = server ?: return
        viewModelScope.launch {
            wishLock.withLock {
                val token = session()?.token ?: return@withLock
                try {
                    if (!loaded) {
                        liked = remote.wishes(token)
                        loaded = true
                    }
                    if (id != null) {
                        remote.setWish(token, id, id !in liked)
                        updateLocal(id)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    loaded = false
                    report("관심상품을 동기화하지 못했습니다. 다시 시도해 주세요.")
                }
            }
        }
    }

    private fun updateLocal(id: Long) {
        liked = ArrayList(if (id in liked) liked - id else liked + id)
    }
}
