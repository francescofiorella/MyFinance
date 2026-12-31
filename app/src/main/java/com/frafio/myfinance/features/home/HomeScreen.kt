package com.frafio.myfinance.features.home

import android.graphics.Bitmap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFloatingActionButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.adaptive.WindowAdaptiveInfo
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.material3.adaptive.navigationsuite.rememberNavigationSuiteScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.frafio.myfinance.core.navigation.Navigator
import com.frafio.myfinance.core.navigation.toEntries
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.lerp
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import androidx.window.core.layout.WindowSizeClass
import com.frafio.myfinance.R
import com.frafio.myfinance.app.HomeUiEvent
import com.frafio.myfinance.app.HomeViewModel
import com.frafio.myfinance.features.add.AddViewModel
import com.frafio.myfinance.core.components.SwipeableSnackbarHost
import com.frafio.myfinance.features.budget.navigation.budgetEntry
import com.frafio.myfinance.features.dashboard.navigation.dashboardEntry
import com.frafio.myfinance.features.expenses.navigation.expensesEntry
import com.frafio.myfinance.features.profile.navigation.profileEntry
import com.frafio.myfinance.core.navigation.HomeTabKey
import com.frafio.myfinance.core.navigation.MyFinanceAppState
import com.frafio.myfinance.core.navigation.RootKey
import com.frafio.myfinance.core.navigation.rememberMyFinanceAppState
import com.frafio.myfinance.core.theme.MyFinanceTheme
import com.frafio.myfinance.core.components.rememberProfilePicturePainter
import java.time.LocalDate

