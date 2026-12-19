package com.frafio.myfinance.features.budget

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.frafio.myfinance.core.components.ScrollRequest
import com.frafio.myfinance.core.data.enums.db.FinanceCode
import com.frafio.myfinance.core.data.enums.db.FirestoreEnums
import com.frafio.myfinance.core.data.manager.BaseSyncManager.Companion.DEFAULT_LIMIT_INCOMES
import com.frafio.myfinance.core.data.model.Income
import com.frafio.myfinance.core.data.repository.ExpensesRepository
import com.frafio.myfinance.core.data.repository.IncomeRepository
import com.frafio.myfinance.core.data.repository.IncomesLocalRepository
import com.frafio.myfinance.core.data.repository.LoadingRepository
import com.frafio.myfinance.core.data.repository.UserPreferencesRepository
import com.frafio.myfinance.core.utils.addTotalsToIncomes
import dagger.hilt.android.lifecycle.HiltViewModel
import com.frafio.myfinance.core.di.Dispatcher
import com.frafio.myfinance.core.di.MyFinanceDispatchers.Default
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class BudgetUiEvent {

    data class ShowSnackBar(
        @StringRes val messageRes: Int,
        val actionText: String? = null,
        val actionFun: () -> Unit = {},
        val dismissFun: () -> Unit = {}
    ) : BudgetUiEvent()
    data class BudgetUpdated(val previousBudget: Double) : BudgetUiEvent()
    data class IncomeDeleted(val income: Income) : BudgetUiEvent()
}

@HiltViewModel
class BudgetViewModel @Inject constructor(
    private val expensesRepository: ExpensesRepository,
    private val incomeRepository: IncomeRepository,
    incomesLocalRepository: IncomesLocalRepository,
    userPreferencesRepository: UserPreferencesRepository,
    private val loadingRepository: LoadingRepository,
    @Dispatcher(Default) private val defaultDispatcher: CoroutineDispatcher
) : ViewModel() {

    private val _limit = MutableStateFlow(DEFAULT_LIMIT_INCOMES)

    // Kept until the list is shown, then consumed: coming back to the screen must not scroll again.
    private val _scrollRequests = Channel<ScrollRequest?>(Channel.CONFLATED)
    val scrollRequests: Flow<ScrollRequest?> = _scrollRequests.receiveAsFlow()

    private val _uiEvents = MutableSharedFlow<BudgetUiEvent>()
    val uiEvents: SharedFlow<BudgetUiEvent> = _uiEvents.asSharedFlow()

    val monthlyBudget: StateFlow<Double> = userPreferencesRepository.userPreferencesFlow
        .map { it.monthlyBudget }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), userPreferencesRepository.userPreferencesFlow.value.monthlyBudget)

    val annualBudget: StateFlow<Double> = monthlyBudget
        .map { it * 12 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), userPreferencesRepository.userPreferencesFlow.value.monthlyBudget * 12)

    val incomes: StateFlow<List<Income>> = incomesLocalRepository.getAll()
        .combine(_limit) { list, limit ->
            list.take(limit.toInt())
        }
        .map { limitedList ->
            addTotalsToIncomes(limitedList)
        }
        .flowOn(defaultDispatcher)
        .distinctUntilChanged()
        // Stops with the screen, so that a row saved in the add screen arrives, and animates, after coming back.
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), emptyList())

    val isIncomesEmpty: StateFlow<Boolean?> = combine(
        incomesLocalRepository.getCount(),
        loadingRepository.isFirstSync
    ) { count, isFirstSync ->
        val isEmpty = count == 0
        if (isFirstSync && isEmpty) null else isEmpty
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = if (loadingRepository.isFirstSync.value) null else false
    )

    val itemMetadata: StateFlow<Map<Int, Pair<Int, Int>>> = incomes
        .map { list ->
            val result = mutableMapOf<Int, Pair<Int, Int>>()
            var start = 0
            while (start < list.size) {
                val income = list[start]
                if (income.category == FirestoreEnums.CATEGORIES.TOTAL.value ||
                    income.category == FirestoreEnums.CATEGORIES.JOLLY.value
                ) {
                    result[start] = Pair(0, 1)
                    start++
                } else {
                    val year = income.year
                    var end = start
                    while (end < list.size &&
                        list[end].category != FirestoreEnums.CATEGORIES.TOTAL.value &&
                        list[end].category != FirestoreEnums.CATEGORIES.JOLLY.value &&
                        list[end].year == year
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
        // A longer timeout would keep [incomes] running too.
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), emptyMap())

    fun loadMore() {
        _limit.value += DEFAULT_LIMIT_INCOMES
    }

    /** Null asks for the top of the list. */
    fun scrollTo(request: ScrollRequest?) {
        _scrollRequests.trySend(request)
    }

    fun deleteMonthlyBudget() {
        setMonthlyBudget(0.0)
    }

    fun setMonthlyBudget(budget: Double, notify: Boolean = true) {
        viewModelScope.launch {
            try {
                loadingRepository.startLoading()
                val previousBudget = monthlyBudget.value
                val response = expensesRepository.setMonthlyBudget(budget)
                if (notify) {
                    if (response.code == FinanceCode.BUDGET_UPDATE_SUCCESS.code) {
                        _uiEvents.emit(BudgetUiEvent.BudgetUpdated(previousBudget))
                    } else {
                        _uiEvents.emit(BudgetUiEvent.ShowSnackBar(response.messageRes))
                    }
                }
            } finally {
                loadingRepository.stopLoading()
            }
        }
    }

    fun deleteIncome(income: Income) {
        viewModelScope.launch {
            try {
                loadingRepository.startLoading()
                val response = incomeRepository.deleteIncome(income)
                if (response.code == FinanceCode.INCOME_DELETE_SUCCESS.code) {
                    _uiEvents.emit(BudgetUiEvent.IncomeDeleted(income))
                } else {
                    _uiEvents.emit(BudgetUiEvent.ShowSnackBar(response.messageRes))
                }
            } finally {
                loadingRepository.stopLoading()
            }
        }
    }

    fun undoDeleteIncome(income: Income) {
        viewModelScope.launch {
            try {
                loadingRepository.startLoading()
                val response = incomeRepository.editIncome(income)
                if (response.code != FinanceCode.INCOME_EDIT_SUCCESS.code) {
                    _uiEvents.emit(BudgetUiEvent.ShowSnackBar(response.messageRes))
                }
            } finally {
                loadingRepository.stopLoading()
            }
        }
    }
}
