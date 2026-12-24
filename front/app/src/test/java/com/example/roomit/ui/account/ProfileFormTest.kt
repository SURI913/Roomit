package com.example.roomit.ui.account

import com.example.roomit.data.Session
import org.junit.Assert.*
import org.junit.Test

class ProfileFormTest {
    private val user = Session("홍길동", "user@example.com", "test")
    private fun form(name: String = user.name, email: String = user.email) =
        ProfileForm(user, name, email) { it.contains('@') }

    @Test fun onlyRealChangesEnableSave() {
        assertFalse(form().canSave)
        assertFalse(form(" 홍길동 ", " user@example.com ").canSave)
        assertTrue(form("새 이름").canSave)
        assertTrue(form(email = "new@example.com").canSave)
    }

    @Test fun invalidFieldsBlockSave() {
        assertFalse(form(" ").canSave)
        assertFalse(form("가".repeat(51)).canSave)
        assertFalse(form(email = "invalid").canSave)
        assertFalse(form(email = "a".repeat(100) + "@example.com").canSave)
        assertTrue(form("가".repeat(50)).canSave)
    }
}