@Composable
fun HomeScreen(
    appState: MyFinanceAppState,
    homeViewModel: HomeViewModel,
    windowAdaptiveInfo: WindowAdaptiveInfo = currentWindowAdaptiveInfoV2(),
    onNavigateToRoot: (RootKey) -> Unit,
    getDateLabel: (LocalDate, LocalDate) -> String
) {
    val navigator = remember { Navigator(appState.navigationState) }
    val currentTab = appState.navigationState.currentTopLevelKey as HomeTabKey
    val focusManager = LocalFocusManager.current

    val user by homeViewModel.user.collectAsStateWithLifecycle()
    val profilePicture by homeViewModel.profilePicture.collectAsStateWithLifecycle()
    val userPreferences by homeViewModel.userPreferences.collectAsStateWithLifecycle()

    val loginSuccessString = stringResource(id = R.string.login_successful)

    LaunchedEffect(homeViewModel.navEvents) {
        homeViewModel.navEvents.collect { key ->
            when (key) {
                is RootKey -> onNavigateToRoot(key)
                is HomeTabKey -> {
                    if (key != currentTab) {
                        navigator.navigate(key)
                    }
                }
            }
        }
    }


    LaunchedEffect(homeViewModel.uiEvents) {
        homeViewModel.uiEvents.collect { event ->
            when (event) {
                is HomeUiEvent.ShowSnackBar -> {
                    appState.showSnackBar(
                        event.message,
                        event.actionText,
                        event.actionFun,
                        event.dismissFun
                    )
                }

                is HomeUiEvent.LoginSuccess -> {
                    appState.showSnackBar(
                        "$loginSuccessString ${homeViewModel.getFullName()}",
                        image = { rememberProfilePicturePainter(event.proPicChoice, event.profilePicture) }
                    )
                }
            }
        }
    }

    HomeScreenContent(
        appState = appState,
        currentTab = currentTab,
        profilePicture = profilePicture,
        proPicChoice = userPreferences?.proPicChoice,
        windowAdaptiveInfo = windowAdaptiveInfo,
        onTabClick = { navKey ->
            if (currentTab == navKey) {
                appState.onReselect(navKey)
            } else {
                navigator.navigate(navKey)
            }
        },
        onAddClick = {
            homeViewModel.navigateTo(
                RootKey.AddEditTransaction(
                    requestType = RootKey.RequestType.Add,
                    expenseCode = AddViewModel.REQUEST_EXPENSE_CODE
                )
            )
        },
        onLogoutClick = {
            focusManager.clearFocus()
            homeViewModel.onLogoutButtonClick()
        },
        onProPicClick = { navigator.navigate(HomeTabKey.Profile) },
        screenContent = {
            val homeEntries = appState.navigationState.toEntries(
                entryProvider = entryProvider {
                    dashboardEntry(appState)
                    expensesEntry(
                        appState = appState,
                        parentScrollEvents = homeViewModel.scrollEvents,
                        resetParentScrollEvents = homeViewModel::resetScrollEvent,
                        onEditExpense = { expense, position ->
                            onNavigateToRoot(
                                RootKey.AddEditTransaction(
                                    requestType = RootKey.RequestType.Edit,
                                    expenseCode = AddViewModel.REQUEST_EXPENSE_CODE,
                                    transaction = expense,
                                    position = position
                                )
                            )
                        },
                        onDuplicateExpense = { expense ->
                            onNavigateToRoot(
                                RootKey.AddEditTransaction(
                                    requestType = RootKey.RequestType.Add,
                                    expenseCode = AddViewModel.REQUEST_EXPENSE_CODE,
                                    transaction = expense
                                )
                            )
                        },
                        onCategoriesClick = { onNavigateToRoot(RootKey.Categories) },
                        onLabelsClick = { onNavigateToRoot(RootKey.Labels()) },
                        getDateLabel = getDateLabel
                    )
                    budgetEntry(
                        appState = appState,
                        parentScrollEvents = homeViewModel.scrollEvents,
                        resetParentScrollEvents = homeViewModel::resetScrollEvent,
                        onEditIncome = { income, position ->
                            onNavigateToRoot(
                                RootKey.AddEditTransaction(
                                    requestType = RootKey.RequestType.Edit,
                                    expenseCode = AddViewModel.REQUEST_INCOME_CODE,
                                    transaction = income,
                                    position = position
                                )
                            )
                        },
                        onDuplicateIncome = { income ->
                            onNavigateToRoot(
                                RootKey.AddEditTransaction(
                                    requestType = RootKey.RequestType.Add,
                                    expenseCode = AddViewModel.REQUEST_INCOME_CODE,
                                    transaction = income
                                )
                            )
                        }
                    )
                    profileEntry(
                        appState = appState,
                        initialUser = user,
                        profilePicture = profilePicture,
                        onManageLabels = { onNavigateToRoot(RootKey.Labels(editing = true)) },
                        onManageCategories = { onNavigateToRoot(RootKey.ManageCategories) },
                        onChangePassword = { onNavigateToRoot(RootKey.ChangePassword) },
                        onCredits = { onNavigateToRoot(RootKey.Credits) }
                    )
                }
            )

            NavDisplay(
                modifier = Modifier.testTag("home_nav_display"),
                entries = homeEntries,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                popTransitionSpec = { fadeIn() togetherWith fadeOut() },
                predictivePopTransitionSpec = { fadeIn() togetherWith fadeOut() },
                onBack = { navigator.goBack() }
            )
        }
    )
}

