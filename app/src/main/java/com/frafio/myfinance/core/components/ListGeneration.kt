package com.frafio.myfinance.core.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.frafio.myfinance.core.data.enums.db.FirestoreEnums
import com.frafio.myfinance.core.data.model.Transaction

/**
 * A number that changes when the [transactions] are replaced in bulk (first load, filters, large syncs).
 * As the `key` of a LazyColumn it rebuilds the list, so that only small changes animate its items.
 */
@Composable
fun rememberListGeneration(transactions: List<Transaction>): Int {
    val tracker = remember { ListGenerationTracker() }
    return remember(transactions) { tracker.generationOf(transactions) }
}

private class ListGenerationTracker {
    private var ids = emptyList<String>()
    private var generation = 0

    fun generationOf(transactions: List<Transaction>): Int {
        val newIds = transactions
            .filter { it.category != FirestoreEnums.CATEGORIES.TOTAL.value && it.category != FirestoreEnums.CATEGORIES.JOLLY.value }
            .map { it.id }
        if (!isSmallListChange(ids, newIds)) generation++
        ids = newIds
        return generation
    }
}

/**
 * True when at most one id was added and one removed, as deleting from a full page also brings in the next one.
 * Loading more pages counts as small too: rebuilding the list would stop the scroll.
 */
internal fun isSmallListChange(old: List<String>, new: List<String>): Boolean {
    val isNextPage = old.isNotEmpty() && new.size >= old.size && new.subList(0, old.size) == old
    return isNextPage || ((new.toSet() - old.toSet()).size <= 1 && (old.toSet() - new.toSet()).size <= 1)
}
