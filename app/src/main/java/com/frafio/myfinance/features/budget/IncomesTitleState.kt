package com.frafio.myfinance.features.budget

import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filter
import kotlin.math.ceil

private const val INCOMES_TITLE_INDEX = 1

/** Moves the incomes title of the list to the top bar, where the middle of its height ends at [target], from the bottom. */
@Stable
internal class IncomesTitleState(private val listState: LazyListState, private val target: () -> Float) {
    /** The height of the title in the list. */
    var height by mutableIntStateOf(0)

    /** The way from the top of the list to the top bar. The list scrolls as much, so the title follows the finger. */
    private val distance: Float
        get() = height / 2f - target()

    /** How much of its way to the top bar the title has made, from 0 to 1. */
    val progress: Float by derivedStateOf {
        scrolled()?.let { (it / distance).coerceIn(0f, 1f) }
            ?: if (listState.firstVisibleItemIndex > INCOMES_TITLE_INDEX) 1f else 0f
    }

    /** How far the title is past the top of the list. Its way may end after it has left, so the item below also tells it. */
    private fun scrolled(): Int? {
        if (height == 0) return null
        val items = listState.layoutInfo.visibleItemsInfo
        return items.find { it.index == INCOMES_TITLE_INDEX }?.let { -it.offset }
            ?: items.find { it.index == INCOMES_TITLE_INDEX + 1 }?.let { height - it.offset }
    }

    /** Scrolls to the nearest end of the movement whenever the list stops halfway, or back if it is too short. */
    suspend fun settle() {
        snapshotFlow { !listState.isScrollInProgress && progress > 0f && progress < 1f }
            .filter { it }
            .collectLatest {
                val scrolled = scrolled() ?: return@collectLatest
                val missing = distance - scrolled
                val layout = listState.layoutInfo
                val last = layout.visibleItemsInfo.last()
                val canComplete = last.index < layout.totalItemsCount - 1 ||
                    last.offset + last.size - layout.viewportEndOffset >= missing
                listState.animateScrollBy(if (canComplete && missing <= scrolled) ceil(missing) else -scrolled.toFloat())
            }
    }
}
