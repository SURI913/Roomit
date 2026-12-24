package com.example.roomit.data

import org.junit.Assert.*
import org.junit.Test

class NotificationInboxTest {
    private fun item(n: Long) = InboxItem(n.toString(), 7L, "재고", "본문", n)

    @Test fun newestFirstAndDuplicateCannotResetReadState() {
        val items = listOf(item(2)).receive(item(1)).markRead("2").receive(item(2))
        assertEquals(listOf("2", "1"), items.map { it.id })
        assertTrue(items.first().read)
        assertFalse(items.last().read)
        assertEquals(items.map { it.id }, items.markRead().map { it.id })
        assertTrue(items.markRead().all { it.read })
    }

    @Test fun keepsLatestHundredOnly() {
        val items = (1L..101L).map(::item).dropLast(1).receive(item(101))
        assertEquals(100, items.size)
        assertEquals("101", items.first().id)
        assertEquals("2", items.last().id)
    }
}
