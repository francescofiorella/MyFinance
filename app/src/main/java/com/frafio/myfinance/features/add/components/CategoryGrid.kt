package com.frafio.myfinance.features.add.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.frafio.myfinance.core.components.GridTile
import com.frafio.myfinance.core.data.model.ExpenseCategories
import com.frafio.myfinance.core.theme.MyFinanceTheme

private const val Columns = 3

/** Every category, to pick one with a tap; [category] is the id of the selected one. */
@Composable
fun CategoryGrid(
    category: Int,
    onCategorySelected: (Int) -> Unit,
    error: String?,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
    ) {
        // Above the tiles, where the keyboard doesn't cover it.
        FormError(
            error = error,
            makesRoom = true,
            contentPadding = PaddingValues(bottom = 8.dp)
        )
        Column(
            modifier = Modifier.selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ExpenseCategories.all.chunked(Columns).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { item ->
                        GridTile(
                            modifier = Modifier.weight(1f),
                            text = stringResource(item.nameRes),
                            onClick = { onCategorySelected(item.id) },
                            enabled = enabled,
                            selected = item.id == category,
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Icon(
                                modifier = Modifier.padding(vertical = 16.dp),
                                painter = painterResource(item.iconRes),
                                contentDescription = null
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun CategoryGridPreview() {
    MyFinanceTheme {
        CategoryGrid(category = ExpenseCategories.all.first().id, onCategorySelected = {}, error = null, enabled = true)
    }
}
