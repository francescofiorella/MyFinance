package com.frafio.myfinance.core.components

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.lerp
import androidx.compose.ui.util.lerp

/**
 * A title on its way from the top of a page, right below the top bar, to its place in the bar. It must be aligned to the
 * bottom of the bar; the [target] is where the middle of its height ends, from there. Shown only while it moves.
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
) {
    BasicText(
        modifier = modifier
            // The page and the top bar already have this title.
            .clearAndSetSemantics {}
            .graphicsLayer {
                val fraction = progress()
                alpha = if (fraction > 0f && fraction < 1f) 1f else 0f
                translationX = target().x
                // The middle moves at a steady pace, however the size changes.
                translationY = lerp(startStyle.lineHeight.toPx() / 2, target().y, fraction) + size.height / 2
            },
        text = text,
        // Unlike a scale, it also blends the weight and the letter spacing.
        style = lerp(startStyle, endStyle, progress()),
        color = { lerp(startColor, endColor, progress()) }
    )
}
