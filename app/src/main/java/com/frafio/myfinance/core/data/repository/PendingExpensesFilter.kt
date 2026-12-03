package com.frafio.myfinance.core.data.repository

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * A category or label filter requested from another screen, waiting for the Expenses tab to apply it.
 * It holds the value until [clear], so the tab picks it up whether or not its ViewModel exists yet;
 * a new request replaces the pending one.
 */
@Singleton
class PendingExpensesFilter @Inject constructor() {
    private val _categories = MutableStateFlow<List<Int>?>(null)
    val categories: StateFlow<List<Int>?> = _categories.asStateFlow()

    private val _labels = MutableStateFlow<List<String>?>(null)
    val labels: StateFlow<List<String>?> = _labels.asStateFlow()

    private val _dateRange = MutableStateFlow<Pair<LocalDate, LocalDate>?>(null)

    /** The days (both included) to show with the requested [categories], if any. */
    val dateRange: StateFlow<Pair<LocalDate, LocalDate>?> = _dateRange.asStateFlow()

    fun request(categoryId: Int, dateRange: Pair<LocalDate, LocalDate>? = null) {
        _labels.value = null
        // Set before the categories, so it is there when they are picked up.
        _dateRange.value = dateRange
        _categories.value = listOf(categoryId)
    }

    fun requestLabel(label: String) {
        _categories.value = null
        _dateRange.value = null
        _labels.value = listOf(label)
    }

    fun clear() {
        _categories.value = null
        _labels.value = null
        _dateRange.value = null
    }
}
