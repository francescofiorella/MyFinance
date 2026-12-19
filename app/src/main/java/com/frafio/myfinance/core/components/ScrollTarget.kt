package com.frafio.myfinance.core.components

import androidx.compose.runtime.snapshotFlow
import com.frafio.myfinance.core.data.model.Transaction
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

internal const val SCROLL_TARGET_TIMEOUT_MS = 500L

/**
 * The index of the first transaction whose id starts with [id], or null without one. Waits briefly for it to arrive:
 * right after a save, the list may not contain it yet.
 */
suspend fun awaitScrollTarget(id: String, transactions: () -> List<Transaction>): Int? {
    val index = withTimeoutOrNull(SCROLL_TARGET_TIMEOUT_MS) {
        snapshotFlow { transactions().indexOfFirst { it.id.startsWith(id) } }.first { it != -1 }
    }
    // Not found: still wait for a list to scroll.
    if (index == null) snapshotFlow(transactions).first { it.isNotEmpty() }
    return index
}
