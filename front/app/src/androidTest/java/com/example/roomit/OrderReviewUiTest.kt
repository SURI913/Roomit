package com.example.roomit

import androidx.compose.ui.test.*
import androidx.compose.runtime.*
import com.example.roomit.ui.account.MyPageScreen
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.roomit.data.*
import com.example.roomit.ui.order.OrderHistoryScreen
import com.example.roomit.ui.order.ReviewScreen
import com.example.roomit.ui.order.OrderViewModel
import com.example.roomit.ui.theme.RoomitTheme
import okhttp3.*
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Rule
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class OrderReviewUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun summaryOnlyOrderShowsReviewInListAndDetails() {
        val summary = """{"orderId":2,"orderedAt":"2026-12-23","status":"PENDING","fulfillmentChoice":"DELIVERY","totalAmount":69000}"""
        val detail = summary.dropLast(1) + ""","items":[{"productId":3,"productName":"미니 서랍장","quantity":1,"unitPrice":69000,"subtotal":69000},{"productId":9,"productName":"의자","quantity":1,"unitPrice":10000,"subtotal":10000}]}"""
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            val req = chain.request()
            val data = when (req.url.encodedPath) {
                "/orders" -> """{"items":[$summary],"page":1,"totalCount":1}"""
                "/orders/2" -> detail
                "/products/3/reviews" -> """{"items":[{"reviewId":7,"userId":1,"userName":"테스트","rating":4,"content":"좋아요"}],"totalCount":1}"""
                "/products/9/reviews" -> """{"items":[],"totalCount":0}"""
                else -> error("Unexpected request")
            }
            Response.Builder().request(req).protocol(Protocol.HTTP_1_1).code(200).message("OK")
                .body("""{"data":$data}""".toResponseBody()).build()
        }.build()
        val retrofit = Retrofit.Builder().baseUrl("http://localhost/").client(client)
            .addConverterFactory(GsonConverterFactory.create()).build()
        val api = retrofit.create(OrderApi::class.java)
        val reviews = ReviewRepository(retrofit.create(ReviewApi::class.java), Session("테스트", "", "test", 1))
        val model = OrderViewModel(OrderRepository(api) { "test" })
        val opened = mutableListOf<Long>()
        compose.setContent {
            RoomitTheme {
                var showOrders by remember { mutableStateOf(false) }
                var reviewing by remember { mutableStateOf<String?>(null) }
                if (reviewing != null) {
                    ReviewScreen(reviewing.orEmpty(), null, 9, reviews) { reviewing = null }
                } else if (showOrders) {
                    OrderHistoryScreen(model, reviews, {}, { opened.add(it) }) { reviewing = it.productName }
                } else {
                    LaunchedEffect(model) { model.load(reset = true) }
                    MyPageScreen(
                        likedProducts = emptyList(), orderModel = model, orderMessage = null,
                        detail = { opened.add(it) }, settings = {}, orders = { showOrders = true },
                        likes = {}, userName = "테스트", onNotifications = {}, diagnosis = emptyList(),
                        onDiagnose = {}, onResult = {}, onUnlike = {},
                    )
                }
            }
        }
        compose.waitUntil(5000) {
            compose.onAllNodesWithText("미니 서랍장").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("미니 서랍장").performClick()
        compose.onNodeWithText("3개월").assertExists()
        compose.runOnIdle { org.junit.Assert.assertTrue(opened.isEmpty()) }
        fun checkReviewPage() {
            compose.waitUntil(5000) {
                compose.onAllNodesWithText("후기쓰기").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onAllNodesWithText("후기쓰기").onLast().performClick()
            compose.waitUntil(5000) {
                compose.onAllNodesWithText("후기 작성").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText("후기 등록하기").assertIsNotEnabled()
            compose.onNodeWithText("후기 작성").assertIsDisplayed()
            compose.onNodeWithText("의자").assertExists()
            compose.onNodeWithText("별점을 선택해 주세요").assertExists()
            compose.onNodeWithContentDescription("4점").performClick()
            compose.onNodeWithText("만족해요").assertExists()
            compose.onNodeWithContentDescription("5점").performClick()
            compose.onNodeWithText("아주 만족해요").assertExists()
            compose.onNode(hasSetTextAction()).performTextInput("좋아요")
            compose.onNodeWithText("3 / 1000").assertExists()
            compose.onNodeWithText("후기 등록하기").assertIsEnabled()
            compose.onNodeWithContentDescription("뒤로 가기").performClick()
        }
        compose.waitUntil(5000) {
            compose.onAllNodesWithText("후기 수정").fetchSemanticsNodes().size == 1
        }
        compose.onNodeWithText("후기 삭제").performClick()
        compose.onNodeWithText("취소").performClick()
        checkReviewPage()
        compose.onAllNodesWithText("상세 보기", substring = true).onFirst().performClick()
        compose.onNodeWithText("의자").performClick()
        compose.runOnIdle { org.junit.Assert.assertEquals(listOf(3L, 9L), opened) }
        compose.onNodeWithText("주문 정보").performScrollTo().performClick()
        compose.waitUntil(5000) {
            compose.onAllNodesWithText("후기쓰기").fetchSemanticsNodes().size == 2
        }
        checkReviewPage()
    }
}
