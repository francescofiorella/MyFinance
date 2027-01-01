package com.frafio.myfinance.features.home

import androidx.compose.material3.adaptive.Posture
import androidx.compose.material3.adaptive.WindowAdaptiveInfo
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToIndex
import androidx.window.core.layout.WindowSizeClass
import com.frafio.myfinance.core.navigation.HomeTabKey
import com.frafio.myfinance.core.navigation.rememberMyFinanceAppState
import com.frafio.myfinance.features.budget.BudgetContent
import com.frafio.myfinance.testing.data.testIncome
import com.frafio.myfinance.testing.util.setThemedContent
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/** The space left below the last row of a tab, which depends on where the add button is. */
@RunWith(RobolectricTestRunner::class)
class TabBottomSpaceTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    @Config(qualifiers = "w411dp-h891dp")
    fun floatingAddButton_keepsTheLastRowClearOfIt() {
        setScreen(411, 891)

        assertThat(spaceBelowTheLastRow()).isWithin(1f).of(112f)
    }

    @Test
    @Config(qualifiers = "w1280dp-h800dp")
    fun addButtonInTheRail_leavesOnlyAMargin() {
        setScreen(1280, 800)

        assertThat(spaceBelowTheLastRow()).isWithin(1f).of(24f)
    }

    private fun setScreen(widthDp: Int, heightDp: Int) = composeTestRule.setThemedContent {
        HomeScreenContent(
            appState = rememberMyFinanceAppState(),
            currentTab = HomeTabKey.Budget,
            profilePicture = null,
            proPicChoice = null,
            windowAdaptiveInfo = WindowAdaptiveInfo(WindowSizeClass(widthDp, heightDp), Posture()),
            onTabClick = {}, onAddClick = {}, onLogoutClick = {}, onProPicClick = {},
        ) {
            BudgetContent(
                incomes = (1..ROWS).map { testIncome(name = "Row $it", price = 1.0, date = LocalDate.of(2024, 1, 1), id = "row$it") },
                isIncomesEmpty = false, monthlyBudget = 1000.0, annualBudget = 12000.0,
                onEditBudgetClick = {}, onDeleteBudget = {}, itemMetadata = emptyMap(), onItemLongClick = { _, _ -> },
                onLoadMore = {}, scrollRequests = emptyFlow(),
            )
        }
    }

    private fun spaceBelowTheLastRow(): Float {
        val list = composeTestRule.onNodeWithTag("budget_list")
        // The budget, the title, the rows and the space.
        list.performScrollToIndex(ROWS + 2)
        composeTestRule.waitForIdle()
        return (list.getUnclippedBoundsInRoot().bottom - composeTestRule.onNodeWithText("Row $ROWS").getUnclippedBoundsInRoot().bottom).value
    }

    private companion object {
        const val ROWS = 40
    }
}
