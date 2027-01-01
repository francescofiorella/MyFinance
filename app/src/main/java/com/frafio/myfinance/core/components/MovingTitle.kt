package com.frafio.myfinance.core.components

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.lerp
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextMotion
import androidx.compose.ui.util.lerp

/** This style for a text that changes size: its letters are not snapped to whole pixels, which would make them wobble. */
fun TextStyle.inMotion(): TextStyle = copy(textMotion = TextMotion.Animated)

/**
 * A title on its way from the top of a page, right below the top bar, to its place in the bar. It must be aligned to the
 * bottom of the bar; the [target] is where the middle of its height ends, from there, and [startX] where it starts from.
 * Shown only while it moves.
 * Both styles must be [inMotion], here and where the title rests, or its width would jump when it starts and stops.
 */
@Composable
fun MovingTitle(
    text: String,
    startStyle: TextStyle,
    startColor: Color,
    endStyle: TextStyle,
    endColor: Color,
    progress: () -> Float,
    target: () -> Offset,
    modifier: Modifier = Modifier,
    startX: () -> Float = { target().x },
) {
    // Recomposes only while the title moves, however much the page scrolls.
    val styleProgress by remember(progress) { derivedStateOf { progress() } }
    val textMeasurer = rememberTextMeasurer(cacheSize = 1)
    // Not the line height of the style: with a large font size, the text is taller than that.
    val startHeight = remember(textMeasurer, text, startStyle) { textMeasurer.measure(text, startStyle).size.height }
    BasicText(
        modifier = modifier
            // The page and the top bar already have this title.
            .clearAndSetSemantics {}
            .graphicsLayer {
                val fraction = progress()
                alpha = if (fraction > 0f && fraction < 1f) 1f else 0f
                translationX = lerp(startX(), target().x, fraction)
                // The middle moves at a steady pace, however the size changes.
                translationY = lerp(startHeight / 2f, target().y, fraction) + size.height / 2
            },
        text = text,
        // Unlike a scale, it also blends the weight and the letter spacing.
        style = lerp(startStyle, endStyle, styleProgress),
        color = { lerp(startColor, endColor, progress()) }
    )
}
