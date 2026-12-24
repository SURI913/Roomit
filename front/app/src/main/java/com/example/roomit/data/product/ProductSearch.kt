package com.example.roomit.data.product

internal fun <T> Iterable<T>.filterByProductName(query: String, productName: (T) -> String): List<T> {
    val searchTerm = query.trim()
    return filter { productName(it).contains(searchTerm, ignoreCase = true) }
}