@Composable
internal fun HomeScreenContent(
    appState: MyFinanceAppState,
    currentTab: HomeTabKey,
    profilePicture: Bitmap?,
    proPicChoice: String?,
    windowAdaptiveInfo: WindowAdaptiveInfo,
    onTabClick: (HomeTabKey) -> Unit,
    onAddClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onProPicClick: () -> Unit,
    screenContent: @Composable () -> Unit
) {
    val navSuiteState = rememberNavigationSuiteScaffoldState()

    val layoutType =
        if (windowAdaptiveInfo.windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)) {
            NavigationSuiteType.NavigationRail
        } else {
            NavigationSuiteType.NavigationBar
        }

    Box(modifier = Modifier.fillMaxSize()) {
        NavigationSuiteScaffold(
            navigationSuiteItems = {
                val tabs = listOf(
                    HomeTabKey.Dashboard,
                    HomeTabKey.Expenses,
                    HomeTabKey.Budget,
                    HomeTabKey.Profile
                )
                tabs.forEach { navKey ->
                    val isSelected = currentTab == navKey
                    item(
                        modifier = Modifier.testTag(
                            when (navKey) {
                                HomeTabKey.Dashboard -> "tab_dashboard"
                                HomeTabKey.Expenses -> "tab_expenses"
                                HomeTabKey.Budget -> "tab_budget"
                                HomeTabKey.Profile -> "tab_profile"
                            }
                        ),
                        selected = isSelected,
                        onClick = { onTabClick(navKey) },
                        icon = {
                            Icon(
                                painter = painterResource(
                                    id = when (navKey) {
                                        HomeTabKey.Dashboard -> if (isSelected) R.drawable.ic_home_filled else R.drawable.ic_home_outline
                                        HomeTabKey.Expenses -> if (isSelected) R.drawable.ic_swap_horizontal_circle_filled else R.drawable.ic_swap_horizontal_circle_outline
                                        HomeTabKey.Budget -> if (isSelected) R.drawable.ic_savings_filled else R.drawable.ic_savings_outline
                                        HomeTabKey.Profile -> if (isSelected) R.drawable.ic_account_circle_filled else R.drawable.ic_account_circle_outline
                                    }
                                ),
                                contentDescription = null,
                            )
                        },
                        label = {
                            Text(
                                text = stringResource(
                                    id = when (navKey) {
                                        HomeTabKey.Dashboard -> R.string.dashboard
                                        HomeTabKey.Expenses -> R.string.expenses
                                        HomeTabKey.Budget -> R.string.budget
                                        HomeTabKey.Profile -> R.string.profile
                                    }
                                )
                            )
                        }
                    )
                }
            },
            layoutType = layoutType,
            state = navSuiteState
        ) {
            MainScaffold(
                appState = appState,
                currentTab = currentTab,
                profilePicture = profilePicture,
                proPicChoice = proPicChoice,
                onAddClick = onAddClick,
                onLogoutClick = onLogoutClick,
                onProPicClick = onProPicClick,
                screenContent = screenContent
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun HomeScreenPreview() {
    MyFinanceTheme {
        val appState = rememberMyFinanceAppState()
        HomeScreenContent(
            appState = appState,
            currentTab = HomeTabKey.Dashboard,
            profilePicture = null,
            proPicChoice = null,
            windowAdaptiveInfo = currentWindowAdaptiveInfoV2(),
            onTabClick = {},
            onAddClick = {},
            onLogoutClick = {},
            onProPicClick = {},
            screenContent = {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Dashboard Content")
                }
            }
        )
    }
}

@Composable
private fun MainScaffold(
    appState: MyFinanceAppState,
    currentTab: HomeTabKey,
    profilePicture: Bitmap?,
    proPicChoice: String?,
    onAddClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onProPicClick: () -> Unit,
    screenContent: @Composable () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            snackbarHost = { SwipeableSnackbarHost(hostState = appState.snackbarHostState) },
            topBar = {
                var topBarCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
                // The start of the tab title, vertically centred, from the bottom left of the top bar.
                var tabTitlePosition by remember { mutableStateOf(Offset.Zero) }
                Box(modifier = Modifier.onPlaced { topBarCoordinates = it }) {
                    TopAppBar(
                        modifier = Modifier
                            .padding(start = 8.dp, end = 16.dp, top = 16.dp),
                        title = {
                            Column {
                                Text(
                                    text = stringResource(id = R.string.app_name),
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                TabTitle(
                                    modifier = Modifier.onGloballyPositioned { title ->
                                        topBarCoordinates?.let { topBar ->
                                            tabTitlePosition = topBar.localPositionOf(title, Offset(0f, title.size.height / 2f)) -
                                                Offset(0f, topBar.size.height.toFloat())
                                        }
                                    },
                                    currentTab = currentTab,
                                    incomesTitleProgress = { appState.incomesTitleProgress }
                                )
                            }
                        },
                        actions = {
                            FilledTonalIconButton(
                                modifier = Modifier.testTag("home_top_bar_action"),
                                onClick = if (currentTab == HomeTabKey.Profile)
                                    onLogoutClick
                                else
                                    onProPicClick,
                                shapes = IconButtonDefaults.shapes()
                            ) {
                                if (currentTab == HomeTabKey.Profile) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_logout_filled),
                                        contentDescription = stringResource(id = R.string.logout)
                                    )
                                } else {
                                    val painter = rememberProfilePicturePainter(proPicChoice, profilePicture)
                                    Image(
                                        painter = painter,
                                        contentDescription = stringResource(id = R.string.profile),
                                        modifier = Modifier
                                            .size(40.dp),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    )
                    if (currentTab == HomeTabKey.Budget) {
                        MovingIncomesTitle(
                            modifier = Modifier.align(Alignment.BottomStart),
                            progress = { appState.incomesTitleProgress },
                            target = { tabTitlePosition }
                        )
                    }
                }
            },
            floatingActionButton = {
                MediumFloatingActionButton(
                    modifier = Modifier.testTag("add_fab"),
                    onClick = onAddClick
                ) {
                    Icon(
                        painterResource(R.drawable.ic_add_filled),
                        contentDescription = stringResource(id = R.string.add)
                    )
                }
            }
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                screenContent()
            }
        }
    }
}

// Shared by the tab title and the incomes title, which ends exactly like it.
private val tabTitleStyle: TextStyle
    @Composable get() = MaterialTheme.typography.bodyMedium

/** The name of the tab. In the budget, the incomes title pushes it out and replaces it. */
@Composable
private fun TabTitle(
    currentTab: HomeTabKey,
    incomesTitleProgress: () -> Float,
    modifier: Modifier = Modifier,
) {
    val showIncomes by remember(currentTab) {
        derivedStateOf { currentTab == HomeTabKey.Budget && incomesTitleProgress() >= 1f }
    }
    Box(modifier = modifier.clipToBounds()) {
        Text(
            modifier = Modifier.graphicsLayer {
                val isPushed = currentTab == HomeTabKey.Budget && !showIncomes
                translationY = if (isPushed) -size.height * incomesTitleProgress() else 0f
            },
            text = stringResource(
                id = when (currentTab) {
                    HomeTabKey.Dashboard -> R.string.dashboard
                    HomeTabKey.Expenses -> R.string.expenses
                    HomeTabKey.Budget -> if (showIncomes) R.string.incomes else R.string.budget
                    HomeTabKey.Profile -> R.string.profile
                }
            ),
            style = tabTitleStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** The incomes title on its way from the top of the budget list, right below the top bar, to the [target]. */
@Composable
private fun MovingIncomesTitle(
    progress: () -> Float,
    target: () -> Offset,
    modifier: Modifier = Modifier,
) {
    val startStyle = MaterialTheme.typography.headlineSmall
    val endStyle = tabTitleStyle
    val startColor = MaterialTheme.colorScheme.onSurface
    val endColor = MaterialTheme.colorScheme.onSurfaceVariant
    BasicText(
        modifier = modifier
            // The list and the top bar already have this title.
            .clearAndSetSemantics {}
            .graphicsLayer {
                val fraction = progress()
                alpha = if (fraction > 0f && fraction < 1f) 1f else 0f
                translationX = target().x
                translationY = lerp(size.height, target().y + size.height / 2, fraction)
            },
        text = stringResource(R.string.incomes),
        // Unlike a scale, it also blends the letter spacing.
        style = lerp(startStyle, endStyle, progress()),
        color = { lerp(startColor, endColor, progress()) }
    )
}
