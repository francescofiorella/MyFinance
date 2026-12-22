package com.frafio.myfinance.features.labels

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.frafio.myfinance.core.data.enums.db.FinanceCode
import com.frafio.myfinance.core.data.model.CustomIcon
import com.frafio.myfinance.core.data.model.Expense
import com.frafio.myfinance.core.data.repository.ExpensesLocalRepository
import com.frafio.myfinance.core.data.repository.ExpensesRepository
import com.frafio.myfinance.core.data.repository.LoadingRepository
import com.frafio.myfinance.core.data.repository.UserPreferencesRepository
import com.frafio.myfinance.core.di.Dispatcher
import com.frafio.myfinance.core.di.MyFinanceDispatchers.Default
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface LabelsUiEvent {
    data class ShowSnackBar(
        @StringRes val messageRes: Int,
        val actionText: String? = null,
        val actionFun: () -> Unit = {},
        val dismissFun: () -> Unit = {}
    ) : LabelsUiEvent

    data class LabelDeleted(
        val label: String,
        val icon: CustomIcon?,
        val affectedExpenses: List<Expense>,
        @StringRes val messageRes: Int
    ) : LabelsUiEvent
}

@HiltViewModel
class LabelsViewModel @Inject constructor(
    private val expensesRepository: ExpensesRepository,
    private val loadingRepository: LoadingRepository,
    userPreferencesRepository: UserPreferencesRepository,
    expensesLocalRepository: ExpensesLocalRepository,
    @Dispatcher(Default) defaultDispatcher: CoroutineDispatcher
) : ViewModel() {

    // Renames and undos in progress: they update the label first, then its expenses one by one.
    private val relabelling = MutableStateFlow(0)

    /** Null until loaded. Kept as it is while [relabelling], or the label would jump to the unused ones and back. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val groups: StateFlow<List<LabelGroup>?> = relabelling
        .map { it > 0 }
        .distinctUntilChanged()
        .flatMapLatest { isRelabelling ->
            if (isRelabelling) {
                emptyFlow()
            } else {
                combine(
                    userPreferencesRepository.userPreferencesFlow.map { it.labels to it.labelIcons },
                    expensesLocalRepository.getLabelled()
                ) { [labels, icons], expenses -> buildLabelGroups(labels, expenses, icons) }
            }
        }
        .flowOn(defaultDispatcher)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _uiEvents = MutableSharedFlow<LabelsUiEvent>()
    val uiEvents: SharedFlow<LabelsUiEvent> = _uiEvents

    private val _editingLabel = MutableStateFlow<String?>(null)
    val editingLabel = _editingLabel.asStateFlow()

    fun setEditingLabel(label: String?) {
        _editingLabel.value = label
    }

    fun addLabel(label: String, icon: CustomIcon?) {
        viewModelScope.launch {
            try {
                loadingRepository.startLoading()
                val result = expensesRepository.addLabel(label, icon)
                _uiEvents.emit(LabelsUiEvent.ShowSnackBar(result.messageRes))
            } finally {
                loadingRepository.stopLoading()
            }
        }
    }

    fun deleteLabel(label: String) {
        viewModelScope.launch {
            try {
                loadingRepository.startLoading()
                val deleteResult = expensesRepository.deleteLabel(label)
                if (deleteResult.financeResult.code == FinanceCode.LABEL_DELETE_SUCCESS.code) {
                    _uiEvents.emit(
                        LabelsUiEvent.LabelDeleted(
                            label = label,
                            icon = deleteResult.icon,
                            affectedExpenses = deleteResult.affectedExpenses,
                            messageRes = deleteResult.financeResult.messageRes
                        )
                    )
                } else {
                    _uiEvents.emit(LabelsUiEvent.ShowSnackBar(deleteResult.financeResult.messageRes))
                }
            } finally {
                loadingRepository.stopLoading()
            }
        }
    }

    fun undoDeleteLabel(scope: CoroutineScope, label: String, icon: CustomIcon?, affectedExpenses: List<Expense>) {
        scope.launch {
            try {
                loadingRepository.startLoading()
                val result = holdingGroups { expensesRepository.undoDeleteLabel(label, icon, affectedExpenses) }
                if (result.code != FinanceCode.LABELS_UPDATE_SUCCESS.code) {
                    _uiEvents.emit(LabelsUiEvent.ShowSnackBar(result.messageRes))
                }
            } finally {
                loadingRepository.stopLoading()
            }
        }
    }

    fun editLabel(oldName: String, newName: String) {
        viewModelScope.launch {
            try {
                loadingRepository.startLoading()
                val result = holdingGroups { expensesRepository.editLabel(oldName, newName) }
                _uiEvents.emit(LabelsUiEvent.ShowSnackBar(result.messageRes))
            } finally {
                loadingRepository.stopLoading()
            }
        }
    }

    /** A null [icon] goes back to the default one. */
    fun setLabelIcon(label: String, icon: CustomIcon?) {
        viewModelScope.launch {
            try {
                loadingRepository.startLoading()
                val result = expensesRepository.setLabelIcon(label, icon)
                _uiEvents.emit(LabelsUiEvent.ShowSnackBar(result.messageRes))
            } finally {
                loadingRepository.stopLoading()
            }
        }
    }

    private suspend fun <T> holdingGroups(block: suspend () -> T): T {
        relabelling.update { it + 1 }
        return try {
            block()
        } finally {
            relabelling.update { it - 1 }
        }
    }
}
