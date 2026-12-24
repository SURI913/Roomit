package com.example.roomit

import androidx.test.platform.app.InstrumentationRegistry
import com.example.roomit.data.TokenStore
import org.junit.Assert.*
import org.junit.Test

class TokenStoreTest {
    @Test fun encryptedTokenSurvivesNewStoreAndLogoutClearsIt() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        val context = object : android.content.ContextWrapper(app) {
            override fun getNoBackupFilesDir() = app.cacheDir.resolve("token-test")
        }
        val store = TokenStore(context)
        try {
            store.save("sample-token")
            assertFalse(context.noBackupFilesDir.resolve("login.token").readText().contains("sample-token"))
            assertEquals("sample-token", TokenStore(context).read())
            store.clear()
            assertNull(TokenStore(context).read())
        } finally {
            store.clear()
        }
    }
}
