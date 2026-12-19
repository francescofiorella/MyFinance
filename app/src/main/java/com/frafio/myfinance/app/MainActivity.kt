package com.frafio.myfinance.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.frafio.myfinance.core.data.repository.LoadingRepository
import com.frafio.myfinance.core.navigation.HomeTabKey
import com.frafio.myfinance.core.navigation.RootKey
import com.frafio.myfinance.core.navigation.rememberMyFinanceAppState
import com.frafio.myfinance.core.theme.MyFinanceTheme
import com.frafio.myfinance.core.utils.activeCurrencyCode
import com.frafio.myfinance.core.utils.dateToExtendedString
import com.frafio.myfinance.features.add.AddViewModel
import com.frafio.myfinance.features.add.navigation.addEntry
import com.frafio.myfinance.features.auth.navigation.authEntry
import com.frafio.myfinance.features.categories.navigation.categoriesEntry
import com.frafio.myfinance.features.categorydetail.navigation.categoryDetailEntry
import com.frafio.myfinance.features.credits.navigation.creditsEntry
import com.frafio.myfinance.features.credits.navigation.openSourceLicensesEntry
import com.frafio.myfinance.features.frequentexpenses.navigation.frequentExpensesEntry
import com.frafio.myfinance.features.home.HomeScreen
import com.frafio.myfinance.features.labeldetail.navigation.labelDetailEntry
import com.frafio.myfinance.features.labels.navigation.labelsEntry
import com.frafio.myfinance.features.managecategories.navigation.manageCategoriesEntry
import com.frafio.myfinance.features.managelabels.navigation.manageLabelsEntry
import com.frafio.myfinance.features.password.navigation.changePasswordEntry
import dagger.hilt.android.AndroidEntryPoint
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel by viewModels<HomeViewModel>()

    private var shortcutAction = mutableStateOf<String?>(null)

    @Inject
    lateinit var loadingRepository: LoadingRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()

        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        shortcutAction.value = intent.action

        // Keep the splash screen on-screen until the UI state is loaded.
        splashScreen.setKeepOnScreenCondition {
            viewModel.uiState.value is HomeUiState.Loading
        }

        if (savedInstanceState == null) {
            viewModel.checkUser(notify = false)
        }

        setContent {
            val action by shortcutAction
            val userPreferences by viewModel.userPreferences.collectAsStateWithLifecycle()
            val useDynamicColor = userPreferences?.dynamicColor ?: false
            val isLoading by loadingRepository.isLoading.collectAsStateWithLifecycle()

            LaunchedEffect(userPreferences?.currencyCode) {
                userPreferences?.currencyCode?.let {
                    activeCurrencyCode = it
                }
            }

            MyFinanceTheme(dynamicColor = useDynamicColor) {
                val appState = rememberMyFinanceAppState()
                val rootBackStack = rememberNavBackStack(if (viewModel.userRepository.isUserLoggedIn()) RootKey.Home else RootKey.Auth)

                val focusManager = LocalFocusManager.current
                val keyboardController = LocalSoftwareKeyboardController.current

                LaunchedEffect(isLoading) {
                    appState.showProgress = isLoading
                }

                LaunchedEffect(action) {
                    if (action == "com.frafio.myfinance.ADD_EXPENSE" || action == "com.frafio.myfinance.ADD_INCOME") {
                        if (viewModel.userRepository.isUserLoggedIn()) {
                            val expenseCode = if (action == "com.frafio.myfinance.ADD_EXPENSE") {
                                AddViewModel.REQUEST_EXPENSE_CODE
                            } else {
                                AddViewModel.REQUEST_INCOME_CODE
                            }
                            rootBackStack.add(
                                RootKey.AddEditTransaction(
                                    requestType = RootKey.RequestType.Add,
                                    expenseCode = expenseCode
                                )
                            )
                        }
                        shortcutAction.value = null
                    }
                }

                LaunchedEffect(Unit) {
                    viewModel.mainEvents.collect { event ->
                        when (event) {
                            MainEvent.UserNotLogged, MainEvent.LogoutSuccess -> {
                                focusManager.clearFocus()
                                keyboardController?.hide()
                                rootBackStack.clear()
                                rootBackStack.add(RootKey.Auth)
                            }
                        }
                    }
                }

                val saveableStateHolderDecorator = rememberSaveableStateHolderNavEntryDecorator<NavKey>()
                val viewModelStoreDecorator = rememberViewModelStoreNavEntryDecorator<NavKey>()
                val decorators = remember(saveableStateHolderDecorator, viewModelStoreDecorator) {
                    listOf(saveableStateHolderDecorator, viewModelStoreDecorator)
                }
                // Close the pages over Home, then open the Expenses tab, which applies the pending filter.
                fun openFilteredExpenses() {
                    while (rootBackStack.size > 1 && rootBackStack.last() != RootKey.Home) {
                        rootBackStack.removeAt(rootBackStack.size - 1)
                    }
                    viewModel.navigateTo(HomeTabKey.Expenses)
                }
                val provider = remember(appState, rootBackStack) {
                    entryProvider {
                        authEntry(
                            appState = appState,
                            onAuthSuccess = {
                                appState.navigationState.reset()
                                viewModel.checkUser(notify = true)
                                rootBackStack.clear()
                                rootBackStack.add(RootKey.Home)
                            }
                        )
                        entry<RootKey.Home> {
                            HomeScreen(
                                appState = appState,
                                homeViewModel = viewModel,
                                onNavigateToRoot = { rootKey ->
                                    rootBackStack.add(rootKey)
                                },
                                getDateLabel = { start, end -> getDateChipLabel(start, end) }
                            )
                        }
                        addEntry(
                            appState = appState,
                            onBackClick = { rootBackStack.removeAt(rootBackStack.size - 1) },
                            onSaveSuccess = { saved ->
                                viewModel.onTransactionCommitted(saved.isExpense, saved.day, saved.month, saved.year, saved.result.itemId)
                                rootBackStack.removeAt(rootBackStack.size - 1)
                            }
                        )
                        labelsEntry(
                            appState = appState,
                            onBackClick = { rootBackStack.removeAt(rootBackStack.size - 1) },
                            onManageClick = { rootBackStack.add(RootKey.ManageLabels) },
                            onLabelClick = { key -> rootBackStack.add(key) }
                        )
                        labelDetailEntry(
                            appState = appState,
                            onBackClick = { rootBackStack.removeAt(rootBackStack.size - 1) },
                            onSeeAllExpenses = ::openFilteredExpenses,
                            onExpensesClick = { key -> rootBackStack.add(key) }
                        )
                        manageLabelsEntry(
                            appState = appState,
                            onBackClick = { rootBackStack.removeAt(rootBackStack.size - 1) }
                        )
                        changePasswordEntry(
                            appState = appState,
                            onBackClick = { rootBackStack.removeAt(rootBackStack.size - 1) }
                        )
                        manageCategoriesEntry(
                            appState = appState,
                            onBackClick = { rootBackStack.removeAt(rootBackStack.size - 1) }
                        )
                        creditsEntry(
                            appState = appState,
                            onBackClick = { rootBackStack.removeAt(rootBackStack.size - 1) },
                            onOpenSourceLicenses = { rootBackStack.add(RootKey.OpenSourceLicenses) }
                        )
                        openSourceLicensesEntry(
                            appState = appState,
                            onBackClick = { rootBackStack.removeAt(rootBackStack.size - 1) }
                        )
                        categoriesEntry(
                            appState = appState,
                            onBackClick = { rootBackStack.removeAt(rootBackStack.size - 1) },
                            onManageClick = { rootBackStack.add(RootKey.ManageCategories) },
                            onCategoryClick = { key -> rootBackStack.add(key) }
                        )
                        categoryDetailEntry(
                            appState = appState,
                            onBackClick = { rootBackStack.removeAt(rootBackStack.size - 1) },
                            onSeeAllExpenses = ::openFilteredExpenses,
                            onFrequentExpenseClick = { key -> rootBackStack.add(key) },
                            onLabelClick = { key -> rootBackStack.add(key) }
                        )
                        frequentExpensesEntry(
                            appState = appState,
                            onBackClick = { rootBackStack.removeAt(rootBackStack.size - 1) }
                        )
                    }
                }
                val rootEntries = rememberDecoratedNavEntries(
                    backStack = rootBackStack,
                    entryDecorators = decorators,
                    entryProvider = provider
                )

                Surface(
                    // Exposes Modifier.testTag(...) as the accessibility resource-id so that
                    // UiAutomator (Baseline Profile / Macrobenchmark) can find nodes via By.res().
                    modifier = Modifier
                        .fillMaxSize()
                        .semantics { testTagsAsResourceId = true },
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        NavDisplay(
                            entries = rootEntries,
                            transitionSpec = {
                                slideInHorizontally(initialOffsetX = { (it * 0.1).toInt() }) + fadeIn() togetherWith
                                        slideOutHorizontally(targetOffsetX = { -(it * 0.1).toInt() }) + fadeOut()
                            },
                            popTransitionSpec = {
                                slideInHorizontally(initialOffsetX = { -(it * 0.1).toInt() }) + fadeIn() togetherWith
                                        slideOutHorizontally(targetOffsetX = { (it * 0.1).toInt() }) + fadeOut()
                            },
                            predictivePopTransitionSpec = {
                                slideInHorizontally(initialOffsetX = { -(it * 0.1).toInt() }) + fadeIn() togetherWith
                                        slideOutHorizontally(targetOffsetX = { (it * 0.1).toInt() }) + fadeOut()
                            },
                            onBack = { rootBackStack.removeAt(rootBackStack.size - 1) }
                        )

                        if (appState.showProgress) {
                            val density = LocalDensity.current
                            val amplitude = with(density) { 3.dp.toPx() }
                            val stroke = Stroke(
                                width = with(density) { 4.dp.toPx() },
                                cap = StrokeCap.Round,
                            )
                            val waveLength = 40.dp
                            LinearWavyProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .statusBarsPadding()
                                    .align(Alignment.TopCenter),
                                stroke = stroke,
                                trackStroke = stroke,
                                amplitude = amplitude,
                                wavelength = waveLength,
                                waveSpeed = waveLength
                            )
                        }
                    }
                }
            }
        }
    }


    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        shortcutAction.value = intent.action
    }

    private fun getDateChipLabel(startDate: LocalDate, endDate: LocalDate): String {
        return when (startDate.year) {
            endDate.year -> {
                if (startDate.monthValue == endDate.monthValue) {
                    val startDayOfMonth =
                        if (startDate.dayOfMonth < 10) "0${startDate.dayOfMonth}" else startDate.dayOfMonth.toString()
                    "$startDayOfMonth - ${dateToExtendedString(endDate)}"
                } else {
                    val startDayOfMonth =
                        if (startDate.dayOfMonth < 10) "0${startDate.dayOfMonth}" else startDate.dayOfMonth.toString()
                    val startMonth =
                        startDate.month.getDisplayName(TextStyle.SHORT, Locale.getDefault())
                            .replaceFirstChar { it.uppercase() }
                    "$startDayOfMonth $startMonth - ${dateToExtendedString(endDate)}"
                }
            }

            else -> "${dateToExtendedString(startDate)} - ${dateToExtendedString(endDate)}"
        }
    }
}
