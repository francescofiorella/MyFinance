package com.frafio.myfinance.features.categories

import com.frafio.myfinance.core.data.enums.db.FirestoreEnums.CATEGORIES
import com.frafio.myfinance.core.data.model.SpendingChange
import com.frafio.myfinance.testing.data.testExpense
import com.frafio.myfinance.testing.repository.TestExpensesLocalRepository
import com.frafio.myfinance.testing.util.MainDispatcherRule
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** The clock is fixed in June, mid-year, so the running year has months still to come. */
class CategoriesViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val expensesLocalRepository = TestExpensesLocalRepository()
    private lateinit var viewModel: CategoriesViewModel

    private val clock = Clock.fixed(Instant.parse("2024-06-15T12:00:00Z"), ZoneOffset.UTC)
    private val thisMonth: LocalDate = LocalDate.of(2024, 6, 1)
    private val thisYear: Int = thisMonth.year
    private val housing = CATEGORIES.HOUSING.value
    private val dining = CATEGORIES.DINING.value

    @Before
    fun setup() {
        viewModel = CategoriesViewModel(expensesLocalRepository, UnconfinedTestDispatcher(), clock)
    }

    @Test
    fun initialState_isTheCurrentMonth_withNothingLoaded() {
        val state = viewModel.uiState.value

        assertThat(state.month).isEqualTo(thisMonth)
        assertThat(state.spending).isEmpty()
        assertThat(state.isPreviousEnabled).isFalse()
        assertThat(state.isNextEnabled).isFalse()
    }

    @Test
    fun uiState_sumsTheSelectedMonth_andComparesWithTheOneBefore() = runTest {
        collectState()

        expensesLocalRepository.sendExpenses(
            testExpense(name = "Rent", price = 600.0, date = thisMonth, category = housing),
            testExpense(name = "Rent", price = 500.0, date = thisMonth.minusMonths(1), category = housing),
            testExpense(name = "Pizza", price = 40.0, date = thisMonth.plusDays(1), category = dining),
            testExpense(name = "Old", price = 999.0, date = thisMonth.minusMonths(2), category = dining),
        )

        val state = viewModel.uiState.value
        assertThat(state.total).isEqualTo(640.0)
        assertThat(state.spending.first().category.id).isEqualTo(housing)
        assertThat(state.spending.first().change).isEqualTo(SpendingChange.Percent(0.2))
        assertThat(state.spending[1].category.id).isEqualTo(dining)
        assertThat(state.spending[1].change).isEqualTo(SpendingChange.New)
    }

    @Test
    fun previous_isEnabledUntilTheEarliestExpenseMonth_andNextUntilTheCurrentMonth() = runTest {
        collectState()
        expensesLocalRepository.sendExpenses(testExpense(date = thisMonth.minusMonths(2)))

        assertThat(viewModel.uiState.value.isPreviousEnabled).isTrue()
        assertThat(viewModel.uiState.value.isNextEnabled).isFalse()

        viewModel.previous()
        viewModel.previous()

        assertThat(viewModel.uiState.value.month).isEqualTo(thisMonth.minusMonths(2))
        assertThat(viewModel.uiState.value.isPreviousEnabled).isFalse()
        assertThat(viewModel.uiState.value.isNextEnabled).isTrue()
    }

    @Test
    fun next_neverGoesPastTheCurrentMonth_andGoToCurrentReturns() = runTest {
        collectState()
        expensesLocalRepository.sendExpenses(emptyList())

        viewModel.next()
        assertThat(viewModel.uiState.value.month).isEqualTo(thisMonth)

        viewModel.previous()
        viewModel.previous()
        viewModel.next()
        assertThat(viewModel.uiState.value.month).isEqualTo(thisMonth.minusMonths(1))

        viewModel.goToCurrent()
        assertThat(viewModel.uiState.value.month).isEqualTo(thisMonth)
    }

    @Test
    fun annual_sumsTheYearSoFar_andComparesWithTheSameMonthsOfTheYearBefore() = runTest {
        collectState()
        viewModel.setMonthShown(false)

        expensesLocalRepository.sendExpenses(
            testExpense(name = "Rent", price = 600.0, date = thisMonth.withMonth(1), category = housing),
            testExpense(name = "Rent2", price = 600.0, date = thisMonth, category = housing),
            testExpense(name = "Rent", price = 1000.0, date = thisMonth.minusYears(1), category = housing),
            testExpense(name = "Pizza", price = 40.0, date = thisMonth, category = dining),
            testExpense(name = "Old", price = 999.0, date = thisMonth.minusYears(2), category = dining),
        )

        val state = viewModel.uiState.value
        assertThat(state.monthShown).isFalse()
        assertThat(state.year).isEqualTo(thisYear)
        assertThat(state.total).isEqualTo(1240.0)
        assertThat(state.spending.first().category.id).isEqualTo(housing)
        assertThat(state.spending.first().change).isEqualTo(SpendingChange.Percent(0.2))
        assertThat(state.spending[1].change).isEqualTo(SpendingChange.New)
    }

    @Test
    fun annual_whileTheYearRuns_leavesTheRestOfLastYearOutOfTheComparison() = runTest {
        collectState()
        viewModel.setMonthShown(false)

        expensesLocalRepository.sendExpenses(
            testExpense(name = "Rent", price = 600.0, date = thisMonth, category = housing),
            testExpense(name = "Rent", price = 500.0, date = thisMonth.minusYears(1), category = housing),
            testExpense(name = "Later", price = 999.0, date = thisMonth.minusYears(1).plusMonths(1), category = housing),
        )

        assertThat(viewModel.uiState.value.spending.first().change).isEqualTo(SpendingChange.Percent(0.2))
    }

    @Test
    fun annual_pastYears_compareWholeYears() = runTest {
        collectState()
        viewModel.setMonthShown(false)

        expensesLocalRepository.sendExpenses(
            testExpense(name = "Rent", price = 600.0, date = LocalDate.of(thisYear - 1, 12, 1), category = housing),
            testExpense(name = "Rent", price = 500.0, date = LocalDate.of(thisYear - 2, 12, 1), category = housing),
        )
        viewModel.previous()

        val state = viewModel.uiState.value
        assertThat(state.year).isEqualTo(thisYear - 1)
        assertThat(state.total).isEqualTo(600.0)
        assertThat(state.spending.first().change).isEqualTo(SpendingChange.Percent(0.2))
    }

    @Test
    fun annual_previousIsEnabledUntilTheEarliestExpenseYear_andNextUntilTheCurrentYear() = runTest {
        collectState()
        viewModel.setMonthShown(false)
        expensesLocalRepository.sendExpenses(testExpense(date = thisMonth.minusYears(2)))

        assertThat(viewModel.uiState.value.isPreviousEnabled).isTrue()
        assertThat(viewModel.uiState.value.isNextEnabled).isFalse()

        viewModel.previous()
        viewModel.previous()
        assertThat(viewModel.uiState.value.year).isEqualTo(thisYear - 2)
        assertThat(viewModel.uiState.value.isPreviousEnabled).isFalse()
        assertThat(viewModel.uiState.value.isNextEnabled).isTrue()

        viewModel.next()
        assertThat(viewModel.uiState.value.year).isEqualTo(thisYear - 1)
        viewModel.goToCurrent()
        viewModel.next()
        assertThat(viewModel.uiState.value.year).isEqualTo(thisYear)
    }

    @Test
    fun switchingMode_returnsWhereEachModeWas() = runTest {
        collectState()
        expensesLocalRepository.sendExpenses(emptyList())

        viewModel.previous()
        viewModel.setMonthShown(false)
        viewModel.previous()
        assertThat(viewModel.uiState.value.year).isEqualTo(thisYear - 1)

        viewModel.setMonthShown(true)
        assertThat(viewModel.uiState.value.monthShown).isTrue()
        assertThat(viewModel.uiState.value.month).isEqualTo(thisMonth.minusMonths(1))

        viewModel.setMonthShown(false)
        assertThat(viewModel.uiState.value.year).isEqualTo(thisYear - 1)
    }

    @Test
    fun noExpenses_disablesPrevious_andListsEveryCategoryAtZero() = runTest {
        collectState()
        expensesLocalRepository.sendExpenses(emptyList())

        val state = viewModel.uiState.value
        assertThat(state.isPreviousEnabled).isFalse()
        assertThat(state.total).isEqualTo(0.0)
        assertThat(state.spending.map { it.change }.distinct()).containsExactly(SpendingChange.None)
    }

    private fun TestScope.collectState() {
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }
    }
}
