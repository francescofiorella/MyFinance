package com.frafio.myfinance.core.data.model

import androidx.annotation.StringRes
import com.frafio.myfinance.core.data.enums.db.FinanceCode

/** [itemId] is the id of the item that was added or edited. */
data class FinanceResult(private val result: FinanceCode, val itemId: String? = null) {
    val code: Int = result.code
    @StringRes val messageRes: Int = result.messageRes
}

data class DeleteLabelResult(
    val financeResult: FinanceResult,
    val affectedExpenses: List<Expense> = emptyList(),
    val icon: CustomIcon? = null
)
