package com.example.roomit

import android.app.Activity
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.core.app.ActivityOptionsCompat
import androidx.test.platform.app.InstrumentationRegistry
import com.example.roomit.ml.RoomStyleClassifier
import com.example.roomit.ui.account.RoomDiagnosisScreen
import com.example.roomit.ui.account.RoomDiagnosisStore
import com.example.roomit.ui.theme.RoomitTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.util.UUID
import kotlinx.coroutines.runBlocking

class RoomDiagnosisFlowTest {
    @get:Rule val compose = createComposeRule()

    @Test fun selectedPhotoProducesThreeVisibleTagsAndSavesInOrder() = runDiagnosis(save = true)

    @Test fun discardDoesNotCreateRoomRecord() = runDiagnosis(save = false)

    @Test fun discardKeepsPreviouslySavedTags() = runDiagnosis(save = false, previous = true)

    private fun runDiagnosis(save: Boolean, previous: Boolean = false) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val classifier = RoomStyleClassifier(context.assets)
        val email = "${UUID.randomUUID()}@example.test"
        val store = RoomDiagnosisStore(context, email)
        val photo = Uri.parse("android.resource://${context.packageName}/${R.drawable.style_colorful}")
        // Replace only the system picker. The app decodes the URI and runs the packaged model.
        val picker = object : ActivityResultRegistryOwner {
            override val activityResultRegistry = object : ActivityResultRegistry() {
                override fun <I, O> onLaunch(
                    requestCode: Int, contract: ActivityResultContract<I, O>, input: I, options: ActivityOptionsCompat?,
                ) {
                    check(contract is PickVisualMedia)
                    dispatchResult(requestCode, Activity.RESULT_OK, Intent().setData(photo))
                }
            }
        }
        try {
            val before = if (previous) {
                val bitmap = BitmapFactory.decodeResource(context.resources, R.drawable.style_minimal)
                val oldTags = try { classifier.classify(bitmap) } finally { bitmap.recycle() }
                check(runBlocking { store.save(oldTags) })
                oldTags
            } else emptyList()
            var closed = false
            var saveCalls = 0
            compose.setContent {
                CompositionLocalProvider(LocalActivityResultRegistryOwner provides picker) {
                    RoomitTheme {
                        RoomDiagnosisScreen(classifier, onClose = { closed = true }) { result ->
                            saveCalls++
                            store.save(result)
                        }
                    }
                }
            }
            compose.onNodeWithText("갤러리에서 선택").performScrollTo().performClick()
            fun waitFor(label: String) {
                compose.waitUntil(10000) { compose.onAllNodesWithText(label).fetchSemanticsNodes().isNotEmpty() }
            }
            waitFor("사진 확인")
            compose.onNodeWithText("이 기기에서 AI 진단 받기").performScrollTo().performClick()
            waitFor("내 방 진단 결과")
            compose.onNodeWithText("우리 방의 스타일을 찾았어요").assertIsDisplayed()
            compose.onNodeWithText("저장하지 않고 닫기").assertExists()
            val tags = compose.onAllNodes(hasText("#", substring = true)).fetchSemanticsNodes().map {
                it.config[androidx.compose.ui.semantics.SemanticsProperties.Text].first().text.removePrefix("#")
            }
            assertEquals(3, tags.size)
            assertEquals("컬러풀", tags.first())
            check(before != tags)
            assertEquals(before, runBlocking { store.read() })
            val button = if (save) "스타일 태그 저장하기" else "저장하지 않고 닫기"
            compose.onNodeWithText(button).performScrollTo().performClick()
            compose.runOnIdle {
                assertEquals(!save, closed)
                assertEquals(if (save) 1 else 0, saveCalls)
            }
            if (save) compose.waitUntil(5000) { runBlocking { store.read() } == tags }
            assertEquals(if (save) tags else before, runBlocking { RoomDiagnosisStore(context, email).read() })
        } finally {
            runBlocking { store.clear() }
        }
    }
}
