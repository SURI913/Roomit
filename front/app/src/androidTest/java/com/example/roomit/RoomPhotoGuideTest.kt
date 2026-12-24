package com.example.roomit

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.roomit.ui.account.RoomPhotoGuide
import com.example.roomit.ui.theme.RoomitTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class RoomPhotoGuideTest {
    @get:Rule val compose = createComposeRule()

    @Test fun showsIllustrationAndRoutesPhotoActions() {
        var selected = ""
        compose.setContent {
            RoomitTheme {
                RoomPhotoGuide(null, { selected = "back" }, { selected = "camera" }, { selected = "gallery" })
            }
        }
        compose.onNodeWithText("TEST").assertDoesNotExist()
        compose.onNodeWithContentDescription("촬영 예시", substring = true).assertIsDisplayed()
        compose.onNodeWithText("갤러리에서 선택").assertIsDisplayed()
        compose.onNodeWithText("카메라로 촬영").performScrollTo().performClick()
        compose.runOnIdle { assertEquals("camera", selected) }
        compose.onNodeWithText("갤러리에서 선택").performScrollTo().performClick()
        compose.runOnIdle { assertEquals("gallery", selected) }
        compose.onNodeWithContentDescription("뒤로 가기").performClick()
        compose.runOnIdle { assertEquals("back", selected) }
    }
}

