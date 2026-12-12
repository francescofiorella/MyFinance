package com.frafio.myfinance.features.credits.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.frafio.myfinance.core.navigation.MyFinanceAppState
import com.frafio.myfinance.core.navigation.RootKey
import com.frafio.myfinance.features.credits.CreditsScreen

fun EntryProviderScope<NavKey>.creditsEntry(
    appState: MyFinanceAppState,
    onBackClick: () -> Unit
) {
    entry<RootKey.Credits> {
        CreditsScreen(appState = appState, onBackClick = onBackClick)
    }
}
