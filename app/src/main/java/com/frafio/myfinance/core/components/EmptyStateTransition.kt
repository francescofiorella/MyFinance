package com.frafio.myfinance.core.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

/** Fades between a screen's content and its empty view. A null [isEmpty] means loading, which is never faded. */
@Composable
fun EmptyStateTransition(
    isEmpty: Boolean?,
    modifier: Modifier = Modifier,
    content: @Composable (isEmpty: Boolean?) -> Unit
) {
    val fadeSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    AnimatedContent(
        targetState = isEmpty,
        modifier = modifier,
        transitionSpec = {
            if (initialState == null || targetState == null) {
                EnterTransition.None togetherWith ExitTransition.None
            } else {
                fadeIn(fadeSpec) togetherWith fadeOut(fadeSpec)
            } using null
        },
        contentAlignment = Alignment.TopCenter,
        label = "emptyState"
    ) {
        // AnimatedContent would stretch the content to its own size.
        Box(contentAlignment = Alignment.TopCenter) { content(it) }
    }
}
