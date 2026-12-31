package com.frafio.myfinance.core.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import com.frafio.myfinance.core.data.enums.db.FirestoreEnums.CATEGORIES
import com.frafio.myfinance.core.data.model.ExpenseCategories
import com.frafio.myfinance.features.categorydetail.CategoryDetailContent
import com.frafio.myfinance.features.categorydetail.CategoryDetailStats
import com.frafio.myfinance.features.categorydetail.sampleCategoryDetailStats
import com.frafio.myfinance.features.labeldetail.LabelDetailContent
import com.frafio.myfinance.features.labeldetail.LabelDetailUiState
import com.frafio.myfinance.features.labeldetail.buildLabelDetail
import com.frafio.myfinance.features.labeldetail.sampleTripExpenses
import com.frafio.myfinance.testing.util.setThemedContent
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

// The way to the top bar is 34 dp for the dates of a label, 40 for the month of a category.
private val PAST_HALFWAY = 26.dp
private val BEFORE_HALFWAY = 10.dp

/** The date of the detail screens, which becomes the subtitle of the top bar on scroll. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp")
class DockingSubtitleTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val month = LocalDate.of(2024, 5, 1)
    private var screenHeight by mutableStateOf(800.dp)

    @Test
    fun category_stoppingPastHalfway_putsTheMonthInTheTopBar() {
        setCategoryScreen()

        scrollBy("category_detail_scroll", distanceToMove("May 2024", "category_detail_scroll", PAST_HALFWAY))

        assertThat(shownBounds("May 2024").bottom).isAtMost(pageTop("category_detail_scroll"))
    }

    @Test
    fun label_stoppingPastHalfway_putsTheDatesInTheTopBar() {
        composeTestRule.setThemedContent {
            Screen {
                LabelDetailContent(
                    label = "Japan 2025",
                    state = LabelDetailUiState.Loaded(buildLabelDetail(sampleTripExpenses())!!),
                    onBackClick = {}, onSeeAllExpenses = {}, onFrequentExpenseClick = {}, onCategoryClick = {}
                )
            }
        }

        scrollBy("label_detail_scroll", distanceToMove("3 Feb – 19 Aug 2025", "label_detail_scroll", PAST_HALFWAY))

        assertThat(shownBounds("3 Feb – 19 Aug 2025").bottom).isAtMost(pageTop("label_detail_scroll"))
    }

    @Test
    fun stoppingBeforeHalfway_putsTheMonthBackInThePage() {
        setCategoryScreen()

        scrollBy("category_detail_scroll", distanceToMove("May 2024", "category_detail_scroll", BEFORE_HALFWAY))

        assertMonthIsAtTheTopOfThePage()
    }

    @Test
    fun aPageTooShortToMoveTheMonth_putsItBackInThePage() {
        setCategoryScreen(stats = null)
        val distance = distanceToMove("May 2024", "category_detail_scroll", PAST_HALFWAY)
        // The page ends when the month is past halfway.
        screenHeight = 200.dp
        composeTestRule.waitForIdle()
        screenHeight += maxScroll() - distance

        scrollBy("category_detail_scroll", distance)

        assertMonthIsAtTheTopOfThePage()
    }

    @Composable
    private fun Screen(content: @Composable () -> Unit) = Box(modifier = Modifier.height(screenHeight)) { content() }

    private fun setCategoryScreen(stats: CategoryDetailStats? = sampleCategoryDetailStats(month)) =
        composeTestRule.setThemedContent {
            Screen {
                CategoryDetailContent(
                    category = ExpenseCategories.get(CATEGORIES.DINING.value),
                    month = month,
                    stats = stats,
                    onBackClick = {}, onSeeAllExpenses = {}, onFrequentExpenseClick = {}, onLabelClick = {}
                )
            }
        }

    /** How far to scroll until the [text] is [moved] on its way from the top of the page. */
    private fun distanceToMove(text: String, page: String, moved: Dp): Dp =
        composeTestRule.onNodeWithText(text).getUnclippedBoundsInRoot().top - pageTop(page) + moved

    private fun maxScroll(): Dp {
        val range = composeTestRule.onNodeWithTag("category_detail_scroll").fetchSemanticsNode()
            .config[SemanticsProperties.VerticalScrollAxisRange]
        return with(composeTestRule.density) { range.maxValue().toDp() }
    }

    private fun scrollBy(page: String, distance: Dp) {
        composeTestRule.onNodeWithTag(page).performSemanticsAction(SemanticsActions.ScrollBy) {
            check(it(0f, with(composeTestRule.density) { distance.toPx() }))
        }
        composeTestRule.waitForIdle()
    }

    private fun pageTop(page: String): Dp = composeTestRule.onNodeWithTag(page).getUnclippedBoundsInRoot().top

    /** Where the [text] is shown: only once, in the page or in the top bar. */
    private fun shownBounds(text: String): DpRect {
        val nodes = composeTestRule.onAllNodesWithText(text)
        val shown = nodes.fetchSemanticsNodes().indices.map { nodes[it] }.filter { it.isDisplayed() }
        return shown.single().getUnclippedBoundsInRoot()
    }

    private fun assertMonthIsAtTheTopOfThePage() =
        assertThat((shownBounds("May 2024").top - pageTop("category_detail_scroll")).value).isWithin(1f).of(0f)
}
