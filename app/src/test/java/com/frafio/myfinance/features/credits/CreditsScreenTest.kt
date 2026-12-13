package com.frafio.myfinance.features.credits

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.frafio.myfinance.R
import com.frafio.myfinance.testing.util.setThemedContent
import com.frafio.myfinance.testing.util.string
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp")
class CreditsScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private var backClicks = 0
    private var licensesClicks = 0
    private val openedLinks = mutableListOf<String>()

    private fun setScreen() {
        composeTestRule.setThemedContent {
            CreditsContent(
                versionName = "1.2.3",
                onBackClick = { backClicks++ },
                onOpenLink = { openedLinks += it },
                onOpenSourceLicenses = { licensesClicks++ }
            )
        }
    }

    private fun scrollTo(tag: String) = composeTestRule.onNodeWithTag("credits_list").performScrollToNode(hasTestTag(tag))

    @Test
    fun showsTheCreditsTitle() {
        setScreen()

        composeTestRule.onNodeWithText(string(R.string.credits)).assertIsDisplayed()
    }

    @Test
    fun author_isListedUnderTheAppName_andOpensTheirGitHubProfile() {
        setScreen()

        composeTestRule.onNodeWithText(string(R.string.app_name)).assertIsDisplayed()
        composeTestRule.onNodeWithText(string(R.string.credits_author)).assertIsDisplayed()
        composeTestRule.onNodeWithText(string(R.string.credits_author_description)).assertIsDisplayed()
        composeTestRule.onNodeWithTag("credits_author").performClick()

        assertThat(openedLinks).containsExactly("https://github.com/francescofiorella")
    }

    @Test
    fun sourceCode_isListedUnderTheAppName_andOpensTheRepository() {
        setScreen()

        composeTestRule.onNodeWithText(string(R.string.credits_source_code)).assertIsDisplayed()
        composeTestRule.onNodeWithText(string(R.string.credits_source_code_description)).assertIsDisplayed()
        composeTestRule.onNodeWithTag("credits_source_code").performClick()

        assertThat(openedLinks).containsExactly("https://github.com/francescofiorella/MyFinance")
    }

    @Test
    fun reportAnIssue_isListedUnderTheAppName_andOpensTheRepositoryIssues() {
        setScreen()

        composeTestRule.onNodeWithText(string(R.string.credits_report_issue)).assertIsDisplayed()
        composeTestRule.onNodeWithText(string(R.string.credits_report_issue_description)).assertIsDisplayed()
        composeTestRule.onNodeWithTag("credits_report_issue").performClick()

        assertThat(openedLinks).containsExactly("https://github.com/francescofiorella/MyFinance/issues")
    }

    @Test
    fun listsTheDesignCredits() {
        setScreen()

        composeTestRule.onNodeWithText(string(R.string.credits_design)).assertIsDisplayed()
        listOf(
            R.string.credits_storyset to R.string.credits_storyset_description,
            R.string.credits_google_sans_flex to R.string.credits_google_sans_flex_description,
            R.string.credits_material_symbols to R.string.credits_material_symbols_description
        ).forEach { (title, description) ->
            composeTestRule.onNodeWithTag("credits_list").performScrollToNode(hasText(string(title)))
            composeTestRule.onNodeWithText(string(title)).assertIsDisplayed()
            composeTestRule.onNodeWithText(string(description)).assertIsDisplayed()
        }
    }

    @Test
    fun storyset_opensItsWebsite() {
        setScreen()

        scrollTo("credits_storyset")
        composeTestRule.onNodeWithTag("credits_storyset").performClick()

        assertThat(openedLinks).containsExactly("https://storyset.com")
    }

    @Test
    fun googleSansFlex_opensItsGoogleFontsPage() {
        setScreen()

        scrollTo("credits_google_sans_flex")
        composeTestRule.onNodeWithTag("credits_google_sans_flex").performClick()

        assertThat(openedLinks).containsExactly("https://fonts.google.com/specimen/Google+Sans+Flex")
    }

    @Test
    fun materialSymbols_opensItsGoogleFontsPage() {
        setScreen()

        scrollTo("credits_material_symbols")
        composeTestRule.onNodeWithTag("credits_material_symbols").performClick()

        assertThat(openedLinks).containsExactly("https://fonts.google.com/icons")
    }

    @Test
    fun openSourceLicenses_isListedUnderSoftware_andOpensTheLicenses() {
        setScreen()

        scrollTo("credits_open_source_licenses")
        composeTestRule.onNodeWithText(string(R.string.credits_software)).assertIsDisplayed()
        composeTestRule.onNodeWithText(string(R.string.open_source_licenses_description)).assertIsDisplayed()
        composeTestRule.onNodeWithTag("credits_open_source_licenses").performClick()

        assertThat(licensesClicks).isEqualTo(1)
        assertThat(openedLinks).isEmpty()
    }

    @Test
    fun back_invokesTheCallback() {
        setScreen()

        composeTestRule.onNodeWithContentDescription(string(R.string.navigate_up)).performClick()

        assertThat(backClicks).isEqualTo(1)
        assertThat(openedLinks).isEmpty()
        assertThat(licensesClicks).isEqualTo(0)
    }
}
