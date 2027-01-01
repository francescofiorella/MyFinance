package com.frafio.myfinance.features.add

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.frafio.myfinance.core.data.enums.db.FinanceCode
import com.frafio.myfinance.core.data.enums.db.FirestoreEnums
import com.frafio.myfinance.core.data.model.CustomIcon
import com.frafio.myfinance.core.data.model.Expense
import com.frafio.myfinance.core.data.model.FinanceResult
import com.frafio.myfinance.core.data.model.Income
import com.frafio.myfinance.core.data.repository.ExpensesLocalRepository
import com.frafio.myfinance.core.data.repository.ExpensesRepository
import com.frafio.myfinance.core.data.repository.IncomeRepository
import com.frafio.myfinance.core.data.repository.LoadingRepository
import com.frafio.myfinance.core.data.repository.UserPreferencesRepository
import com.frafio.myfinance.core.di.Dispatcher
import com.frafio.myfinance.core.di.MyFinanceDispatchers.Default
import com.frafio.myfinance.core.navigation.RootKey
import com.frafio.myfinance.core.utils.dateToUTCTimestamp
import com.frafio.myfinance.features.labels.sortLabels
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate

sealed class AddUiEvent {
    data class Success(
        val result: FinanceResult,
        val isExpense: Boolean,
        val day: Int,
        val month: Int,
        val year: Int
    ) : AddUiEvent()
    data class Error(val result: FinanceResult) : AddUiEvent()
    data class ShowSnackBar(
        val message: String,
        val actionText: String? = null,
        val actionFun: () -> Unit = {},
        val dismissFun: () -> Unit = {}
    ) : AddUiEvent()
}

