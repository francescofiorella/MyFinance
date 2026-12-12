package com.frafio.myfinance.features.profile.navigation

import android.graphics.Bitmap
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.frafio.myfinance.R
import com.frafio.myfinance.core.data.model.User
import com.frafio.myfinance.features.profile.ProfileScreen
import com.frafio.myfinance.features.profile.ProfileUiEvent
import com.frafio.myfinance.features.profile.ProfileViewModel
import com.frafio.myfinance.core.navigation.MyFinanceAppState
import com.frafio.myfinance.core.navigation.HomeTabKey
import kotlinx.coroutines.launch

fun EntryProviderScope<NavKey>.profileEntry(
    appState: MyFinanceAppState,
    initialUser: User? = null,
    profilePicture: Bitmap? = null,
    onManageLabels: () -> Unit,
    onManageCategories: () -> Unit,
    onChangePassword: () -> Unit,
    onCredits: () -> Unit
) {
    entry<HomeTabKey.Profile> {
        val viewModel: ProfileViewModel = hiltViewModel()
        val coroutineScope = rememberCoroutineScope()

        val fnUpdatedString = stringResource(id = R.string.full_name_updated)
        val undoString = stringResource(id = R.string.undo)

        LaunchedEffect(appState.reselectEvent) {
            appState.reselectEvent.collect { key ->
                if (key == HomeTabKey.Profile) {
                    viewModel.scrollToTop()
                }
            }
        }

        val resources = LocalResources.current
        LaunchedEffect(viewModel.uiEvents) {
            viewModel.uiEvents.collect { event ->
                when (event) {
                    is ProfileUiEvent.ShowSnackBar -> {
                        coroutineScope.launch {
                            appState.showSnackBar(
                                resources.getString(event.messageRes),
                                event.actionText,
                                event.actionFun,
                                event.dismissFun
                            )
                        }
                    }

                    is ProfileUiEvent.FullNameUpdated -> {
                        coroutineScope.launch {
                            appState.showSnackBar(
                                fnUpdatedString,
                                undoString,
                                {
                                    viewModel.editFullName(event.previousFullName, notify = false)
                                }
                            )
                        }
                    }
                }
            }
        }

        ProfileScreen(
            viewModel = viewModel,
            initialUser = initialUser,
            initialProfilePicture = profilePicture,
            onManageLabels = onManageLabels,
            onManageCategories = onManageCategories,
            onChangePassword = onChangePassword,
            onCredits = onCredits
        )
    }
}
