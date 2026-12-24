package com.example.roomit

import com.example.roomit.data.*
import com.example.roomit.ui.preferences.RecommendationResultViewModel
import org.junit.Assert.*
import org.junit.Test

class RecommendationResultTest {
    @Test fun eachBoundaryHasExactlyOneRange() {
        for ((price, range) in listOf(100000 to BudgetRange.LOW, 100001 to BudgetRange.MID,
            299999 to BudgetRange.MID, 300000 to BudgetRange.HIGH)) {
            assertEquals(range, BudgetRange.entries.single { it.matches(price) })
        }
    }

    @Test fun repeatRequestKeepsFiltersAndUpdatesResults() = kotlinx.coroutines.runBlocking {
        val calls = mutableListOf<RecommendRequest>()
        val api = object : RoomitApi by TestProductApi {
            override suspend fun requestRecommendation(request: RecommendRequest): Recommendation {
                calls += request
                return Recommendation("", getProducts().filter { it.category in request.furnitureNeeds }.take(calls.size))
            }
        }
        val results = RecommendationResultViewModel(ProductRepository(api))
        val needs = listOf("소파")
        val input = RecommendRequest("거실", "10평", listOf("모던"), needs, 0, Int.MAX_VALUE)
        results.request(input)
        assertEquals(1, results.result?.products?.size)
        assertEquals(1, calls.size)
        results.request(input)
        assertEquals(2, results.result?.products?.size)
        assertEquals(listOf(input, input), calls)
    }
}
