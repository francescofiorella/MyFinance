package com.frafio.myfinance.features.add.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.frafio.myfinance.R
import com.frafio.myfinance.core.theme.MyFinanceTheme

/**
 * The [error] of a field of the form, after an icon. It fades in and out, along with the colors of the field;
 * with [makesRoom] it also pushes down what follows, unless its space is always there.
 */
@Composable
fun FormError(
    error: String?,
    modifier: Modifier = Modifier,
    makesRoom: Boolean = false,
    contentPadding: PaddingValues = PaddingValues()
) {
    // Keeps the text while it fades out.
    var shownError by remember { mutableStateOf("") }
    if (error != null) {
        shownError = error
    }
    val fadeSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val sizeSpec = MaterialTheme.motionScheme.fastSpatialSpec<IntSize>()

    AnimatedVisibility(
        visible = error != null,
        modifier = modifier,
        enter = if (makesRoom) fadeIn(fadeSpec) + expandVertically(sizeSpec) else fadeIn(fadeSpec),
        exit = if (makesRoom) fadeOut(fadeSpec) + shrinkVertically(sizeSpec) else fadeOut(fadeSpec)
    ) {
        Row(
            modifier = Modifier.padding(contentPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                modifier = Modifier.size(16.dp),
                painter = painterResource(R.drawable.ic_error_filled),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
            Text(
                text = shownError,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun FormErrorPreview() {
    MyFinanceTheme {
        FormError(error = "Pick a category")
    }
}
