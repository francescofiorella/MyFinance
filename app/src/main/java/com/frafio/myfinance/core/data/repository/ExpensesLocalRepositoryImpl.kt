package com.frafio.myfinance.core.data.repository

import com.frafio.myfinance.core.data.dao.ExpenseDao
import com.frafio.myfinance.core.data.model.CategorySum
import com.frafio.myfinance.core.data.model.DatePoint
import com.frafio.myfinance.core.data.model.Expense
import com.frafio.myfinance.core.data.model.MonthlyTotal
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ExpensesLocalRepositoryImpl @Inject constructor(
    private val expenseDao: ExpenseDao
) : ExpensesLocalRepository {

    override fun getWithFilter(name: String, categories: List<Int>): Flow<List<Expense>> =
        expenseDao.getWithFilter(name.escapeForLike(), categories)

    override fun getWithFilterDate(name: String, categories: List<Int>, firstTimestamp: Long, lastTimestamp: Long): Flow<List<Expense>> =
        expenseDao.getWithFilterDate(name.escapeForLike(), categories, firstTimestamp, lastTimestamp)

    override fun getCount(): Flow<Int> = expenseDao.getCount()

    override fun getPriceSumFromDay(year: Int, month: Int, day: Int): Flow<Double?> =
        expenseDao.getPriceSumOfDay(year, month, day)

    override fun getPriceSumFromMonth(year: Int, month: Int): Flow<Double?> =
        expenseDao.getPriceSumOfMonth(year, month)

    override fun getPriceSumFromYear(year: Int): Flow<Double?> =
        expenseDao.getPriceSumOfYear(year)

    override fun getCategorySumsOfMonth(year: Int, month: Int): Flow<List<CategorySum>> =
        expenseDao.getCategorySumsOfMonth(year, month)

    override fun getCategorySumsBetween(startYear: Int, startMonth: Int, endYear: Int, endMonth: Int): Flow<List<CategorySum>> =
        expenseDao.getCategorySumsBetween(startYear, startMonth, endYear, endMonth)

    override fun getPriceSumAfterAndBefore(
        startYear: Int,
        startMonth: Int,
        endYear: Int,
        endMonth: Int
    ): Flow<List<MonthlyTotal>> =
        expenseDao.getPriceSumAfterAndBefore(startYear, startMonth, endYear, endMonth)

    override fun getEarliestYearMonth(): Flow<DatePoint?> = expenseDao.getEarliestYearMonth()

    override fun getExpensesOfMonth(year: Int, month: Int): Flow<List<Expense>> =
        expenseDao.getExpensesOfMonth(year, month)

    override fun getExpensesOfYear(year: Int): Flow<List<Expense>> =
        expenseDao.getExpensesOfYear(year)

    override fun getExpensesOfCategory(category: Int, startYear: Int, startMonth: Int, endYear: Int, endMonth: Int): Flow<List<Expense>> =
        expenseDao.getExpensesOfCategory(category, startYear, startMonth, endYear, endMonth)

    override fun getLabelled(): Flow<List<Expense>> = expenseDao.getLabelled()

    override fun getAllSync(): List<Expense> = expenseDao.getAllSync()

    override suspend fun getById(id: String): Expense? = expenseDao.getById(id)

    override fun deleteAll() = expenseDao.deleteAll()
}

// The DAO queries declare ESCAPE '\', so a search term is matched literally rather than as a LIKE pattern.
internal fun String.escapeForLike(): String =
    replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")