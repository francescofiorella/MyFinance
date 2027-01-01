package com.frafio.myfinance.core.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.util.lerp
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filter
import kotlin.math.ceil
import kotlin.math.roundToInt

/** Moves a text of a scrolling page to the top bar, where it becomes the subtitle, once it reaches the top of the page. */
@Stable
class DockingSubtitleState(internal val scrollState: ScrollState) {
    internal var page: LayoutCoordinates? = null

    // Where the text is in the page, however much this is scrolled.
    private var top by mutableIntStateOf(0)
    private var height by mutableIntStateOf(0)

    // The middle of the subtitle's height, from the bottom of the top bar.
    internal var target by mutableStateOf(Offset.Zero)

    /** The way from the top of the page to the bar. The page scrolls as much, so the text follows the finger. */
    private val distance: Float
        get() = height / 2f - target.y

    /** How much of its way to the top bar the text has made, from 0 to 1. */
    val progress: Float
        get() = if (height == 0) 0f else ((scrollState.value - top) / distance).coerceIn(0f, 1f)

    internal fun onTextPlaced(text: LayoutCoordinates) {
        top = page?.localPositionOf(text)?.y?.roundToInt() ?: return
        height = text.size.height
    }

    /** Scrolls to the nearest end of the movement whenever the page stops halfway, or back if it is too short. */
    internal suspend fun settle() {
        snapshotFlow { !scrollState.isScrollInProgress && progress > 0f && progress < 1f }
            .filter { it }
            .collectLatest {
                val end = top + ceil(distance).toInt()
                scrollState.animateScrollTo(if (progress >= 0.5f && end <= scrollState.maxValue) end else top)
            }
    }
}

@Composable
fun rememberDockingSubtitleState(): DockingSubtitleState {
    val scrollState = rememberScrollState()
    val state = remember(scrollState) { DockingSubtitleState(scrollState) }
    LaunchedEffect(state) { state.settle() }
    return state
}

/** Scrolls the page that contains the text of the [state]. */
fun Modifier.dockingSubtitleScroll(state: DockingSubtitleState): Modifier =
    verticalScroll(state.scrollState).onPlaced { state.page = it }

/** The text of the page that moves to the top bar, which draws it from then on. */
fun Modifier.dockingSubtitle(state: DockingSubtitleState): Modifier =
    onPlaced { state.onTextPlaced(it) }.graphicsLayer { alpha = if (state.progress > 0f) 0f else 1f }

/**
 * An [AppTopBar] right above a page, whose [subtitle] comes from there: [subtitleStyle] and [subtitleColor] are the ones it
 * has in the page, [inMotion]. The bar always has room for it, and the [title] rises to give it. Null shows only the title.
 */
@Composable
fun DockingSubtitleTopBar(
    title: String,
    subtitle: String?,
    subtitleStyle: TextStyle,
    subtitleColor: Color,
    state: DockingSubtitleState,
    onNavigationClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dockedStyle = MaterialTheme.typography.bodySmall.inMotion()
    val dockedColor = MaterialTheme.colorScheme.onSurfaceVariant
    val isDocked by remember(state) { derivedStateOf { state.progress >= 1f } }
    var barCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }

    Box(modifier = modifier.onPlaced { barCoordinates = it }) {
        AppTopBar(
            title = {
                RisingTitle(progress = { state.progress }) {
                    Text(text = title, maxLines = 1)
                    Text(
                        modifier = Modifier
                            .onGloballyPositioned { text ->
                                barCoordinates?.let { bar ->
                                    val middle = bar.localPositionOf(text, Offset(0f, text.size.height / 2f))
                                    state.target = Offset(0f, middle.y - bar.size.height)
                                }
                            }
                            // Until then, the page has it.
                            .then(if (isDocked) Modifier else Modifier.clearAndSetSemantics {})
                            .graphicsLayer { alpha = if (isDocked) 1f else 0f },
                        text = subtitle.orEmpty(),
                        style = dockedStyle,
                        color = dockedColor,
                        maxLines = 1
                    )
                }
            },
            onNavigationClick = onNavigationClick
        )
        if (subtitle != null) {
            MovingTitle(
                modifier = Modifier.align(Alignment.BottomCenter),
                text = subtitle,
                startStyle = subtitleStyle,
                startColor = subtitleColor,
                endStyle = dockedStyle,
                endColor = dockedColor,
                progress = { state.progress },
                target = { state.target }
            )
        }
    }
}

/** A title and a subtitle below it: at 0 the title is in the middle of the room for both, at 1 at the top. */
@Composable
private fun RisingTitle(progress: () -> Float, content: @Composable () -> Unit) {
    Layout(content = content) { measurables, constraints ->
        val (title, subtitle) = measurables.map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }
        val width = maxOf(title.width, subtitle.width)
        val height = title.height + subtitle.height
        layout(width, height) {
            title.place((width - title.width) / 2, lerp(subtitle.height / 2f, 0f, progress()).roundToInt())
            subtitle.place((width - subtitle.width) / 2, title.height)
        }
    }
}
