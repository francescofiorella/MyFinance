package com.frafio.myfinance.features.expenses.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.frafio.myfinance.R
import com.frafio.myfinance.core.components.AnimatedChipRow
import com.frafio.myfinance.core.components.ChipItem
import com.frafio.myfinance.core.components.CustomIconImage
import com.frafio.myfinance.core.data.enums.db.FirestoreEnums
import com.frafio.myfinance.core.data.model.CustomIcon
import com.frafio.myfinance.core.data.model.ExpenseCategories
import com.frafio.myfinance.core.theme.MyFinanceTheme
import java.time.LocalDate

@Composable
fun FilterChipBar(
    modifier: Modifier = Modifier,
    categories: List<Int>,
    labels: List<String>,
    labelIcons: Map<String, CustomIcon> = emptyMap(),
    dateFilter: Pair<LocalDate, LocalDate>?,
    getDateLabel: (LocalDate, LocalDate) -> String,
    onCategoryRemoved: (Int) -> Unit,
    onLabelRemoved: (String) -> Unit,
    onDateRemoved: () -> Unit
) {
    val chips = buildList {
        labels.forEach { label ->
            add(ChipItem(key = "label_$label") {
                FilterInputChip(
                    text = label,
                    icon = R.drawable.ic_sell_filled,
                    customIcon = labelIcons[label],
                    onDismiss = { onLabelRemoved(label) }
                )
            })
        }
        dateFilter?.let {
            add(ChipItem(key = "date") {
                FilterInputChip(
                    text = getDateLabel(it.first, it.second),
                    icon = R.drawable.ic_today_filled,
                    onDismiss = onDateRemoved
                )
            })
        }
        categories.forEach { categoryId ->
            add(ChipItem(key = "category_$categoryId") {
                FilterInputChip(
                    text = stringResource(id = ExpenseCategories.get(categoryId).nameRes),
                    icon = ExpenseCategories.get(categoryId).iconRes,
                    onDismiss = { onCategoryRemoved(categoryId) }
                )
            })
        }
    }
    AnimatedChipRow(chips = chips, modifier = modifier)
}

@Composable
private fun FilterInputChip(
    modifier: Modifier = Modifier,
    text: String,
    @DrawableRes icon: Int,
    customIcon: CustomIcon? = null,
    onDismiss: () -> Unit
) {
    InputChip(
        modifier = modifier,
        label = {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        leadingIcon = {
            CustomIconImage(
                icon = customIcon,
                defaultRes = icon,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                size = InputChipDefaults.IconSize
            )
        },
        trailingIcon = {
            Icon(
                modifier = Modifier
                    .clickable(
                        role = Role.Button,
                        onClick = onDismiss
                    )
                    .size(InputChipDefaults.IconSize),
                painter = painterResource(id = R.drawable.ic_close_filled),
                contentDescription = stringResource(id = R.string.remove_item, text),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        onClick = { },
        selected = false
    )
}

@Preview(showBackground = true)
@Composable
fun FilterChipBarPreview() {
    MyFinanceTheme {
        FilterChipBar(
            modifier = Modifier.padding(horizontal = 8.dp),
            categories = listOf(
                FirestoreEnums.CATEGORIES.HOUSING.value,
                FirestoreEnums.CATEGORIES.GROCERIES.value,
                FirestoreEnums.CATEGORIES.PERSONAL_CARE.value
            ),
            labels = listOf("Label 1", "Label 2"),
            dateFilter = Pair(LocalDate.now().minusDays(7), LocalDate.now()),
            getDateLabel = { _, _ -> "Last 7 days" },
            onCategoryRemoved = {},
            onLabelRemoved = {},
            onDateRemoved = {}
        )
    }
}
