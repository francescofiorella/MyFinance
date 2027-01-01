package com.frafio.myfinance.core.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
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
    ConnectedPair(
        modifier = modifier,
        first = stringResource(id = R.string.monthly),
        second = stringResource(id = R.string.annual),
        selectedIndex = if (monthShown) 0 else 1,
        onSelect = { onMonthShownChange(it == 0) },
        tonal = tonal
    )
}

@Preview(showBackground = true)
@Composable
fun MonthlyAnnualTogglePreview() {
    MyFinanceTheme {
        MonthlyAnnualToggle(monthShown = true, onMonthShownChange = {})
    }
}
