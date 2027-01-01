package com.frafio.myfinance.core.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.unit.dp
import com.frafio.myfinance.core.data.enums.db.FirestoreEnums
import com.frafio.myfinance.core.data.model.Transaction
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

/** The space at the end of a tab, where the add button floats. */
internal val AddButtonSpace = 112.dp

/** The space at the end of a tab: [AddButtonSpace], or only a margin when the add button doesn't float there. */
internal val LocalTabBottomSpace = staticCompositionLocalOf { AddButtonSpace }

internal const val SCROLL_TARGET_TIMEOUT_MS = 500L
private const val SCROLL_DURATION_MS = 400

// Farther targets are first approached with a jump.
private const val MAX_ANIMATED_ITEMS = 30

/** Asks to show the entry with [entryId] in the group of the total with [totalId], or only the total. */
data class ScrollRequest(val totalId: String, val entryId: String? = null)

data class ScrollTarget(val index: Int, val headerIndex: Int)

/**
 * Where the requested entry is, or only its total without the entry, or null without both. Waits briefly for the
 * entry to arrive: right after a save, the list may not contain it yet, or still have it in its previous group.
 */
suspend fun awaitScrollTarget(request: ScrollRequest, transactions: () -> List<Transaction>): ScrollTarget? {
    val target = withTimeoutOrNull(SCROLL_TARGET_TIMEOUT_MS.milliseconds) {
        snapshotFlow { transactions().findTarget(request) }.first { it != null }
    }
    // Not found: still wait for a list to scroll.
    return target ?: snapshotFlow(transactions).first { it.isNotEmpty() }.findTarget(request.copy(entryId = null))
}

private fun List<Transaction>.findTarget(request: ScrollRequest): ScrollTarget? {
    val totalIndex = indexOfFirst { it.id == request.totalId }
    if (totalIndex == -1) return null
    if (request.entryId == null) return ScrollTarget(totalIndex, totalIndex)
    val entryPosition = drop(totalIndex + 1)
        .takeWhile { it.category != FirestoreEnums.CATEGORIES.TOTAL.value }
        .indexOfFirst { it.id == request.entryId }
    return if (entryPosition == -1) null else ScrollTarget(totalIndex + 1 + entryPosition, totalIndex)
}

/**
 * Scrolls until the item at [headerIndex] is on top, or the one at [index] if it wouldn't be visible that way.
 * Without enough items below, it goes to the end of the list, or doesn't move if both are already visible.
 * The last [coveredBottom] pixels don't count as visible.
 *
 * Unlike `animateScrollToItem`, it slows down before the end of the list and lets the other items animate.
 */
suspend fun LazyListState.animateScrollToEntry(index: Int, headerIndex: Int = index, coveredBottom: Int = 0) {
    // The latest items may not be laid out yet.
    withFrameNanos {}
    if (layoutInfo.visibleItemsInfo.isEmpty()) return
    val visibleEnd = layoutInfo.viewportEndOffset - coveredBottom
    val isVisible = offsetOf(headerIndex) >= layoutInfo.viewportStartOffset && offsetOf(index + 1) <= visibleEnd
    if (isVisible && offsetOf(headerIndex) > distanceToEnd()) return

    try {
        val target = topTarget(index, headerIndex, coveredBottom)
        if (abs(target - firstVisibleItemIndex) > MAX_ANIMATED_ITEMS) {
            scrollToItem(if (target > firstVisibleItemIndex) target - MAX_ANIMATED_ITEMS else target + MAX_ANIMATED_ITEMS)
        }
        scroll {
            var done = 0f
            animate(0f, 1f, animationSpec = tween(SCROLL_DURATION_MS, easing = FastOutSlowInEasing)) { progress, _ ->
                if (progress > done) {
                    val distance = distanceTo(topTarget(index, headerIndex, coveredBottom))
                    scrollBy(distance * (progress - done) / (1f - done))
                    done = progress
                }
            }
        }
        // The distance is estimated while the target is off screen: with the animations off it may be wrong.
        val finalTarget = topTarget(index, headerIndex, coveredBottom)
        if (distanceTo(finalTarget).roundToInt() != 0) scrollToItem(finalTarget)
    } catch (_: CancellationException) {
        // A touch stops the scroll, not the caller.
        currentCoroutineContext().ensureActive()
    }
}

private fun LazyListState.topTarget(index: Int, headerIndex: Int, coveredBottom: Int): Int {
    val height = layoutInfo.viewportEndOffset - coveredBottom
    return if (offsetOf(index + 1) - offsetOf(headerIndex) <= height) headerIndex else index
}

private fun LazyListState.distanceTo(index: Int): Float = minOf(offsetOf(index), distanceToEnd())

private fun LazyListState.distanceToEnd(): Float =
    offsetOf(layoutInfo.totalItemsCount) - layoutInfo.viewportEndOffset

/** The distance of the item at [index] from the top of the list, estimated when it is off screen. */
private fun LazyListState.offsetOf(index: Int): Float {
    val items = layoutInfo.visibleItemsInfo
    val averageSize = items.sumOf { it.size }.toFloat() / items.size
    val first = items.first()
    val last = items.last()
    return when {
        index < first.index -> first.offset - averageSize * (first.index - index)
        index > last.index -> last.offset + last.size + averageSize * (index - last.index - 1)
        else -> items[index - first.index].offset.toFloat()
    }
}
