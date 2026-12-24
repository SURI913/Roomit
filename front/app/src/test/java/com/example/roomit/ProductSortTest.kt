package com.example.roomit

import com.example.roomit.data.Product
import com.example.roomit.ui.components.ProductSort
import org.junit.Assert.assertEquals
import org.junit.Test

class ProductSortTest {
    @Test fun sortsByIdPriceAndKoreanName() {
        val products = listOf(
            Product(2, "가", "소파", 300, "", ""),
            Product(3, "나", "소파", 100, "", ""),
            Product(1, "다", "소파", 200, "", ""),
        )
        fun ids(sort: ProductSort) = products.sortedWith(sort.order).map { it.id }
        assertEquals(listOf(3L, 2L, 1L), ids(ProductSort.Latest))
        assertEquals(listOf(3L, 1L, 2L), ids(ProductSort.Cheapest))
        assertEquals(listOf(2L, 1L, 3L), ids(ProductSort.Highest))
        assertEquals(listOf(2L, 3L, 1L), ids(ProductSort.Name))
    }
}
