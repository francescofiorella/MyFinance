package com.frafio.myfinance.features.dashboard.components

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.frafio.myfinance.R
import com.frafio.myfinance.core.data.model.MonthlyTotal
import com.frafio.myfinance.core.utils.activeCurrencyCode
import com.frafio.myfinance.testing.data.testExpense
import com.frafio.myfinance.testing.util.setThemedContent
import com.frafio.myfinance.testing.util.string
import com.google.common.truth.Truth.assertThat
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/** The five dashboard cards; the bar and pie charts inside them are covered in `core/components`. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp")
class DashboardCardsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val events = mutableListOf<String>()
    private val today = LocalDate.of(2024, 5, 29)

    @Before
    fun setup() {
        activeCurrencyCode = "EUR"
    }

    @After
    fun teardown() {
        activeCurrencyCode = "EUR"
    }

    /**
     * The prev / next / today buttons come first in tree order; the other plain clickables are the
     * zero-size overflow indicators of the `ButtonGroup`s, and the chart bars are toggleable.
     */
    private fun navButtons() = composeTestRule.onAllNodes(hasClickAction() and !isToggleable())

    // region BudgetIndicatorCard

    @Test
    fun budgetIndicator_withBudget_showsAmountBudgetAndToggles() {
        composeTestRule.setThemedContent {
            BudgetIndicatorCard(monthShown = true, thisMonthSum = 450.0, thisYearSum = 5400.0, monthlyBudget = 1000.0, onToggleMonthShown = { events += "toggle:$it" })
        }

        composeTestRule.onNodeWithText("€ 450.00").assertIsDisplayed()
        composeTestRule.onNodeWithText(string(R.string.expenses_budget)).assertIsDisplayed()
        composeTestRule.onNodeWithText("€ 1,000.00").assertIsDisplayed()
        composeTestRule.onNodeWithText(string(R.string.annual)).performClick()
        composeTestRule.onNodeWithText(string(R.string.monthly)).performClick()

        assertThat(events).containsExactly("toggle:false", "toggle:true").inOrder()
    }

    @Test
    fun budgetIndicator_annual_showsYearSumAgainstTwelveBudgets() {
        composeTestRule.setThemedContent {
            BudgetIndicatorCard(monthShown = false, thisMonthSum = 450.0, thisYearSum = 5400.0, monthlyBudget = 1000.0, onToggleMonthShown = {})
        }

        composeTestRule.onNodeWithText("€ 5,400.00").assertIsDisplayed()
        composeTestRule.onNodeWithText("€ 12,000.00").assertIsDisplayed()
    }

    @Test
    fun budgetIndicator_withoutBudget_showsOnlyTheMonthSum() {
        composeTestRule.setThemedContent {
            BudgetIndicatorCard(monthShown = true, thisMonthSum = 450.0, thisYearSum = 5400.0, monthlyBudget = 0.0, onToggleMonthShown = {})
        }

        composeTestRule.onNodeWithText("€ 450.00").assertIsDisplayed()
        composeTestRule.onNodeWithText(string(R.string.this_month)).assertIsDisplayed()
        composeTestRule.onNodeWithText(string(R.string.expenses_budget)).assertDoesNotExist()
        composeTestRule.onNodeWithText(string(R.string.annual)).assertDoesNotExist()
    }

    @Test
    fun budgetIndicator_overBudget_stillShowsTheAmount() {
        composeTestRule.setThemedContent {
            BudgetIndicatorCard(monthShown = true, thisMonthSum = 1500.0, thisYearSum = 5400.0, monthlyBudget = 1000.0, onToggleMonthShown = {})
        }

        composeTestRule.onNodeWithText("€ 1,500.00").assertIsDisplayed()
    }

    // endregion

    // region MonthlyExpensesChartCard

    private val entries = (9..12).map { MonthlyTotal(value = it * 10.0, year = 2024, month = it) }

    @Test
    fun monthlyChart_navigationButtons_honourFlagsAndInvokeCallbacks() {
        composeTestRule.setThemedContent {
            MonthlyExpensesChartCard(
                barChartData = entries, monthlyBudget = 0.0,
                onPreviousDate = { events += "prev" }, onNextDate = { events += "next" }, onToday = { events += "today" },
                isNextDateEnabled = false,
            )
        }

        navButtons()[0].assertIsDisplayed().assertIsEnabled().performClick()
        navButtons()[1].assertIsNotEnabled()
        navButtons()[2].performClick()

        assertThat(events).containsExactly("prev", "today").inOrder()
        composeTestRule.onNodeWithText(string(R.string.monthly_expenses)).assertIsDisplayed()
    }

    @Test
    fun monthlyChart_previousDisabled() {
        composeTestRule.setThemedContent {
            MonthlyExpensesChartCard(barChartData = entries, monthlyBudget = 0.0, onPreviousDate = {}, onNextDate = { events += "next" }, onToday = {}, isPreviousDateEnabled = false)
        }

        navButtons()[0].assertIsNotEnabled()
        navButtons()[1].assertIsEnabled().performClick()

        assertThat(events).containsExactly("next")
    }

    // January 2023 to December 2024, as loaded for the longest range.
    private val twoYears = (0 until 24).map { MonthlyTotal(value = 100.0 + it, year = 2023 + it / 12, month = it % 12 + 1) }

    // Months per range as the ViewModel would report them, with the dynamic range fitting 6.
    private val rangeCounts = listOf(6, 6, 12, 24)

    private fun showRangedChart(
        trackingStart: LocalDate? = null,
        availableRanges: List<Int> = listOf(0, 1, 2, 3),
        initialRange: Int = 0
    ) {
        var range by mutableIntStateOf(initialRange)
        composeTestRule.setThemedContent {
            MonthlyExpensesChartCard(
                barChartData = twoYears, monthlyBudget = 0.0,
                onPreviousDate = {}, onNextDate = {}, onToday = {},
                selectedRange = range, onSelectedRangeChange = { range = it; events += "range:$it" },
                shownCount = rangeCounts[if (range in availableRanges) range else 0], onVisibleCountChanged = { events += "visible:$it" },
                availableRanges = availableRanges, trackingStart = trackingStart,
            )
        }
    }

    private fun bar(monthYear: String) = composeTestRule.onNodeWithContentDescription(monthYear, substring = true)

    @Test
    fun monthlyChart_rangeButtons_showTheLatestMonthsOfTheSelectedRange() {
        showRangedChart()

        composeTestRule.onNodeWithText(string(R.string.bar_chart_range_dynamic)).assertIsOn()
        composeTestRule.onNodeWithText(string(R.string.bar_chart_range_6_months)).assertIsOff()
        bar("July 2024").assertExists()
        bar("June 2024").assertDoesNotExist()

        composeTestRule.onNodeWithText(string(R.string.bar_chart_range_1_year)).performClick()
        bar("January 2024").assertExists()
        bar("December 2023").assertDoesNotExist()

        composeTestRule.onNodeWithText(string(R.string.bar_chart_range_2_years)).performClick()
        bar("January 2023").assertExists()

        assertThat(events.filter { it.startsWith("range") }).containsExactly("range:2", "range:3").inOrder()
    }

    @Test
    fun monthlyChart_monthsBeforeTheTrackingStart_haveNoBar_butKeepTheirAxisLabel() {
        showRangedChart(trackingStart = LocalDate.of(2024, 7, 1))
        composeTestRule.onNodeWithText(string(R.string.bar_chart_range_1_year)).performClick()

        bar("June 2024").assertDoesNotExist()
        bar("January 2024").assertDoesNotExist()
        bar("July 2024").assertExists()
        composeTestRule.onAllNodes(isToggleable() and hasContentDescription("2024", substring = true)).assertCountEquals(6)
        composeTestRule.onNodeWithText("01").assertExists()
    }

    @Test
    fun monthlyChart_onlyShowsTheAvailableRanges_andReportsTheirRangeIndex() {
        showRangedChart(availableRanges = listOf(0, 1, 2))

        composeTestRule.onNodeWithText(string(R.string.bar_chart_range_2_years)).assertDoesNotExist()
        composeTestRule.onNodeWithText(string(R.string.bar_chart_range_6_months)).assertExists()
        composeTestRule.onNodeWithText(string(R.string.bar_chart_range_1_year)).performClick()

        bar("January 2024").assertExists()
        assertThat(events.filter { it.startsWith("range") }).containsExactly("range:2")
    }

    @Test
    fun monthlyChart_unavailableSelectedRange_showsAutoAsSelected() {
        showRangedChart(availableRanges = listOf(0, 1, 2), initialRange = 3)

        composeTestRule.onNodeWithText(string(R.string.bar_chart_range_dynamic)).assertIsOn()
        bar("June 2024").assertDoesNotExist()
    }

    @Test
    fun monthlyChart_onlyAuto_hidesTheRangeButtons() {
        showRangedChart(availableRanges = listOf(0))

        composeTestRule.onNodeWithText(string(R.string.bar_chart_range_dynamic)).assertDoesNotExist()
        composeTestRule.onNodeWithText(string(R.string.bar_chart_range_6_months)).assertDoesNotExist()
        bar("December 2024").assertExists()
    }

    @Test
    fun monthlyChart_reportsHowManyBarsFitTheCard() {
        showRangedChart()

        // 411 dp minus the card's 2 * 16 and 2 * 24 dp padding, over 40 + 2 * 3 dp per bar.
        assertThat(events).contains("visible:7")
    }

    @Test
    fun monthlyChart_rangeChange_keepsTheSelectedMonthWhileItIsShown() {
        showRangedChart()
        bar("September 2024").performClick()

        composeTestRule.onNodeWithText(string(R.string.bar_chart_range_1_year)).performClick()
        composeTestRule.onNodeWithText("September 2024").assertIsDisplayed()

        composeTestRule.onNodeWithText(string(R.string.bar_chart_range_6_months)).performClick()
        composeTestRule.onNodeWithText("September 2024").assertIsDisplayed()
    }

    @Test
    fun monthlyChart_rangeChange_clearsTheSelection_whenTheSelectedOneIsNoLongerShown() {
        showRangedChart()
        composeTestRule.onNodeWithText(string(R.string.bar_chart_range_2_years)).performClick()
        bar("February 2023").performClick()
        composeTestRule.onNodeWithText("February 2023").assertIsDisplayed()

        composeTestRule.onNodeWithText(string(R.string.bar_chart_range_6_months)).performClick()

        // July to December 2024: 118 to 123.
        composeTestRule.onNodeWithText("€ 120.50").assertIsDisplayed()
        composeTestRule.onNodeWithText("February 2023").assertDoesNotExist()
    }

    private fun averageLabel(months: Int) =
        ApplicationProvider.getApplicationContext<Context>().resources.getQuantityString(R.plurals.trend_average_months, months, months)

    @Test
    fun monthlyChart_showsTheAverageByDefault_withTheMonthsItCovers() {
        showRangedChart(trackingStart = LocalDate.of(2024, 9, 1))

        // September to December 2024 of the six shown: 120 to 123.
        composeTestRule.onNodeWithText("€ 121.50").assertIsDisplayed()
        composeTestRule.onNodeWithText(averageLabel(4)).assertIsDisplayed()
    }

    @Test
    fun monthlyChart_tappingTheSelectedBarAgain_goesBackToTheAverage_acrossRangeChanges() {
        showRangedChart()
        bar("September 2024").performClick()
        bar("September 2024").performClick()

        composeTestRule.onNodeWithText("€ 120.50").assertIsDisplayed()
        composeTestRule.onNodeWithText("September 2024").assertDoesNotExist()

        // Still nothing selected on a range showing older months: 2024's 112 to 123.
        composeTestRule.onNodeWithText(string(R.string.bar_chart_range_1_year)).performClick()
        composeTestRule.onNodeWithText("€ 117.50").assertIsDisplayed()
        composeTestRule.onNodeWithText(averageLabel(12)).assertIsDisplayed()
    }

    // endregion

    // region AnnualBalanceCard

    @Test
    fun annualBalance_showsYearAndBalance_withDecimalsBelowAThousand() {
        composeTestRule.setThemedContent {
            AnnualBalanceCard(balanceYear = 2024, incomesSum = 900.0, expensesSum = 650.5, onPreviousYear = {}, onNextYear = {}, onToday = {})
        }

        composeTestRule.onNodeWithText("2024").assertIsDisplayed()
        composeTestRule.onNodeWithText(string(R.string.annual_balance)).assertIsDisplayed()
        composeTestRule.onNodeWithText("€ 249.50").assertIsDisplayed()
        composeTestRule.onNodeWithText("€ 900.00").assertIsDisplayed()
        composeTestRule.onNodeWithText("€ 650.50").assertIsDisplayed()
    }

    @Test
    fun annualBalance_largeSums_dropDecimals_andNegativeBalanceIsShownAbsolute() {
        composeTestRule.setThemedContent {
            AnnualBalanceCard(balanceYear = 2024, incomesSum = 12000.0, expensesSum = 13500.0, onPreviousYear = {}, onNextYear = {}, onToday = {})
        }

        composeTestRule.onNodeWithText("€ 12,000").assertIsDisplayed()
        composeTestRule.onNodeWithText("€ 13,500").assertIsDisplayed()
        composeTestRule.onNodeWithText("€ 1,500.00").assertIsDisplayed()
    }

    @Test
    fun annualBalance_navigationButtons_honourFlagsAndInvokeCallbacks() {
        composeTestRule.setThemedContent {
            AnnualBalanceCard(
                balanceYear = 2024, incomesSum = 1.0, expensesSum = 1.0,
                onPreviousYear = { events += "prev" }, onNextYear = { events += "next" }, onToday = { events += "today" },
                isPreviousYearEnabled = false, isNextYearEnabled = true,
            )
        }

        navButtons()[0].assertIsNotEnabled()
        navButtons()[1].assertIsEnabled().performClick()
        navButtons()[2].performClick()

        assertThat(events).containsExactly("next", "today").inOrder()
    }

    @Test
    fun annualBalance_nextYearDisabled() {
        composeTestRule.setThemedContent {
            AnnualBalanceCard(balanceYear = 2024, incomesSum = 1.0, expensesSum = 1.0, onPreviousYear = {}, onNextYear = {}, onToday = {}, isNextYearEnabled = false)
        }

        navButtons()[1].assertIsNotEnabled()
    }

    // endregion

    // region ExpensesCard

    @Test
    fun expensesCard_monthShown_showsTodayAndTheYear() {
        composeTestRule.setThemedContent {
            ExpensesCard(todaySum = 45.0, monthShown = true, thisMonthSum = 450.0, thisYearSum = 3350.0, today = today)
        }

        composeTestRule.onNodeWithText(string(R.string.expenses_today)).assertIsDisplayed()
        composeTestRule.onNodeWithText("29 May 2024").assertIsDisplayed()
        composeTestRule.onNodeWithText("€ 45.00").assertIsDisplayed()
        composeTestRule.onNodeWithText(string(R.string.this_year_next)).assertIsDisplayed()
        composeTestRule.onNodeWithText("2024").assertIsDisplayed()
        // The amount's own size picks the format, not today's.
        composeTestRule.onNodeWithText("€ 3,350").assertIsDisplayed()
    }

    @Test
    fun expensesCard_annualShown_showsTheMonth() {
        composeTestRule.setThemedContent {
            ExpensesCard(todaySum = 2000.0, monthShown = false, thisMonthSum = 450.0, thisYearSum = 3350.0, today = today)
        }

        composeTestRule.onNodeWithText("€ 2,000").assertIsDisplayed()
        composeTestRule.onNodeWithText(string(R.string.this_month)).assertIsDisplayed()
        composeTestRule.onNodeWithText("May 2024").assertIsDisplayed()
        composeTestRule.onNodeWithText("€ 450.00").assertIsDisplayed()
    }

    // endregion

    // region ExpensesByCategoryCard

    @Test
    fun byCategory_monthly_showsMonthAndYear_andSwitchesData() {
        composeTestRule.setThemedContent {
            ExpensesByCategoryCard(
                expenses = listOf(testExpense(date = today)), date = today, monthlyShown = true,
                onSwitchData = { events += "switch:$it" }, onPreviousDate = {}, onNextDate = {}, onToday = {},
            )
        }

        composeTestRule.onNodeWithText(string(R.string.expenses_by_category)).assertIsDisplayed()
        composeTestRule.onNodeWithText("May 2024").assertIsDisplayed()
        composeTestRule.onNodeWithText(string(R.string.annual)).performClick()
        composeTestRule.onNodeWithText(string(R.string.monthly)).performClick()

        assertThat(events).containsExactly("switch:false", "switch:true").inOrder()
    }

    @Test
    fun byCategory_annual_showsOnlyTheYear_andNavigates() {
        composeTestRule.setThemedContent {
            ExpensesByCategoryCard(
                expenses = emptyList(), date = today, monthlyShown = false,
                onSwitchData = {}, onPreviousDate = { events += "prev" }, onNextDate = { events += "next" }, onToday = { events += "today" },
                isNextDateEnabled = false,
            )
        }

        composeTestRule.onNodeWithText("2024").assertIsDisplayed()
        composeTestRule.onNodeWithText("May 2024").assertDoesNotExist()
        navButtons()[0].performClick()
        navButtons()[1].assertIsNotEnabled()
        navButtons()[2].performClick()

        assertThat(events).containsExactly("prev", "today").inOrder()
    }

    // endregion
}
