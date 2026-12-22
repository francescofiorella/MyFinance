package com.frafio.myfinance.features.labeldetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.frafio.myfinance.core.data.model.CustomIcon
import com.frafio.myfinance.core.data.repository.ExpensesLocalRepository
import com.frafio.myfinance.core.data.repository.PendingExpensesFilter
import com.frafio.myfinance.core.data.repository.UserPreferencesRepository
import com.frafio.myfinance.core.di.Dispatcher
import com.frafio.myfinance.core.di.MyFinanceDispatchers.Default
import com.frafio.myfinance.core.navigation.RootKey
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

sealed interface LabelDetailUiState {
    data object Loading : LabelDetailUiState
    data object Empty : LabelDetailUiState
    data class Loaded(val stats: LabelDetailStats, val icon: CustomIcon? = null) : LabelDetailUiState
}

@HiltViewModel(assistedFactory = LabelDetailViewModel.Factory::class)
class LabelDetailViewModel @AssistedInject constructor(
    expensesLocalRepository: ExpensesLocalRepository,
    userPreferencesRepository: UserPreferencesRepository,
    private val pendingExpensesFilter: PendingExpensesFilter,
    @Dispatcher(Default) defaultDispatcher: CoroutineDispatcher,
    @Assisted navKey: RootKey.LabelDetail
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(navKey: RootKey.LabelDetail): LabelDetailViewModel
    }

    val label: String = navKey.label

    val uiState: StateFlow<LabelDetailUiState> = combine(
        expensesLocalRepository.getLabelled().map { expenses -> buildLabelDetail(expenses.filter { label in it.labels }) },
        userPreferencesRepository.userPreferencesFlow.map { it.labelIcons[label] }.distinctUntilChanged()
    ) { stats, icon -> stats?.let { LabelDetailUiState.Loaded(it, icon) } ?: LabelDetailUiState.Empty }
        .flowOn(defaultDispatcher)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LabelDetailUiState.Loading)

    /** Asks the Expenses tab to show only this label; the caller then navigates there. */
    fun onSeeAllExpenses() {
        pendingExpensesFilter.requestLabel(label)
    }
}
