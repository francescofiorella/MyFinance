package com.frafio.myfinance.features.expenses

import androidx.annotation.StringRes
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.frafio.myfinance.core.components.ScrollRequest
import com.frafio.myfinance.core.data.enums.db.FinanceCode
import com.frafio.myfinance.core.data.enums.db.FirestoreEnums
import com.frafio.myfinance.core.data.manager.BaseSyncManager.Companion.DEFAULT_LIMIT_EXPENSES
import com.frafio.myfinance.core.data.model.CustomIcon
import com.frafio.myfinance.core.data.model.Expense
import com.frafio.myfinance.core.data.model.ExpenseCategories
import com.frafio.myfinance.core.data.repository.ExpensesLocalRepository
import com.frafio.myfinance.core.data.repository.ExpensesRepository
import com.frafio.myfinance.core.data.repository.LoadingRepository
import com.frafio.myfinance.core.data.repository.PendingExpensesFilter
import com.frafio.myfinance.core.data.repository.UserPreferencesRepository
import com.frafio.myfinance.core.utils.addTotalsToExpenses
import com.frafio.myfinance.core.utils.addTotalsToExpensesWithoutToday
import com.frafio.myfinance.core.utils.dateToUTCTimestamp
import com.frafio.myfinance.features.labels.sortLabels
import dagger.hilt.android.lifecycle.HiltViewModel
import com.frafio.myfinance.core.di.Dispatcher
import com.frafio.myfinance.core.di.MyFinanceDispatchers.Default
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

sealed class ExpensesUiEvent {
    data class ShowSnackBar(
        @StringRes val messageRes: Int,
        val actionText: String? = null,
        val actionFun: () -> Unit = {},
        val dismissFun: () -> Unit = {}
    ) : ExpensesUiEvent()
    data class ExpenseDeleted(val expense: Expense) : ExpensesUiEvent()
}

