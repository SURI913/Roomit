package com.example.roomit

import com.example.roomit.data.*
import com.example.roomit.data.remote.StoreInfo
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class NearbyStoreTest {
    @Test fun ranksOnlyStoresWithAllQuantitiesByDistanceThenStock() = runBlocking {
        val lines = listOf(1L, 1L, 2L).mapIndexed { index, id ->
            CartLine(index.toLong(), TestProductApi.getProducts().first { it.id == id }, 1)
        }
        fun store(id: Long, km: Double?, qty: Int) = StoreInfo(id, "점", "", 0.0, 0.0, km, qty, null)
        val chosen = findPickupStore(lines) { id ->
            listOfNotNull(store(1, 0.1, 1), store(2, 0.2, 2), store(3, 0.2, 3),
                store(4, 0.3, 100), if (id == 1L) store(5, 0.0, 20) else null)
        }
        assertEquals(3L, chosen?.storeId)
        assertEquals(2L, findPickupStore(lines) { listOf(store(1, null, 2), store(2, null, 3)) }?.storeId)
        assertNull(findPickupStore(lines) { listOf(store(1, 0.1, 1)) })
    }

    @Test fun requiresCoordinatesAndReadsPagedInventoryWithinRadius() = runBlocking {
        val http = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val queries = CopyOnWriteArrayList<String>()
        http.createContext("/stores") { exchange ->
            val query = exchange.requestURI.query
            queries.add(query)
            val second = query.contains("page=2")
            val distance = if ("lat=" in query) (if (second) "3.1" else "0.5") else "null"
            val json = """{"status":200,"data":{"totalCount":2,"items":[{
                "storeId":${if (second) 8 else 5},"name":"Roomit","address":"Gumi",
                "latitude":37.1,"longitude":127.0,"distanceKm":$distance,
                "quantity":${if (second) 0 else 2},
                "stockStatus":"${if (second) "OUT_OF_STOCK" else "LOW_STOCK"}"
            }]}}""".toByteArray()
            exchange.sendResponseHeaders(200, json.size.toLong())
            exchange.responseBody.use { it.write(json) }
        }
        http.start()
        try {
            val repo = ServerRepository("http://127.0.0.1:${http.address.port}/")
            val nearby = repo.stores(42L, 37.2, 127.1)
            assertEquals(listOf(0.5, 3.1), nearby.map { it.distanceKm })
            assertEquals(listOf(2, 0), nearby.map { it.quantity })
            assertEquals("LOW_STOCK", nearby.first().stockStatus)
            assertEquals("OUT_OF_STOCK", nearby.last().stockStatus)
            assertTrue(repo.stores(71L, null, null).isEmpty())
            assertTrue(repo.stores(71L, null, 127.1).isEmpty())
            assertTrue(repo.stores(71L, 37.2, null).isEmpty())
            assertEquals(2, queries.size)
            assertTrue(queries.all {
                "productId=42" in it && "lat=37.2" in it && "lng=127.1" in it && "radiusKm=100" in it
            })
        } finally {
            http.stop(0)
        }
    }
}
