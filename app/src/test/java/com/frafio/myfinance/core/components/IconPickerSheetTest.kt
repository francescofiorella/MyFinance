package com.frafio.myfinance.core.components

import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import com.frafio.myfinance.R
import com.frafio.myfinance.testing.util.setThemedContent
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp")
class IconPickerSheetTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val search get() = composeTestRule.onNodeWithTag("search_field")
    private val title get() = composeTestRule.onNodeWithText("Japan")

    @Test
    fun theSearch_extendsTheSheet_andReducingItClosesTheKeyboard() {
        composeTestRule.setThemedContent {
            IconPickerSheet(show = true, title = "Japan", current = null, defaultRes = R.drawable.ic_sell_filled, onPick = {}, onDismiss = {})
        }
        composeTestRule.waitForIdle()
        val halfOpen = title.getUnclippedBoundsInRoot().top

        search.performClick()
        composeTestRule.waitForIdle()
        val extended = title.getUnclippedBoundsInRoot().top
        assertThat(extended.value).isLessThan(halfOpen.value)
        search.assertIsFocused()

        title.performTouchInput { swipeDown(startY = centerY, endY = centerY + 300 * density, durationMillis = 1_000) }
        composeTestRule.waitForIdle()
        assertThat(title.getUnclippedBoundsInRoot().top.value).isWithin(1f).of(halfOpen.value)
        search.assertIsNotFocused()

        search.performClick()
        composeTestRule.waitForIdle()
        assertThat(title.getUnclippedBoundsInRoot().top.value).isWithin(1f).of(extended.value)
    }

    @Test
    fun theEmojis_areReadyBeforeTheyAreShown() {
        composeTestRule.setThemedContent {
            IconPickerSheet(show = true, title = "Japan", current = null, defaultRes = R.drawable.ic_sell_filled, onPick = {}, onDismiss = {})
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("emoji_picker_grid").assertExists().assertIsNotDisplayed()
    }
}
