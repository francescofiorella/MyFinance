package com.frafio.myfinance.features.home

import androidx.compose.foundation.layout.height
import androidx.compose.material3.adaptive.Posture
import androidx.compose.material3.adaptive.WindowAdaptiveInfo
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.window.core.layout.WindowSizeClass
import com.frafio.myfinance.R
import com.frafio.myfinance.core.components.AddButtonSpace
import com.frafio.myfinance.core.data.model.Income
import com.frafio.myfinance.core.navigation.HomeTabKey
import com.frafio.myfinance.core.navigation.rememberMyFinanceAppState
import com.frafio.myfinance.features.budget.BudgetContent
import com.frafio.myfinance.testing.data.testIncome
import com.frafio.myfinance.testing.util.setThemedContent
import com.frafio.myfinance.testing.util.string
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/** The incomes title of the budget list, which replaces the name of the tab in the top bar. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp")
class IncomesTitleTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private var listHeight by mutableStateOf(700.dp)

    @Test
    fun stoppingPastHalfway_putsTheTitleInTheTopBar() {
        setScreen(incomes(40))

        scrollBy(distanceToMoveTitle(0.7f))

        assertTopBarShowsIncomes(true)
    }

    @Test
    fun stoppingBeforeHalfway_putsTheTitleBackInTheList() {
        setScreen(incomes(40))

        scrollBy(distanceToMoveTitle(0.3f))

        assertTopBarShowsIncomes(false)
        assertTitleIsAtTheTopOfTheList()
    }

    @Test
    fun aListTooShortToMoveTheTitle_putsItBackInTheList() {
        setScreen(incomes(1))
        val title = titleBounds()
        val contentBelow = composeTestRule.onNodeWithText("Row 1").getUnclippedBoundsInRoot().bottom - title.top + AddButtonSpace
        val distance = distanceToMoveTitle(1f)
        // The list ends when the title is 70% of the way.
        listHeight = contentBelow - title.height * 0.7f

        scrollBy(distance)

        assertTopBarShowsIncomes(false)
        assertTitleIsAtTheTopOfTheList()
    }

    private fun incomes(count: Int) =
        (1..count).map { testIncome(name = "Row $it", price = 1.0, date = LocalDate.of(2024, 1, 1), id = "row$it") }

    private fun setScreen(incomes: List<Income>) = composeTestRule.setThemedContent {
        val appState = rememberMyFinanceAppState()
        HomeScreenContent(
            appState = appState,
            currentTab = HomeTabKey.Budget,
            profilePicture = null,
            proPicChoice = null,
            windowAdaptiveInfo = WindowAdaptiveInfo(WindowSizeClass(411, 891), Posture()),
            onTabClick = {}, onAddClick = {}, onLogoutClick = {}, onProPicClick = {},
        ) {
            BudgetContent(
                modifier = Modifier.height(listHeight),
                incomes = incomes, isIncomesEmpty = false, monthlyBudget = 1000.0, annualBudget = 12000.0,
                onEditBudgetClick = {}, onDeleteBudget = {}, itemMetadata = emptyMap(), onItemLongClick = { _, _ -> },
                onLoadMore = {}, scrollRequests = emptyFlow(),
                titleTarget = { appState.incomesTitleTarget },
                onTitleProgressChange = { appState.incomesTitleProgress = it },
            )
        }
    }

    /** How far to scroll until the given part of the title is past the top of the list. */
    private fun distanceToMoveTitle(fraction: Float): Dp = titleBounds().let { it.top - listTop() + it.height * fraction }

    private fun scrollBy(distance: Dp) {
        composeTestRule.onNodeWithTag("budget_list").performSemanticsAction(SemanticsActions.ScrollBy) {
            check(it(0f, with(composeTestRule.density) { distance.toPx() }))
        }
        composeTestRule.waitForIdle()
    }

    private fun titleBounds() = composeTestRule.onNodeWithText(string(R.string.incomes)).getUnclippedBoundsInRoot()

    private fun listTop() = composeTestRule.onNodeWithTag("budget_list").getUnclippedBoundsInRoot().top

    private fun assertTitleIsAtTheTopOfTheList() =
        assertThat((titleBounds().top - listTop()).value).isWithin(1f).of(0f)

    private fun assertTopBarShowsIncomes(shown: Boolean) {
        // The list may keep its title composed once it has scrolled away.
        val titles = composeTestRule.onAllNodesWithText(string(R.string.incomes))
        assertThat(titles.fetchSemanticsNodes().indices.count { titles[it].isDisplayed() }).isEqualTo(1)
        // The navigation bar always shows the name of the tab.
        composeTestRule.onAllNodesWithText(string(R.string.budget)).assertCountEquals(if (shown) 1 else 2)
    }
}
