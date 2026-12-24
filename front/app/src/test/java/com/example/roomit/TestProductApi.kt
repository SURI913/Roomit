package com.example.roomit

import com.example.roomit.data.Product
import com.example.roomit.data.RoomitApi

internal object TestProductApi : RoomitApi {
    override val categories = mapOf(
        "가구" to getProducts().groupBy { it.category }.mapValues { (_, items) ->
            listOf("전체") + items.map { it.subcategory }
        },
    )

    override fun getProducts() = listOf(
        Product(1, "진열장", "수납장", 129000, "", "진열장"),
        Product(2, "로우 소파", "소파", 319000, "", "2인 소파"),
        Product(3, "거실 테이블", "테이블·책상", 159000, "", "거실 테이블"),
        Product(4, "서랍장", "수납장", 89000, "", "서랍장"),
        Product(5, "사이드 테이블", "테이블·책상", 59000, "", "사이드 테이블"),
        Product(6, "1인 소파", "소파", 179000, "", "1인 소파"),
        Product(7, "라운지 의자", "의자", 119000, "", "라운지 의자"),
    )
}
