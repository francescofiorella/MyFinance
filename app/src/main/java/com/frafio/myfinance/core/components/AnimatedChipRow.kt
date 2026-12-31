package com.frafio.myfinance.core.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp

/** A chip of an [AnimatedChipRow]; its [key] must be unique in the row. */
class ChipItem(val key: String, val content: @Composable () -> Unit)

/** A scrolling row of chips that fade in and out, while the others slide to make room or to fill the gap. */
@Composable
fun AnimatedChipRow(chips: List<ChipItem>, modifier: Modifier = Modifier) {
    val listState = rememberLazyListState()
    val fadeSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val slideSpec = MaterialTheme.motionScheme.fastSpatialSpec<IntOffset>()

    // By default the row keeps its first chip in place, hiding the ones added before it.
    DisposableEffect(chips.map { it.key }) {
        if (!listState.canScrollBackward) listState.requestScrollToItem(0)
        onDispose {}
    }

    LazyRow(
        modifier = modifier,
        state = listState,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items(items = chips, key = { it.key }) { chip ->
            Box(modifier = Modifier.animateItem(fadeSpec, slideSpec, fadeSpec)) { chip.content() }
        }
    }
}
