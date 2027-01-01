package com.frafio.myfinance.core.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.frafio.myfinance.core.theme.MyFinanceTheme

/**
 * Two connected toggle buttons, as wide as their text; [selectedIndex] is null when neither is selected.
 * [tonal] uses filled tonal buttons instead of the standard ones, [equalWidth] makes both as wide as the longer text.
 */
@Composable
fun ConnectedPair(
    first: String,
    second: String,
    selectedIndex: Int?,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    secondModifier: Modifier = Modifier,
    enabled: Boolean = true,
    tonal: Boolean = false,
    equalWidth: Boolean = false
) {
    ButtonGroup(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        overflowIndicator = { menuState ->
            ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
        }
    ) {
        customItem(
            {
                PairButton(
                    text = first,
                    widthText = if (equalWidth) second else null,
                    checked = selectedIndex == 0,
                    onClick = { onSelect(0) },
                    shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
                    enabled = enabled,
                    tonal = tonal
                )
            },
            {}
        )
        customItem(
            {
                PairButton(
                    modifier = secondModifier,
                    text = second,
                    widthText = if (equalWidth) first else null,
                    checked = selectedIndex == 1,
                    onClick = { onSelect(1) },
                    shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
                    enabled = enabled,
                    tonal = tonal
                )
            },
            {}
        )
    }
}

@Composable
private fun PairButton(
    text: String,
    widthText: String?,
    checked: Boolean,
    onClick: () -> Unit,
    shapes: ToggleButtonShapes,
    enabled: Boolean,
    tonal: Boolean,
    modifier: Modifier = Modifier
) {
    val content: @Composable RowScope.() -> Unit = {
        Box(contentAlignment = Alignment.Center) {
            if (widthText != null) {
                // Invisible, only for its width.
                PairText(text = widthText, modifier = Modifier.alpha(0f).clearAndSetSemantics {})
            }
            PairText(text = text)
        }
    }
    if (tonal) {
        FilledTonalToggleButton(modifier = modifier, checked = checked, onCheckedChange = { onClick() }, shapes = shapes, enabled = enabled, content = content)
    } else {
        ToggleButton(modifier = modifier, checked = checked, onCheckedChange = { onClick() }, shapes = shapes, enabled = enabled, content = content)
    }
}

@Composable
private fun PairText(text: String, modifier: Modifier = Modifier) {
    Text(
        modifier = modifier,
        text = text,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Visible
    )
}

@Preview(showBackground = true)
@Composable
fun ConnectedPairPreview() {
    MyFinanceTheme {
        ConnectedPair(first = "Expense", second = "Income", selectedIndex = 0, onSelect = {})
    }
}
