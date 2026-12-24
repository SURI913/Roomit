package com.example.roomit.data

import com.example.roomit.data.remote.StoreInfo
import java.io.Serializable

internal data class PickupStore(val id: Long, val name: String) : Serializable

internal suspend fun findPickupStore(
    lines: List<CartLine>,
    fetch: suspend (Long) -> List<StoreInfo>,
): StoreInfo? {
    val required = lines.groupBy { it.product.id }.mapValues { (_, rows) -> rows.sumOf { it.quantity } }
    val inventory = required.map { (id, count) ->
        fetch(id).filter { (it.quantity ?: 0) >= count }.associateBy { it.storeId }
    }
    return inventory.firstOrNull()?.values
        ?.filter { store -> inventory.all { store.storeId in it } }
        ?.minWithOrNull(compareBy<StoreInfo> { it.distanceKm ?: Double.MAX_VALUE }
            .thenByDescending { store -> inventory.sumOf { it.getValue(store.storeId).quantity!!.toLong() } }
            .thenBy { it.storeId })
}
