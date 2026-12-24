package com.example.roomit

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NfcProductTest {
    @Test fun acceptsOnlyRoomitProductUris() {
        assertEquals(1L, productIdFromTagUri("roomit://product/1"))
        for (uri in listOf("roomit://product/0", "roomit://product/-1", "roomit://product/1/2",
            "roomit://product/9223372036854775808", "other://product/1")) {
            assertNull(productIdFromTagUri(uri))
        }
    }

    @Test fun readsProductNumbers() {
        assertEquals(42L, parseTagId("\u0002ko 0042\n".toByteArray()))
        assertEquals(42L, parseTagId(byteArrayOf(0x82.toByte()) + "en".toByteArray() +
            "42".toByteArray(Charsets.UTF_16)))
        assertEquals(42L, parseTagId("42".toByteArray(), plain = true))
    }

    @Test fun rejectsInvalidNumbersAndTruncatedRecords() {
        for (value in listOf("", "0", "-1", "+1", "1 2", "42a", "9223372036854775808")) {
            assertNull(parseTagId("\u0002en$value".toByteArray()))
        }
        assertNull(parseTagId(byteArrayOf(5, 1)))
        assertNull(parseTagId(byteArrayOf()))
    }
}
