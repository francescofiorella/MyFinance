package com.frafio.myfinance.features.categories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.frafio.myfinance.core.data.repository.ExpensesLocalRepository
import com.frafio.myfinance.core.di.Dispatcher
import com.frafio.myfinance.core.di.MyFinanceDispatchers.Default
import com.frafio.myfinance.core.utils.lastMonthOfYear
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

data class CategoriesUiState(
    /** The first day of the selected month. */
    val month: LocalDate,
    /** The selected year, shown when [monthShown] is false. */
    val year: Int = month.year,
    val monthShown: Boolean = true,
    /** Empty until the period's data has loaded. */
    val spending: List<CategorySpending> = emptyList(),
    val isPreviousEnabled: Boolean = false,
    val isNextEnabled: Boolean = false
) {
    val total: Double get() = spending.sumOf { it.total }
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CategoriesViewModel @Inject constructor(
    private val expensesLocalRepository: ExpensesLocalRepository,
    @Dispatcher(Default) private val defaultDispatcher: CoroutineDispatcher,
    clock: Clock
) : ViewModel() {

    private data class Period(val monthShown: Boolean, val month: LocalDate, val year: Int)

    private val currentMonth: LocalDate = LocalDate.now(clock).withDayOfMonth(1)

    private val monthShown = MutableStateFlow(true)

    // Kept apart, so switching mode returns to where each one was.
    private val selectedMonth = MutableStateFlow(currentMonth)
    private val selectedYear = MutableStateFlow(currentMonth.year)

    private val earliestMonth = expensesLocalRepository.getEarliestYearMonth()
        .map { it?.let { point -> LocalDate.of(point.year, point.month, 1) } }

    private val spending = combine(monthShown, selectedMonth, selectedYear, ::Period).flatMapLatest { period ->
        combine(currentSums(period), previousSums(period)) { current, before ->
            period to buildCategorySpending(current, before)
        }
    }

    val uiState: StateFlow<CategoriesUiState> = combine(spending, earliestMonth) { (period, spending), earliest ->
        CategoriesUiState(
            month = period.month,
            year = period.year,
            monthShown = period.monthShown,
            spending = spending,
            isPreviousEnabled = earliest != null &&
                if (period.monthShown) period.month.isAfter(earliest) else period.year > earliest.year,
            isNextEnabled = if (period.monthShown) period.month.isBefore(currentMonth) else period.year < currentMonth.year
        )
    }
        .flowOn(defaultDispatcher)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CategoriesUiState(month = currentMonth))

    private fun currentSums(period: Period) = if (period.monthShown) {
        expensesLocalRepository.getCategorySumsOfMonth(period.month.year, period.month.monthValue)
    } else {
        val end = yearEnd(period.year)
        expensesLocalRepository.getCategorySumsBetween(period.year, 1, end.year, end.monthValue)
    }

    // The month before, or the same months of the year before.
    private fun previousSums(period: Period) = if (period.monthShown) {
        val previous = period.month.minusMonths(1)
        expensesLocalRepository.getCategorySumsOfMonth(previous.year, previous.monthValue)
    } else {
        val end = yearEnd(period.year).minusYears(1)
        expensesLocalRepository.getCategorySumsBetween(period.year - 1, 1, end.year, end.monthValue)
    }

    // The exclusive end of the year's months that can have data.
    private fun yearEnd(year: Int): LocalDate = lastMonthOfYear(year, currentMonth).plusMonths(1)

    fun setMonthShown(shown: Boolean) {
        monthShown.value = shown
    }

    fun previous() {
        if (monthShown.value) selectedMonth.update { it.minusMonths(1) } else selectedYear.update { it - 1 }
    }

    fun next() {
        if (monthShown.value) {
            selectedMonth.update { minOf(it.plusMonths(1), currentMonth) }
        } else {
            selectedYear.update { minOf(it + 1, currentMonth.year) }
        }
    }

    fun goToCurrent() {
        if (monthShown.value) selectedMonth.value = currentMonth else selectedYear.value = currentMonth.year
    }
}
