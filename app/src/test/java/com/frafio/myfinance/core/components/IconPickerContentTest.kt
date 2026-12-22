package com.frafio.myfinance.core.components

import androidx.annotation.StringRes
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import com.frafio.myfinance.R
import com.frafio.myfinance.core.data.model.CustomIcon
import com.frafio.myfinance.core.data.model.EmojiCatalog
import com.frafio.myfinance.core.data.model.IconCatalog
import com.frafio.myfinance.testing.util.setThemedContent
import com.frafio.myfinance.testing.util.string
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp")
class IconPickerContentTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private var icons = IconCatalog(
        sequenceOf(
            "flight\te539\ttravel\tplane",
            "directions_car\teff7\ttransport\tdrive",
            // In no group: only searching finds it.
            "celebration\tea65\t\tparty",
        )
    )
    private var emojis = EmojiCatalog(
        sequenceOf(
            "😀\tsmileys\tgrinning face\thappy\t",
            "👋\tpeople\twaving hand\thello\t👋 👋🏻 👋🏼 👋🏽 👋🏾 👋🏿",
            "🍝\tfood\tspaghetti\tpasta\t",
        )
    )
    private val car = CustomIcon.Symbol("directions_car", 0xeff7)
    private val picked = mutableListOf<CustomIcon?>()

    private fun setPicker(current: CustomIcon? = null) = composeTestRule.setThemedContent {
        IconPickerContent(icons = icons, emojis = emojis, title = "Japan", current = current, defaultRes = R.drawable.ic_sell_filled, onPick = { picked += it })
    }

    private fun showEmojis() {
        composeTestRule.onNodeWithContentDescription(string(R.string.icon_kind_emoji)).performClick()
    }

    private fun tab(@StringRes title: Int) =
        composeTestRule.onNode(hasContentDescription(string(title)) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))

    @Test
    fun opensAtTheTopWhateverTheCurrentIcon_andATabScrollsToItsGroup() {
        // Groups longer than the screen.
        val fillers = listOf("travel", "transport", "people").flatMap { group -> List(200) { "$group$it\ta1\t$group\t" } }
        icons = IconCatalog(sequenceOf("flight\te539\ttravel\tplane", "directions_car\teff7\ttransport\tdrive") + fillers)
        setPicker(current = car)
        tab(R.string.icons_travel).assertIsSelected()
        composeTestRule.onNodeWithContentDescription("flight").assertIsDisplayed()

        tab(R.string.icons_transport).performClick()
        tab(R.string.icons_transport).assertIsSelected()
        composeTestRule.onNodeWithContentDescription("directions car").assertIsDisplayed().assertIsSelected()
        composeTestRule.onNodeWithContentDescription("flight").assertDoesNotExist()
    }

    @Test
    fun atTheEnd_theLastGroupWithIconsIsSelected_evenIfTooShortToReachTheTop() {
        // No icons in Maps, the last tab.
        icons = IconCatalog((List(200) { "travel$it\ta1\ttravel\t" } + "person\ta1\tpeople\t").asSequence())
        setPicker()

        tab(R.string.icons_people).performClick()

        composeTestRule.onNodeWithContentDescription("person").assertIsDisplayed()
        tab(R.string.icons_people).assertIsSelected()
    }

    @Test
    fun scrolling_selectsTheTabOfTheGroupInView_andKeepsItInView() {
        emojis = EmojiCatalog(listOf("smileys", "flags").flatMap { group -> List(200) { "$group$it\t$group\t$group\t\t" } }.asSequence())
        setPicker()
        showEmojis()
        assertThat(tab(R.string.emojis_flags).getBoundsInRoot().width).isLessThan(40.dp)

        composeTestRule.onNodeWithTag("emoji_picker_grid").performScrollToNode(hasContentDescription("flags150"))

        tab(R.string.emojis_flags).assertIsSelected()
        assertThat(tab(R.string.emojis_flags).getBoundsInRoot().width).isEqualTo(40.dp)
    }

    @Test
    fun opensOnTheIcons_evenWithAnEmoji() {
        setPicker(current = CustomIcon.Emoji("🍝"))
        composeTestRule.onNodeWithContentDescription("🍝").assertIsNotDisplayed()

        composeTestRule.onNodeWithContentDescription("flight").performClick()

        assertThat(picked).containsExactly(CustomIcon.Symbol("flight", 0xe539))
    }

    @Test
    fun aLongPress_offersTheSkinTones() {
        setPicker(current = car)
        showEmojis()

        composeTestRule.onNodeWithContentDescription("👋").performTouchInput { longClick() }
        composeTestRule.onNodeWithContentDescription("👋🏽").performClick()

        assertThat(picked).containsExactly(CustomIcon.Emoji("👋🏽"))
        composeTestRule.onNodeWithContentDescription("👋🏽").assertDoesNotExist()
    }

    @Test
    fun theSearch_isKeptWhenSwitchingToTheEmojis() {
        setPicker()
        composeTestRule.onNodeWithTag("search_field").performTextInput("pasta")
        showEmojis()

        composeTestRule.waitUntilExactlyOneExists(hasContentDescription("🍝"), 10_000)
        composeTestRule.onNodeWithContentDescription("😀").assertDoesNotExist()
    }

    @Test
    fun aNewSearch_startsFromTheTop() {
        icons = IconCatalog(List(400) { "icon$it\ta1\ttravel\tplane${if (it % 2 == 0) " air" else ""}" }.asSequence())
        setPicker()
        composeTestRule.onNodeWithTag("search_field").performTextInput("plane")
        composeTestRule.waitUntilExactlyOneExists(hasContentDescription("icon1"), 10_000)
        composeTestRule.onNodeWithTag("icon_picker_grid").performScrollToNode(hasContentDescription("icon390"))

        composeTestRule.onNodeWithTag("search_field").performTextInput(" air")

        composeTestRule.waitUntilExactlyOneExists(hasContentDescription("icon0"), 10_000)
        composeTestRule.onNodeWithContentDescription("icon0").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("icon1").assertDoesNotExist()
    }

    @Test
    fun searching_findsIconsOutsideTheGroups_andTellsWhenThereAreNone() {
        setPicker()

        composeTestRule.onNodeWithTag("search_field").performTextInput("party")
        composeTestRule.waitUntilExactlyOneExists(hasContentDescription("celebration"), 10_000)
        tab(R.string.icons_travel).assertDoesNotExist()

        composeTestRule.onNodeWithTag("search_field").performTextInput("zzz")
        composeTestRule.waitUntilExactlyOneExists(hasText(string(R.string.no_icons_found)), 10_000)
        composeTestRule.onNodeWithText(string(R.string.no_icons_found)).assertIsDisplayed()
    }
}
