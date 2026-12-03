package com.frafio.myfinance.features.categorydetail

import com.frafio.myfinance.core.data.model.Expense
import com.frafio.myfinance.core.data.model.MonthlyTotal
import com.frafio.myfinance.core.data.model.SpendingChange
import com.frafio.myfinance.core.data.model.spendingChange
import com.frafio.myfinance.core.utils.expenseNameKey
import com.frafio.myfinance.core.utils.fillMonthlyGaps
import com.frafio.myfinance.core.utils.trackedMonths
import java.time.LocalDate

/** Months covered by a category's monthly average and trend stats, ending with the selected month. */
const val TREND_MONTHS = 12
const val TOP_EXPENSES_COUNT = 5
const val FREQUENT_EXPENSES_COUNT = 3

data class FrequentExpense(
    val name: String,
    val count: Int,
    val total: Double
)

data class LabelSpending(
    val label: String,
    val total: Double
)

data class CategoryDetailStats(
    /** What was spent in the period: the month, or the year up to its last month. */
    val total: Double,
    /** Against the month before, or the same months of the year before. */
    val change: SpendingChange,
    /** The monthly average over [averageMonths] months. */
    val average: Double,
    val averageMonths: Int,
    /** Monthly only: the year's spending up to the month. */
    val yearToDate: Double?,
    /** Annual only: the year's highest month, null when nothing was spent. */
    val peakMonth: MonthlyTotal?,
    /** Fraction of everything spent in the period, from 0 to 1. */
    val share: Double,
    /** [TREND_MONTHS] entries, oldest first; the trend chart loads its own, longer run of months. */
    val trend: List<MonthlyTotal>,
    val topExpenses: List<Expense>,
    val frequent: List<FrequentExpense>,
    val labels: List<LabelSpending>
)

/**
 * Statistics for one category in a month.
 *
 * @param month the selected month; any day of it.
 * @param windowExpenses the category's expenses in the [TREND_MONTHS] months ending with [month], newest first.
 * @param monthTotalAll everything spent in [month] across all categories.
 */
fun buildCategoryDetail(month: LocalDate, windowExpenses: List<Expense>, monthTotalAll: Double): CategoryDetailStats {
    val trend = monthlyTotals(windowExpenses, lastMonth = month, count = TREND_MONTHS)
    val monthTotal = trend.last().value
    val previousTotal = trend[trend.size - 2].value
    val monthExpenses = windowExpenses.filter { it.year == month.year && it.month == month.monthValue }

    return CategoryDetailStats(
        total = monthTotal,
        change = spendingChange(monthTotal, previousTotal),
        average = trend.sumOf { it.value } / TREND_MONTHS,
        averageMonths = TREND_MONTHS,
        yearToDate = trend.filter { it.year == month.year }.sumOf { it.value },
        peakMonth = null,
        share = if (monthTotalAll > 0.0) monthTotal / monthTotalAll else 0.0,
        trend = trend,
        topExpenses = monthExpenses.sortedByDescending { it.price }.take(TOP_EXPENSES_COUNT),
        frequent = frequentExpenses(monthExpenses),
        labels = labelSpending(monthExpenses)
    )
}

/**
 * Statistics for one category in a year, from January to [lastMonth].
 *
 * @param lastMonth the year's last month with data: December, or the current month while the year runs.
 * @param expenses the category's expenses from January of the year before to [lastMonth], newest first.
 * @param yearTotalAll everything spent in the same months across all categories.
 * @param trackingStart the first month with data of any category; the average leaves out the months before it.
 */
fun buildAnnualCategoryDetail(
    lastMonth: LocalDate,
    expenses: List<Expense>,
    yearTotalAll: Double,
    trackingStart: LocalDate
): CategoryDetailStats {
    val year = lastMonth.year
    val months = monthlyTotals(expenses, lastMonth = lastMonth, count = lastMonth.monthValue)
    val yearExpenses = expenses.filter { it.year == year && it.month <= lastMonth.monthValue }
    val total = months.sumOf { it.value }
    // The same months of the year before.
    val previousTotal = expenses.filter { it.year == year - 1 && it.month <= lastMonth.monthValue }.sumOf { it.price }
    val averageMonths = trackedMonths(maxOf(LocalDate.of(year, 1, 1), trackingStart), lastMonth)

    return CategoryDetailStats(
        total = total,
        change = spendingChange(total, previousTotal),
        average = total / averageMonths,
        averageMonths = averageMonths,
        yearToDate = null,
        peakMonth = months.maxBy { it.value }.takeIf { it.value > 0.0 },
        share = if (yearTotalAll > 0.0) total / yearTotalAll else 0.0,
        trend = monthlyTotals(expenses, lastMonth = lastMonth, count = TREND_MONTHS),
        topExpenses = yearExpenses.sortedByDescending { it.price }.take(TOP_EXPENSES_COUNT),
        frequent = frequentExpenses(yearExpenses),
        labels = labelSpending(yearExpenses)
    )
}

/** What [expenses] add up to in each of the [count] months ending with [lastMonth], oldest first; months without any are zero. */
internal fun monthlyTotals(expenses: List<Expense>, lastMonth: LocalDate, count: Int): List<MonthlyTotal> {
    val monthlySums = expenses
        .groupBy { it.year to it.month }
        .map { (yearMonth, monthExpenses) -> MonthlyTotal(monthExpenses.sumOf { it.price }, yearMonth.first, yearMonth.second) }
    return fillMonthlyGaps(monthlySums, lastMonth = lastMonth, count = count)
}

/**
 * Names used at least twice, matched ignoring case and surrounding spaces; most used first, then highest total.
 * Each keeps the spelling of its most recent expense, as [expenses] is newest first.
 */
internal fun frequentExpenses(expenses: List<Expense>): List<FrequentExpense> =
    expenses
        .filter { it.name.isNotBlank() }
        .groupBy { expenseNameKey(it.name) }
        .values
        .filter { it.size >= 2 }
        .map { group -> FrequentExpense(group.first().name.trim(), group.size, group.sumOf { it.price }) }
        .sortedWith(compareByDescending<FrequentExpense> { it.count }.thenByDescending { it.total })
        .take(FREQUENT_EXPENSES_COUNT)

/** Spending per label, highest first; an expense with several labels counts toward each of them. */
internal fun labelSpending(expenses: List<Expense>): List<LabelSpending> =
    expenses
        .flatMap { expense -> expense.labels.distinct().map { label -> label to expense.price } }
        .groupBy({ it.first }, { it.second })
        .map { (label, prices) -> LabelSpending(label, prices.sum()) }
        .sortedByDescending { it.total }
