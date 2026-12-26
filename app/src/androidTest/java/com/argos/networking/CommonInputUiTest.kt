package com.argos.networking

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.junit.Rule
import org.junit.Test

class CommonInputUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun focusedInput_clearActionEmptiesValueAndRemovesFocus() {
        val value = mutableStateOf("192.168.1.1")

        composeRule.setContent {
            MaterialTheme {
                OutlinedTextField(
                    value = value.value,
                    onValueChange = { value.value = it },
                    modifier = Modifier.testTag("common-input"),
                    singleLine = true
                )
            }
        }

        composeRule.onNodeWithTag("common-input").performClick()
        composeRule.onNodeWithTag("common-input").performTextInput("0")

        composeRule.onNodeWithContentDescription("Clear input and dismiss keyboard")
            .performClick()

        composeRule.onNodeWithTag("common-input")
            .assertTextEquals("")
            .assertIsNotFocused()
    }
}
