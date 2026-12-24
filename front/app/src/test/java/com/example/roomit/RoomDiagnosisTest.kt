package com.example.roomit

import com.example.roomit.ui.account.roomStyleTags
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test

class RoomDiagnosisTest {
    @Test fun retainsRankedDistinctStylesOnly() {
        val labels = File("src/main/assets/room_style_labels.txt").readLines().filter { it.isNotBlank() }
        val ranked = listOf(" #${labels.first()} ", labels.first(), "#", "a|b") + labels.drop(1)
        assertEquals(labels.take(3), roomStyleTags(ranked))
    }

    @Test fun neverInventsResults() {
        assertEquals(emptyList<String>(), roomStyleTags(listOf("", "  ", "#")))
    }
}
