package com.example.roomit

import com.example.roomit.ui.home.*
import com.example.roomit.data.*
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test

class HomeLoadingTest {
    @Test fun slowRequestIsSharedAndCached() = runBlocking {
        val cache = LoadCache<String>(this)
        val gate = CompletableDeferred<String>()
        var calls = 0
        repeat(2) { cache.request(1) { calls++; gate.await() } }
        yield()
        assertEquals(LoadState.Pending, cache[1])
        delay(220)
        assertEquals(LoadState.Loading, cache[1])
        gate.complete("ready")
        yield()
        cache.request(1) { calls++; "duplicate" }
        assertEquals(LoadState.Ready("ready"), cache[1])
        assertEquals(1, calls)
    }

    @Test fun errorRequiresExplicitRetry() = runBlocking {
        val cache = LoadCache<String>(this)
        cache.request(2) { error("offline") }
        yield()
        cache.request(2) { "unrequested" }
        assertTrue(cache[2] is LoadState.Error)
        cache.request(2, retry = true) { "ok" }
        yield()
        assertEquals(LoadState.Ready("ok"), cache[2])
    }

    @Test fun failedCatalogCanBeReadAgain() {
        var calls = 0
        val repo = ProductRepository(object : RoomitApi by TestProductApi {
            override fun getProducts(): List<Product> {
                if (++calls == 1) error("offline")
                return TestProductApi.getProducts()
            }
        })
        assertNull(repo.cachedProducts)
        assertTrue(runCatching { repo.products }.isFailure)
        assertNull(repo.cachedProducts)
        assertSame(repo.products, repo.cachedProducts)
        assertEquals(2, calls)
    }
}
