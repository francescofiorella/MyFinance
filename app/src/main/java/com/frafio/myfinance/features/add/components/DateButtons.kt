package com.frafio.myfinance.features.add.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.frafio.myfinance.R
import com.frafio.myfinance.core.components.ConnectedPair
import com.frafio.myfinance.core.theme.MyFinanceTheme
import com.frafio.myfinance.core.utils.dateToExtendedString
import java.time.LocalDate

/** Today, yesterday, or a third button that opens the calendar and shows any other [date]. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DateButtons(
    date: LocalDate,
    today: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    onOtherDateClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    val yesterday = today.minusDays(1)
    val isOtherDate = date != today && date != yesterday

    // Without the extra space around small buttons, which would widen the gaps; they stay as easy to tap.
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
        FlowRow(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ConnectedPair(
                first = stringResource(R.string.today),
                second = stringResource(R.string.yesterday),
                selectedIndex = when (date) {
                    today -> 0
                    yesterday -> 1
                    else -> null
                },
                onSelect = { index -> onDateSelected(if (index == 0) today else yesterday) },
                enabled = enabled,
                tonal = true,
                equalWidth = true
            )
            FilledTonalToggleButton(
                checked = isOtherDate,
                onCheckedChange = { onOtherDateClick() },
                shapes = ToggleButtonShapes(
                    shape = ToggleButtonDefaults.shape,
                    pressedShape = ToggleButtonDefaults.pressedShape,
                    checkedShape = ToggleButtonDefaults.shape
                ),
                enabled = enabled
            ) {
                Icon(
                    modifier = Modifier.size(ToggleButtonDefaults.IconSize),
                    painter = painterResource(R.drawable.ic_today_filled),
                    contentDescription = null
                )
                Spacer(modifier = Modifier.width(ToggleButtonDefaults.IconSpacing))
                Text(
                    text = if (isOtherDate) dateToExtendedString(date) else stringResource(R.string.other_date),
                    maxLines = 1
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun DateButtonsPreview() {
    MyFinanceTheme {
        DateButtons(
            date = LocalDate.of(2026, 5, 29),
            today = LocalDate.of(2026, 5, 29),
            onDateSelected = {},
            onOtherDateClick = {},
            enabled = true
        )
    }
}