@HiltViewModel
class ExpensesViewModel @Inject constructor(
    private val expensesRepository: ExpensesRepository,
    private val expensesLocalRepository: ExpensesLocalRepository,
    userPreferencesRepository: UserPreferencesRepository,
    private val loadingRepository: LoadingRepository,
    private val pendingExpensesFilter: PendingExpensesFilter,
    @Dispatcher(Default) private val defaultDispatcher: CoroutineDispatcher
) : ViewModel() {

    val searchQueryState = TextFieldState()

    private val _selectedCategories = MutableStateFlow<List<Int>>(emptyList())
    val selectedCategories = _selectedCategories.asStateFlow()

    private val _selectedLabels = MutableStateFlow<List<String>>(emptyList())
    val selectedLabels = _selectedLabels.asStateFlow()

    private val _dateRange = MutableStateFlow<Pair<LocalDate, LocalDate>?>(null)
    val dateRange = _dateRange.asStateFlow()

    private val _limit = MutableStateFlow(DEFAULT_LIMIT_EXPENSES)

    // Kept until the list is shown, then consumed: coming back to the screen must not scroll again.
    private val _scrollRequests = Channel<ScrollRequest?>(Channel.CONFLATED)
    val scrollRequests: Flow<ScrollRequest?> = _scrollRequests.receiveAsFlow()

    /** Only the first time the list is shown: coming back to the screen must keep its position. */
    var opensOnToday = true
        private set

    private val _editingExpense = MutableStateFlow<Expense?>(null)
    val editingExpense = _editingExpense.asStateFlow()

    private val _uiEvents = MutableSharedFlow<ExpensesUiEvent>()
    val uiEvents: SharedFlow<ExpensesUiEvent> = _uiEvents.asSharedFlow()

    /** In the order of the labels page; empty until loaded. */
    val labels: StateFlow<List<String>> = combine(
        userPreferencesRepository.userPreferencesFlow.map { it.labels }.distinctUntilChanged(),
        expensesLocalRepository.getLabelled(),
        ::sortLabels
    )
        .flowOn(defaultDispatcher)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val labelIcons: StateFlow<Map<String, CustomIcon>> = userPreferencesRepository.userPreferencesFlow
        .map { it.labelIcons }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), userPreferencesRepository.userPreferencesFlow.value.labelIcons)

    val isExpensesEmpty: StateFlow<Boolean?> = combine(
        expensesLocalRepository.getCount(),
        loadingRepository.isFirstSync
    ) { count, isFirstSync ->
        val isEmpty = count == 0
        if (isFirstSync && isEmpty) null else isEmpty
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = if (loadingRepository.isFirstSync.value) null else false
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    private val allFilteredExpenses: Flow<Pair<FilterParams, List<Expense>>> = combine(
        snapshotFlow { searchQueryState.text.toString() },
        _selectedCategories,
        _selectedLabels,
        _dateRange
    ) { query, categories, labels, dateRange ->
        FilterParams(query.trim(), categories, labels, dateRange)
    }.flatMapLatest { params ->
        val effectiveCategories = params.categories.ifEmpty { ExpenseCategories.ids }

        val flow = if (params.dateRange == null) {
            expensesLocalRepository.getWithFilter(params.query, effectiveCategories)
        } else {
            expensesLocalRepository.getWithFilterDate(
                params.query,
                effectiveCategories,
                dateToUTCTimestamp(params.dateRange.first),
                dateToUTCTimestamp(params.dateRange.second.plusDays(1))
            )
        }

        val labelled = if (params.labels.isEmpty()) {
            flow
        } else {
            flow.map { list ->
                list.filter { expense ->
                    expense.labels.any { it in params.labels }
                }
            }
        }
        labelled.map { list -> params to list }
    }

    val expenses: StateFlow<List<Expense>> = allFilteredExpenses
        .combine(_limit) { [params, list], limit ->
            params to list.take(limit.toInt())
        }.map { [params, limitedList] ->
            if (params.isEmpty) {
                addTotalsToExpenses(limitedList)
            } else {
                addTotalsToExpensesWithoutToday(limitedList)
            }
        }.flowOn(defaultDispatcher)
        .distinctUntilChanged()
        // Stops with the screen, so that a row saved in the add screen arrives, and animates, after coming back.
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), emptyList())

    val totalFilteredExpenses: StateFlow<Double> = allFilteredExpenses
        .map { [_, list] -> list.sumOf { it.price } }
        .flowOn(defaultDispatcher)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val itemMetadata: StateFlow<Map<Int, Pair<Int, Int>>> = expenses
        .map { list ->
            val result = mutableMapOf<Int, Pair<Int, Int>>()
            var start = 0
            while (start < list.size) {
                val expense = list[start]
                if (expense.category == FirestoreEnums.CATEGORIES.TOTAL.value ||
                    expense.category == FirestoreEnums.CATEGORIES.JOLLY.value
                ) {
                    result[start] = Pair(0, 1)
                    start++
                } else {
                    val date = expense.getLocalDate()
                    var end = start
                    while (end < list.size &&
                        list[end].category != FirestoreEnums.CATEGORIES.TOTAL.value &&
                        list[end].category != FirestoreEnums.CATEGORIES.JOLLY.value &&
                        list[end].getLocalDate() == date
                    ) {
                        end++
                    }
                    val count = end - start
                    for (i in 0 until count) {
                        result[start + i] = Pair(i, count)
                    }
                    start = end
                }
            }
            result
        }
        .flowOn(defaultDispatcher)
        // A longer timeout would keep [expenses] running too.
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), emptyMap())

    init {
        viewModelScope.launch {
            pendingExpensesFilter.categories.filterNotNull().collect { categories ->
                showOnly(categories = categories, dateRange = pendingExpensesFilter.dateRange.value)
                pendingExpensesFilter.clear()
            }
        }
        viewModelScope.launch {
            pendingExpensesFilter.labels.filterNotNull().collect { labels ->
                showOnly(labels = labels)
                pendingExpensesFilter.clear()
            }
        }
    }

    // Replaces every filter, so the list shows exactly the requested categories or labels, within any requested days.
    private fun showOnly(
        categories: List<Int> = emptyList(),
        labels: List<String> = emptyList(),
        dateRange: Pair<LocalDate, LocalDate>? = null
    ) {
        searchQueryState.clearText()
        _selectedLabels.value = labels
        _dateRange.value = dateRange
        _selectedCategories.value = categories
        _limit.value = DEFAULT_LIMIT_EXPENSES
    }

    fun onCategoryFilterChanged(categoryId: Int) {
        val current = _selectedCategories.value.toMutableList()
        if (current.contains(categoryId)) {
            current.remove(categoryId)
        } else {
            current.add(categoryId)
        }
        _selectedCategories.value = current
    }

    fun onLabelFilterChanged(label: String, active: Boolean) {
        val current = _selectedLabels.value.toMutableList()
        if (active) {
            if (!current.contains(label)) {
                current.add(label)
            }
        } else {
            current.remove(label)
        }
        _selectedLabels.value = current
    }

    fun onDateFilterChanged(dateRange: Pair<LocalDate, LocalDate>?) {
        _dateRange.value = dateRange
    }

    fun loadMore() {
        _limit.value += DEFAULT_LIMIT_EXPENSES
    }

    /** Null asks for the top of the list. */
    fun scrollTo(request: ScrollRequest?) {
        _scrollRequests.trySend(request)
    }

    fun onListOpened() {
        opensOnToday = false
    }

    fun setEditingExpense(expense: Expense?) {
        _editingExpense.value = expense
    }

    fun deleteExpense(expense: Expense) {
        viewModelScope.launch {
            try {
                loadingRepository.startLoading()
                val response = expensesRepository.deleteExpense(expense)
                if (response.code == FinanceCode.EXPENSE_DELETE_SUCCESS.code) {
                    _uiEvents.emit(ExpensesUiEvent.ExpenseDeleted(expense))
                } else {
                    _uiEvents.emit(ExpensesUiEvent.ShowSnackBar(response.messageRes))
                }
            } finally {
                loadingRepository.stopLoading()
            }
        }
    }

    fun updateCategory(expense: Expense, newCategory: Int) {
        viewModelScope.launch {
            try {
                loadingRepository.startLoading()
                val updated = expense.copy(
                    timestamp = dateToUTCTimestamp(expense.year, expense.month, expense.day),
                    category = newCategory
                )
                val response = expensesRepository.editExpense(updated)
                if (response.code == FinanceCode.EXPENSE_EDIT_FAILURE.code) {
                    _uiEvents.emit(ExpensesUiEvent.ShowSnackBar(response.messageRes))
                } else {
                    if (_editingExpense.value?.id == expense.id) {
                        _editingExpense.value = updated
                    }
                }
            } finally {
                loadingRepository.stopLoading()
            }
        }
    }

    fun addLabelToExpense(expense: Expense, label: String) {
        val trimmedLabel = label.trim()
        if (trimmedLabel.isEmpty() || expense.labels.contains(trimmedLabel)) return
        viewModelScope.launch {
            try {
                loadingRepository.startLoading()
                val response = expensesRepository.updateExpenseLabels(expense.id, trimmedLabel, true)
                if (response.code == FinanceCode.EXPENSE_EDIT_FAILURE.code) {
                    _uiEvents.emit(ExpensesUiEvent.ShowSnackBar(response.messageRes))
                } else {
                    if (_editingExpense.value?.id == expense.id) {
                        val latestExpense = expensesLocalRepository.getById(expense.id)
                        if (latestExpense != null) {
                            _editingExpense.value = latestExpense
                        }
                    }
                }
            } finally {
                loadingRepository.stopLoading()
            }
        }
    }

    fun removeLabelFromExpense(expense: Expense, label: String) {
        viewModelScope.launch {
            try {
                loadingRepository.startLoading()
                val response = expensesRepository.updateExpenseLabels(expense.id, label, false)
                if (response.code == FinanceCode.EXPENSE_EDIT_FAILURE.code) {
                    _uiEvents.emit(ExpensesUiEvent.ShowSnackBar(response.messageRes))
                } else {
                    if (_editingExpense.value?.id == expense.id) {
                        val latestExpense = expensesLocalRepository.getById(expense.id)
                        if (latestExpense != null) {
                            _editingExpense.value = latestExpense
                        }
                    }
                }
            } finally {
                loadingRepository.stopLoading()
            }
        }
    }

    fun undoDeleteExpense(expense: Expense) {
        viewModelScope.launch {
            try {
                loadingRepository.startLoading()
                val response = expensesRepository.editExpense(expense)
                if (response.code != FinanceCode.EXPENSE_EDIT_SUCCESS.code) {
                    _uiEvents.emit(ExpensesUiEvent.ShowSnackBar(response.messageRes))
                }
            } finally {
                loadingRepository.stopLoading()
            }
        }
    }
}

private data class FilterParams(
    val query: String,
    val categories: List<Int>,
    val labels: List<String>,
    val dateRange: Pair<LocalDate, LocalDate>?
) {
    val isEmpty: Boolean
        get() = query.isEmpty() && categories.isEmpty() && labels.isEmpty() && dateRange == null
}
