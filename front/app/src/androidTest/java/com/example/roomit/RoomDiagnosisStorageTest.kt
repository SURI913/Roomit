package com.example.roomit

import android.graphics.BitmapFactory
import androidx.test.platform.app.InstrumentationRegistry
import com.example.roomit.ml.RoomStyleClassifier
import com.example.roomit.ui.account.RoomDiagnosisStore
import com.example.roomit.ui.account.roomStyleTags
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.util.UUID

class RoomDiagnosisStorageTest {
    @Test fun importsLegacyTagsOnce() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val email = "${UUID.randomUUID()}@example.test"
        val prefs = context.getSharedPreferences("room_diagnosis", 0)
        val store = RoomDiagnosisStore(context, email.uppercase())
        try {
            assertTrue(prefs.edit().putString("photo:$email", "모던|내추럴|컬러풀").commit())
            assertEquals(listOf("모던", "내추럴", "컬러풀"), store.read())
            assertFalse(prefs.contains("photo:$email"))
            store.clear()
            assertTrue(RoomDiagnosisStore(context, email).read().isEmpty())
        } finally {
            store.clear()
        }
    }

    @Test fun actualModelReturnsRankedTagsAndPersistsOnlyForCurrentAccount() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val email = "${UUID.randomUUID()}@example.test"
        val classifier = RoomStyleClassifier(context.assets)
        val store = RoomDiagnosisStore(context, email)
        try {
            val results = listOf(R.drawable.style_minimal, R.drawable.style_colorful,
                R.drawable.style_industrial, R.drawable.style_natural).map { id ->
                val photo = BitmapFactory.decodeResource(context.resources, id,
                    BitmapFactory.Options().apply { inScaled = false })
                val tags = roomStyleTags(classifier.classify(photo))
                photo.recycle()
                assertEquals(3, tags.distinct().size)
                assertTrue(tags.all { it.matches(Regex("[가-힣]+")) })
                tags
            }
            assertTrue(results.distinct().size > 1)
            assertTrue(store.read().isEmpty())
            assertTrue(store.save(results.first()))
            val reopened = RoomDiagnosisStore(context, email)
            assertEquals(results.first(), reopened.read())
            assertTrue(RoomDiagnosisStore(context, "other-$email").read().isEmpty())
            assertTrue(reopened.save(results.last()))
            assertEquals(results.last(), store.read())
            reopened.clear()
            assertTrue(store.read().isEmpty())
        } finally {
            store.clear()
        }
    }
}
