package com.example.roomit.data

import android.content.Context
import android.util.AtomicFile
import com.google.gson.Gson
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal data class InboxItem(
    val id: String,
    val productId: Long,
    val title: String,
    val body: String,
    val receivedAt: Long,
    val read: Boolean = false,
    val orderId: String? = null,
)

internal fun List<InboxItem>.receive(item: InboxItem): List<InboxItem> =
    if (any { it.id == item.id }) this
    else (listOf(item) + this).sortedByDescending { it.receivedAt }.take(100)

internal fun List<InboxItem>.markRead(id: String? = null) =
    map { if (id == null || it.id == id) it.copy(read = true) else it }

internal object NotificationInbox {
    private val gson = Gson()
    private val state = MutableStateFlow<List<InboxItem>>(emptyList())
    val items = state.asStateFlow()
    private var loaded = false

    private fun file(context: Context) = AtomicFile(context.noBackupFilesDir.resolve("stock-inbox.json"))

    @Synchronized
    fun load(context: Context) {
        if (loaded) return
        state.value = runCatching {
            gson.fromJson(file(context).readFully().decodeToString(), Array<InboxItem>::class.java).toList()
        }.getOrDefault(emptyList())
        loaded = true
    }

    // 로그아웃 정리와 수신 저장이 서로 엇갈리지 않도록 같은 잠금을 사용한다.
    @Synchronized
    fun record(context: Context, item: InboxItem): Boolean {
        if (runCatching { TokenStore(context).read() }.getOrNull() == null) return false
        load(context)
        val previous = state.value
        update(context) { it.receive(item) }
        return previous != state.value
    }

    @Synchronized
    fun update(context: Context, transform: (List<InboxItem>) -> List<InboxItem>) {
        load(context)
        val updated = transform(state.value)
        if (updated == state.value) return
        state.value = updated
        val storage = file(context)
        try {
            val out = storage.startWrite()
            try {
                out.write(gson.toJson(updated).encodeToByteArray())
                storage.finishWrite(out)
            } catch (e: java.io.IOException) {
                storage.failWrite(out)
                throw e
            }
        } catch (e: java.io.IOException) {
            android.util.Log.w("NotificationInbox", "알림을 저장하지 못했습니다.", e)
        }
    }

    @Synchronized
    fun clear(context: Context) {
        state.value = emptyList()
        loaded = true
        file(context).delete()
    }
}
