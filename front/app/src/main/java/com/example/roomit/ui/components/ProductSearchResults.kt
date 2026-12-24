package com.example.roomit.ui.components

import androidx.compose.runtime.*
import com.example.roomit.data.Product
import com.example.roomit.data.ProductRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

// null keeps the local preview while waiting or offline. An empty server result is authoritative.
@Composable
internal fun rememberSearchResults(query: String, catalog: ProductRepository?): List<Product>? {
    val term = query.trim()
    if (term.isEmpty() || catalog == null) return null
    var results by remember(term, catalog) { mutableStateOf<List<Product>?>(null) }
    LaunchedEffect(term, catalog) {
        delay(300)
        try {
            results = catalog.search(term)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            android.util.Log.w("ProductSearch", "서버 검색 실패, 기기 내 검색 결과 표시", e)
        }
    }
    return results
}
