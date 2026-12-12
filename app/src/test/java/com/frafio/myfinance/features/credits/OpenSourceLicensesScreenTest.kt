package com.frafio.myfinance.features.credits

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.frafio.myfinance.R
import com.frafio.myfinance.testing.util.performClickAction
import com.frafio.myfinance.testing.util.setThemedContent
import com.frafio.myfinance.testing.util.string
import com.google.common.truth.Truth.assertThat
import com.mikepenz.aboutlibraries.Libs
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp")
class OpenSourceLicensesScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private var backClicks = 0
    private val openedLinks = mutableListOf<String>()

    private fun setScreen(libraries: Libs? = testLibraries()) {
        // Inline, so the licence sheet renders without a window.
        composeTestRule.setThemedContent(inline = true) {
            OpenSourceLicensesContent(
                libraries = libraries,
                onBackClick = { backClicks++ },
                onOpenLink = { openedLinks += it }
            )
        }
    }

    @Test
    fun showsTheTitle() {
        setScreen()

        composeTestRule.onNodeWithText(string(R.string.open_source_licenses)).assertIsDisplayed()
    }

    @Test
    fun listsEveryLibrary_withItsAuthorVersionAndLicense() {
        setScreen()

        composeTestRule.onNodeWithText("Alpha Library").assertIsDisplayed()
        composeTestRule.onNodeWithText("Alpha Inc. · 1.2.0").assertIsDisplayed()
        composeTestRule.onNodeWithText("Apache License 2.0").assertIsDisplayed()
        composeTestRule.onNodeWithText("Beta Library").assertIsDisplayed()
        composeTestRule.onNodeWithText("Gamma Library").assertIsDisplayed()
        composeTestRule.onNodeWithText("2.0.3").assertIsDisplayed()
        composeTestRule.onNodeWithText("Link Only Terms").assertIsDisplayed()
    }

    @Test
    fun libraryWithLicenseText_opensItInTheSheet() {
        setScreen()
        composeTestRule.onNodeWithTag("license_sheet_text").assertDoesNotExist()

        composeTestRule.onNodeWithText("Beta Library").performClickAction()

        composeTestRule.onNodeWithTag("license_sheet_text").assertExists()
        composeTestRule.onNodeWithText(TEST_LICENSE_TEXT).assertExists()
        // The licence chip and the sheet title.
        composeTestRule.onAllNodesWithText("Test License").assertCountEquals(2)
        assertThat(openedLinks).isEmpty()
    }

    @Test
    fun libraryWithOnlyALicenseLink_opensThePage_andNoSheet() {
        setScreen()

        composeTestRule.onNodeWithText("Gamma Library").performClickAction()

        assertThat(openedLinks).containsExactly(LINK_ONLY_LICENSE_URL)
        composeTestRule.onNodeWithTag("license_sheet_text").assertDoesNotExist()
    }

    @Test
    fun whileLoading_showsTheTitleAndNoLibraries() {
        setScreen(libraries = null)

        composeTestRule.onNodeWithText(string(R.string.open_source_licenses)).assertIsDisplayed()
        composeTestRule.onNodeWithText("Alpha Library").assertDoesNotExist()
    }

    @Test
    fun back_invokesTheCallback() {
        setScreen()

        composeTestRule.onNodeWithContentDescription(string(R.string.navigate_up)).performClick()

        assertThat(backClicks).isEqualTo(1)
    }
}
