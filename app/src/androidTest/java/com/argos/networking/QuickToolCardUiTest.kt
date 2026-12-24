package com.argos.networking

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.platform.testTag
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class QuickToolCardUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun quickToolCard_displaysTitleAndSubtitle() {
        composeRule.setContent {
            MaterialTheme {
                QuickToolCard(
                    title = "VLSM",
                    subtitle = "Variable length subnet calculation",
                    modifier = Modifier.testTag("quick-tool-card"),
                    onClick = {}
                )
            }
        }

        composeRule.onNodeWithText("VLSM").assertIsDisplayed()
        composeRule.onNodeWithText("Variable length subnet calculation").assertIsDisplayed()
    }

    @Test
    fun quickToolCard_clickInvokesNavigationCallback() {
        var clicked = false
        composeRule.setContent {
            MaterialTheme {
                QuickToolCard(
                    title = "VLSM",
                    subtitle = "Open VLSM calculator",
                    modifier = Modifier.testTag("quick-tool-card"),
                    onClick = { clicked = true }
                )
            }
        }

        composeRule.onNodeWithText("VLSM").performClick()
        composeRule.runOnIdle {
            assertTrue("QuickToolCard click should invoke its callback", clicked)
        }
    }
}
