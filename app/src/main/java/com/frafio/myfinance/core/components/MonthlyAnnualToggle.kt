package com.frafio.myfinance.core.components

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.frafio.myfinance.R
import com.frafio.myfinance.core.theme.MyFinanceTheme

/** Connected Monthly / Annual toggle buttons; [tonal] uses filled tonal buttons instead of the standard ones. */
@Composable
fun MonthlyAnnualToggle(
    monthShown: Boolean,
    onMonthShownChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    tonal: Boolean = false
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
                PeriodToggleButton(
                    tonal = tonal,
                    checked = monthShown,
                    onCheckedChange = { onMonthShownChange(true) },
                    shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
                    text = stringResource(id = R.string.monthly)
                )
            },
            {}
        )
        customItem(
            {
                PeriodToggleButton(
                    tonal = tonal,
                    checked = !monthShown,
                    onCheckedChange = { onMonthShownChange(false) },
                    shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
                    text = stringResource(id = R.string.annual)
                )
            },
            {}
        )
    }
}

@Composable
private fun PeriodToggleButton(
    tonal: Boolean,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    shapes: ToggleButtonShapes,
    text: String
) {
    val content: @Composable RowScope.() -> Unit = {
        Text(
            text = text,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Visible
        )
    }
    if (tonal) {
        FilledTonalToggleButton(checked = checked, onCheckedChange = onCheckedChange, shapes = shapes, content = content)
    } else {
        ToggleButton(checked = checked, onCheckedChange = onCheckedChange, shapes = shapes, content = content)
    }
}

@Preview(showBackground = true)
@Composable
fun MonthlyAnnualTogglePreview() {
    MyFinanceTheme {
        MonthlyAnnualToggle(monthShown = true, onMonthShownChange = {})
    }
}
