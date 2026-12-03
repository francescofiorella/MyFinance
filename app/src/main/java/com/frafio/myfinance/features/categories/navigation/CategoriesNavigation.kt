package com.frafio.myfinance.features.categories.navigation

import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.frafio.myfinance.core.navigation.MyFinanceAppState
import com.frafio.myfinance.core.navigation.RootKey
import com.frafio.myfinance.features.categories.CategoriesScreen
import com.frafio.myfinance.features.categories.CategoriesViewModel

fun EntryProviderScope<NavKey>.categoriesEntry(
    appState: MyFinanceAppState,
    onBackClick: () -> Unit,
    onManageClick: () -> Unit,
    onCategoryClick: (RootKey.CategoryDetail) -> Unit
) {
    entry<RootKey.Categories> {
        val viewModel: CategoriesViewModel = hiltViewModel()
        CategoriesScreen(
            appState = appState,
            viewModel = viewModel,
            onBackClick = onBackClick,
            onManageClick = onManageClick,
            onCategoryClick = { categoryId, period, annual ->
                onCategoryClick(RootKey.CategoryDetail(categoryId, period.year, period.monthValue, annual))
            }
        )
    }
}
