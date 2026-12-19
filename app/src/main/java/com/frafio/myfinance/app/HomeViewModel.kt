package com.frafio.myfinance.app

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.frafio.myfinance.core.components.ScrollRequest
import com.frafio.myfinance.core.navigation.HomeTabKey
import androidx.navigation3.runtime.NavKey
import com.frafio.myfinance.core.data.enums.auth.AuthCode
import com.frafio.myfinance.core.data.model.User
import com.frafio.myfinance.core.data.repository.ExpensesLocalRepository
import com.frafio.myfinance.core.data.repository.ExpensesRepository
import com.frafio.myfinance.core.data.repository.IncomeRepository
import com.frafio.myfinance.core.data.repository.IncomesLocalRepository
import com.frafio.myfinance.core.data.repository.LoadingRepository
import com.frafio.myfinance.core.data.repository.UserPreferencesData
import com.frafio.myfinance.core.data.repository.UserPreferencesRepository
import com.frafio.myfinance.core.data.repository.UserRepository
import com.frafio.myfinance.core.data.storage.ProfileImageStorage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.yield
import javax.inject.Inject

sealed class MainEvent {
    object UserNotLogged : MainEvent()
    object LogoutSuccess : MainEvent()
}

sealed class HomeUiEvent {
    data class ShowSnackBar(
        val message: String,
        val actionText: String? = null,
        val actionFun: () -> Unit = {},
        val dismissFun: () -> Unit = {}
    ) : HomeUiEvent()
    // The picture restored at login, fixed for the whole welcome snackbar.
    data class LoginSuccess(val profilePicture: Bitmap?, val proPicChoice: String?) : HomeUiEvent()
}

sealed interface HomeUiState {
    data object Loading : HomeUiState
    data object Complete : HomeUiState
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    val userRepository: UserRepository,
    private val expensesRepository: ExpensesRepository,
    private val incomeRepository: IncomeRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val expensesLocalRepository: ExpensesLocalRepository,
    private val incomesLocalRepository: IncomesLocalRepository,
    private val loadingRepository: LoadingRepository,
    profileImageStorage: ProfileImageStorage
) : ViewModel() {

    // What runs for the logged user, listeners included: logout cancels it before clearing the data.
    private var sessionScope = newSessionScope()

    private val _uiState = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    val profilePicture: StateFlow<Bitmap?> = userRepository.profilePicture
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), profileImageStorage.loadBitmapSync())

    val userPreferences: StateFlow<UserPreferencesData?> = userPreferencesRepository.userPreferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = userPreferencesRepository.userPreferencesFlow.value
        )

    val user: StateFlow<User?> = userPreferences
        .map { it?.user }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = userPreferencesRepository.userPreferencesFlow.value.user
        )

    private val _navEvents = Channel<NavKey>(Channel.BUFFERED)
    val navEvents: Flow<NavKey> = _navEvents.receiveAsFlow()

    private val _scrollEvents = MutableSharedFlow<Pair<ScrollRequest, Boolean>?>(
        replay = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val scrollEvents: Flow<Pair<ScrollRequest, Boolean>?> = _scrollEvents.asSharedFlow()

    private val _uiEvents = MutableSharedFlow<HomeUiEvent>()
    val uiEvents: SharedFlow<HomeUiEvent> = _uiEvents.asSharedFlow()

    // Buffered until collected, then consumed: a recreated activity must not receive them again.
    private val _mainEvents = Channel<MainEvent>(Channel.BUFFERED)
    val mainEvents: Flow<MainEvent> = _mainEvents.receiveAsFlow()

    fun navigateTo(key: NavKey) {
        viewModelScope.launch { _navEvents.send(key) }
    }

    fun onTransactionCommitted(isExpense: Boolean, day: Int, month: Int, year: Int, id: String?) {
        viewModelScope.launch {
            val targetTab = if (isExpense) HomeTabKey.Expenses else HomeTabKey.Budget
            navigateTo(targetTab)

            val totalId = if (isExpense) {
                "total_${day}_${month}_${year}"
            } else {
                "total_$year"
            }

            _scrollEvents.emit(ScrollRequest(totalId, id) to isExpense)
        }
    }

    fun resetScrollEvent() {
        viewModelScope.launch {
            _scrollEvents.emit(null)
        }
    }

    private fun newSessionScope() =
        CoroutineScope(viewModelScope.coroutineContext + SupervisorJob(viewModelScope.coroutineContext.job))

    fun checkUser(notify: Boolean) {
        sessionScope.launch {
            try {
                loadingRepository.startLoading()
                loadingRepository.startFirstSync()
                val authResult = userRepository.isUserLogged()
                when (authResult.code) {
                    AuthCode.USER_LOGGED.code -> {
                        updateUserData(notify)
                        loadingRepository.stopLoading()
                        loadingRepository.stopFirstSync()
                    }

                    AuthCode.USER_NOT_LOGGED.code -> {
                        _uiState.value = HomeUiState.Complete
                        _mainEvents.send(MainEvent.UserNotLogged)
                        loadingRepository.stopLoading()
                        loadingRepository.stopFirstSync()
                    }
                }
            } catch (_: Exception) {
                _uiState.value = HomeUiState.Complete
                loadingRepository.stopLoading()
                loadingRepository.stopFirstSync()
            }
        }
    }

    private suspend fun updateUserData(notify: Boolean) {
        // Wait for first local emissions to ensure screen can be populated
        val userPrefs = userPreferencesRepository.userPreferencesFlow.first()
        expensesLocalRepository.getCount().first()
        incomesLocalRepository.getCount().first()

        // Dismiss splash screen
        _uiState.value = HomeUiState.Complete
        
        // Ensure HomeScreen is composed and collecting before emitting
        if (notify) {
            yield()
            _uiEvents.emit(HomeUiEvent.LoginSuccess(userRepository.profilePicture.first(), userPrefs.proPicChoice))
        }

        // Remote sync
        val expensesSync = CompletableDeferred<Unit>()
        val incomesSync = CompletableDeferred<Unit>()
        val rootSync = CompletableDeferred<Unit>()

        userRepository.syncProfilePicture(userPrefs.user?.photoUrl)
        
        // Start snapshot listeners
        expensesRepository.startRootSnapshotListener(sessionScope, rootSync)
        expensesRepository.startSnapshotListener(sessionScope, expensesSync)
        incomeRepository.startSnapshotListener(sessionScope, incomesSync)

        // Wait for initial sync
        rootSync.await()
        expensesSync.await()
        incomesSync.await()
    }

    fun getFullName(): String {
        return user.value?.fullName ?: ""
    }

    fun onLogoutButtonClick() {
        viewModelScope.launch {
            // Stopped first, so nothing still loading can store the data again once it is cleared.
            sessionScope.coroutineContext.job.cancelAndJoin()
            sessionScope = newSessionScope()
            expensesRepository.stopSnapshotListener()
            incomeRepository.stopSnapshotListener()

            val logoutResult = userRepository.userLogout()
            if (logoutResult.code == AuthCode.LOGOUT_SUCCESS.code) {
                _mainEvents.send(MainEvent.LogoutSuccess)
            } else {
                // Still logged in: the sync starts again.
                checkUser(notify = false)
            }
        }
    }

    override fun onCleared() {
        expensesRepository.stopSnapshotListener()
        incomeRepository.stopSnapshotListener()
    }
}
