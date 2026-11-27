package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.ui.theme.CubeSolveTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("CubeSolve", appName)
    }

    @Test
    fun `catalog displays three bottom navigation tabs and switches categories`() {
        composeTestRule.setContent {
            CubeSolveTheme {
                CubeSolveApp()
            }
        }
        composeTestRule.waitForIdle()

        // Default Cubic tab shows 3x3x3 and 3x3x3 Void
        composeTestRule.onNodeWithTag("nav_tab_cubic").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_tab_other").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_tab_patterns").assertIsDisplayed()
        composeTestRule.onNodeWithTag("puzzle_card_CUBE_3X3").assertIsDisplayed()

        // Switch to Other tab -> Pyraminx shown
        composeTestRule.onNodeWithTag("nav_tab_other").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("puzzle_card_PYRAMINX").assertIsDisplayed()

        // Switch to Patterns tab -> 3x3x3 banner & Pattern #1 shown
        composeTestRule.onNodeWithTag("nav_tab_patterns").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("รองรับเฉพาะรูบิคขนาด 3×3×3 เท่านั้น").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pattern_card_1").assertIsDisplayed()
    }
}
