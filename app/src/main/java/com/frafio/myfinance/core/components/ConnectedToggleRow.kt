package com.frafio.myfinance.core.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.frafio.myfinance.core.theme.MyFinanceTheme

/** Connected toggle buttons of equal width, filling the available width, where exactly one of [options] is selected. */
@Composable
fun ConnectedToggleRow(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    ConnectedToggleRow(count = options.size, selectedIndex = selectedIndex, onSelect = onSelect, modifier = modifier) {
        Text(
            text = options[it],
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Visible
        )
    }
}

/** [option] draws the content of the button at an index. */
@Composable
fun ConnectedToggleRow(
    count: Int,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    option: @Composable (Int) -> Unit
) {
    ButtonGroup(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        overflowIndicator = { menuState ->
            ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
        }
    ) {
        repeat(count) { index ->
            customItem(
                {
                    FilledTonalToggleButton(
                        modifier = Modifier.weight(1f),
                        checked = index == selectedIndex,
                        onCheckedChange = {
                            if (index != selectedIndex) onSelect(index)
                        },
                        shapes = when (index) {
                            0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                            count - 1 -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                        },
                        content = { option(index) }
                    )
                },
                {}
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ConnectedToggleRowPreview() {
    MyFinanceTheme {
        ConnectedToggleRow(options = listOf("6M", "1Y", "2Y"), selectedIndex = 1, onSelect = {})
    }
}
