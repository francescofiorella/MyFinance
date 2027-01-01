package com.frafio.myfinance.core.navigation

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.painter.Painter
import androidx.navigation3.runtime.NavKey
import com.frafio.myfinance.core.components.ImageSnackbarVisuals
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch

@Composable
fun rememberMyFinanceAppState(
    coroutineScope: CoroutineScope = rememberCoroutineScope(),
): MyFinanceAppState {
    val snackbarHostState = remember { SnackbarHostState() }
    val navigationState = rememberNavigationState(
        startKey = HomeTabKey.Dashboard,
        topLevelKeys = setOf(
            HomeTabKey.Dashboard,
            HomeTabKey.Expenses,
            HomeTabKey.Budget,
            HomeTabKey.Profile
        )
    )

    return remember(
        coroutineScope,
        snackbarHostState,
        navigationState
    ) {
        MyFinanceAppState(
            coroutineScope = coroutineScope,
            snackbarHostState = snackbarHostState,
            navigationState = navigationState
        )
    }
}

@Stable
class MyFinanceAppState(
    val coroutineScope: CoroutineScope,
    val snackbarHostState: SnackbarHostState,
    val navigationState: NavigationState
) {
    var showProgress by mutableStateOf(false)

    /** How far the incomes title is from its place in the budget list (0) to the top bar (1). To be read while drawing. */
    var incomesTitleProgress by mutableStateOf({ 0f })

    /** Where the middle of the incomes title ends in the top bar, from its bottom. */
    var incomesTitleTarget by mutableFloatStateOf(0f)

    private val _reselectEvent = MutableSharedFlow<NavKey>(replay = 0)
    val reselectEvent: SharedFlow<NavKey> = _reselectEvent.asSharedFlow()

    fun onReselect(key: NavKey) {
        coroutineScope.launch {
            _reselectEvent.emit(key)
        }
    }

    fun showSnackBar(
        message: String,
        actionText: String? = null,
        actionFun: () -> Unit = {},
        dismissFun: () -> Unit = {}
    ) {
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = actionText,
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                actionFun()
            } else {
                dismissFun()
            }
        }
    }

    fun showSnackBar(message: String, image: @Composable () -> Painter) {
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(ImageSnackbarVisuals(message, image))
        }
    }
}
