package com.frafio.myfinance.core.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertLeftPositionInRootIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import com.frafio.myfinance.testing.util.setThemedContent
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class EmptyStateTransitionTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun eachState_replacesThePreviousOne() {
        val texts = mapOf(null to "loading", true to "empty", false to "content")
        var isEmpty by mutableStateOf<Boolean?>(null)
        composeTestRule.setThemedContent {
            EmptyStateTransition(isEmpty = isEmpty) { Text(text = texts.getValue(it)) }
        }

        listOf(null, true, false, true, null).forEach { state ->
            isEmpty = state
            texts.forEach { (key, text) ->
                val node = composeTestRule.onNodeWithText(text)
                if (key == state) node.assertIsDisplayed() else node.assertDoesNotExist()
            }
        }
    }

    @Test
    fun content_keepsItsOwnWidth_centered() {
        composeTestRule.setThemedContent {
            EmptyStateTransition(isEmpty = false, modifier = Modifier.size(300.dp)) {
                Box(modifier = Modifier.testTag("content").widthIn(max = 100.dp).fillMaxSize())
            }
        }

        composeTestRule.onNodeWithTag("content")
            .assertWidthIsEqualTo(100.dp)
            .assertLeftPositionInRootIsEqualTo(100.dp)
    }
}
