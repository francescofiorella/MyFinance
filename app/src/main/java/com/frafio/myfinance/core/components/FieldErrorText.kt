package com.frafio.myfinance.core.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier

/** The [error] of a text field, drawn over its bottom edge; it fades in and out, along with the colors of the field. */
@Composable
fun FieldErrorText(error: String?, modifier: Modifier = Modifier, maxLines: Int = Int.MAX_VALUE) {
    // Keeps the text while it fades out.
    var shownError by remember { mutableStateOf("") }
    if (error != null) {
        shownError = error
    }
    val fadeSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()

    AnimatedVisibility(
        visible = error != null,
        modifier = modifier,
        enter = fadeIn(fadeSpec),
        exit = fadeOut(fadeSpec)
    ) {
        Text(
            text = shownError,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
            maxLines = maxLines
        )
    }
}