@HiltViewModel(assistedFactory = AddViewModel.Factory::class)
class AddViewModel @AssistedInject constructor(
    private val expensesRepository: ExpensesRepository,
    private val incomeRepository: IncomeRepository,
    private val loadingRepository: LoadingRepository,
    userPreferencesRepository: UserPreferencesRepository,
    expensesLocalRepository: ExpensesLocalRepository,
    @Dispatcher(Default) defaultDispatcher: CoroutineDispatcher,
    clock: Clock,
    @Assisted private val initialNavKey: RootKey.AddEditTransaction
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(navKey: RootKey.AddEditTransaction): AddViewModel
    }

    companion object {
        const val REQUEST_EXPENSE_CODE: Int = 10
        const val REQUEST_INCOME_CODE: Int = 11
    }

    var navKey by mutableStateOf(initialNavKey)

    var name by mutableStateOf(initialNavKey.transaction?.name ?: "")
    var priceString by mutableStateOf(
        initialNavKey.transaction?.price?.let {
            if (it == it.toLong().toDouble()) it.toLong().toString() else it.toString()
        } ?: ""
    )
    // Not the one of an income, which would count as picked after switching to an expense.
    var category by mutableIntStateOf((initialNavKey.transaction as? Expense)?.category ?: -1)

    var labels by mutableStateOf(initialNavKey.transaction?.labels ?: emptyList())

    /** In the order of the labels page; empty until loaded. */
    val allLabels: StateFlow<List<String>> = combine(
        userPreferencesRepository.userPreferencesFlow.map { it.labels }.distinctUntilChanged(),
        expensesLocalRepository.getLabelled(),
        ::sortLabels
    )
        .flowOn(defaultDispatcher)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val labelIcons: StateFlow<Map<String, CustomIcon>> = userPreferencesRepository.userPreferencesFlow
        .map { it.labelIcons }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), userPreferencesRepository.userPreferencesFlow.value.labelIcons)

    val currencyCode: StateFlow<String> = userPreferencesRepository.userPreferencesFlow
        .map { it.currencyCode }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), userPreferencesRepository.userPreferencesFlow.value.currencyCode)

    fun onLabelCheckedChanged(label: String, checked: Boolean) {
        if (checked) {
            if (!labels.contains(label)) labels = labels + label
        } else {
            labels = labels - label
        }
    }

    val today: LocalDate = LocalDate.now(clock)

    var year by mutableIntStateOf(initialNavKey.transaction?.year ?: today.year)
    var month by mutableIntStateOf(initialNavKey.transaction?.month ?: today.monthValue)
    var day by mutableIntStateOf(initialNavKey.transaction?.day ?: today.dayOfMonth)

    var date: LocalDate
        get() = LocalDate.of(year, month, day)
        set(value) {
            year = value.year
            month = value.monthValue
            day = value.dayOfMonth
        }

    var expenseId by mutableStateOf(initialNavKey.transaction?.id ?: "")

    private val _uiEvents = MutableSharedFlow<AddUiEvent>()
    val uiEvents: SharedFlow<AddUiEvent> = _uiEvents.asSharedFlow()

    private val _isAdding: MutableStateFlow<Boolean> = MutableStateFlow(false)
    val isAdding: StateFlow<Boolean> = _isAdding.asStateFlow()

    private fun updateAddingState(isAdding: Boolean) {
        _isAdding.value = isAdding
    }

    fun onAddButtonClick(
        name: String,
        priceString: String,
        category: Int,
        year: Int,
        month: Int,
        day: Int,
        labels: List<String>
    ) {
        viewModelScope.launch {
            try {
                updateAddingState(true)
                loadingRepository.startLoading()

                val trimmedName = name.trim()
                val trimmedPriceString = priceString.trim()

                if (trimmedPriceString.isEmpty()) {
                    _uiEvents.emit(AddUiEvent.Error(FinanceResult(FinanceCode.EMPTY_AMOUNT)))
                    return@launch
                }
                val price = trimmedPriceString.toDoubleOrNull()
                if (price == null || price == 0.0) {
                    _uiEvents.emit(AddUiEvent.Error(FinanceResult(FinanceCode.WRONG_AMOUNT)))
                    return@launch
                }

                when (navKey.requestType) {
                    RootKey.RequestType.Add -> {
                        if (navKey.expenseCode == REQUEST_EXPENSE_CODE) {
                            val expense = Expense(
                                name = trimmedName,
                                price = price,
                                year = year,
                                month = month,
                                day = day,
                                timestamp = dateToUTCTimestamp(year, month, day),
                                category = category,
                                labels = labels
                            )
                            expensesRepository.addExpense(expense).also {
                                if (it.code == FinanceCode.EXPENSE_ADD_SUCCESS.code) {
                                    _uiEvents.emit(AddUiEvent.Success(it, true, day, month, year))
                                } else {
                                    _uiEvents.emit(AddUiEvent.Error(it))
                                }
                            }
                        } else {
                            val income = Income(
                                name = trimmedName,
                                price = price,
                                year = year,
                                month = month,
                                day = day,
                                timestamp = dateToUTCTimestamp(year, month, day),
                                category = FirestoreEnums.CATEGORIES.INCOME.value,
                                labels = emptyList()
                            )
                            incomeRepository.addIncome(income).also {
                                if (it.code == FinanceCode.INCOME_ADD_SUCCESS.code) {
                                    _uiEvents.emit(AddUiEvent.Success(it, false, day, month, year))
                                } else {
                                    _uiEvents.emit(AddUiEvent.Error(it))
                                }
                            }
                        }
                    }

                    RootKey.RequestType.Edit -> {
                        if (navKey.expenseCode == REQUEST_EXPENSE_CODE) {
                            val expense = Expense(
                                name = trimmedName,
                                price = price,
                                year = year,
                                month = month,
                                day = day,
                                timestamp = dateToUTCTimestamp(year, month, day),
                                category = category,
                                labels = labels,
                                id = expenseId
                            )
                            expensesRepository.editExpense(expense).also {
                                if (it.code == FinanceCode.EXPENSE_EDIT_SUCCESS.code) {
                                    _uiEvents.emit(AddUiEvent.Success(it, true, day, month, year))
                                } else {
                                    _uiEvents.emit(AddUiEvent.Error(it))
                                }
                            }
                        } else {
                            val income = Income(
                                name = trimmedName,
                                price = price,
                                year = year,
                                month = month,
                                day = day,
                                timestamp = dateToUTCTimestamp(year, month, day),
                                category = FirestoreEnums.CATEGORIES.INCOME.value,
                                labels = emptyList(),
                                id = expenseId
                            )
                            incomeRepository.editIncome(income).also {
                                if (it.code == FinanceCode.INCOME_EDIT_SUCCESS.code) {
                                    _uiEvents.emit(AddUiEvent.Success(it, false, day, month, year))
                                } else {
                                    _uiEvents.emit(AddUiEvent.Error(it))
                                }
                            }
                        }
                    }
                }
            } finally {
                loadingRepository.stopLoading()
                updateAddingState(false)
            }
        }
    }
}
