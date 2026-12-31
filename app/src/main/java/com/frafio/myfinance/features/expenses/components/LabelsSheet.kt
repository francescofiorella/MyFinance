package com.frafio.myfinance.features.expenses.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.frafio.myfinance.R
import com.frafio.myfinance.core.components.AppBottomSheet
import com.frafio.myfinance.core.components.CustomIconImage
import com.frafio.myfinance.core.components.SheetDialog
import com.frafio.myfinance.core.data.model.CustomIcon
import com.frafio.myfinance.core.data.model.Expense
import com.frafio.myfinance.core.data.model.ExpenseCategories
import com.frafio.myfinance.core.theme.MyFinanceTheme
import kotlinx.coroutines.launch

private const val SHORT_LIST_SIZE = 4

// Not a String, which could be the name of a label.
private const val SHOW_ALL_KEY = 0

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LabelsSheet(
    show: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    expense: Expense? = null,
    labels: List<String> = listOf(),
    labelIcons: Map<String, CustomIcon> = emptyMap(),
    selectedLabels: List<String> = listOf(),
    onLabelCheckedChanged: (String, Boolean) -> Unit,
) {
    @DrawableRes val icon = if (expense != null)
        ExpenseCategories.get(expense.category).iconRes
    else
        R.drawable.ic_sell_filled
    val title = expense?.name ?: stringResource(id = R.string.labels)
    val dialogLabel = expense?.getDateString() ?: stringResource(id = R.string.select)
    val labelFirst = expense == null
    val endContent = expense?.getPriceString()
    val sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden)
    val scope = rememberCoroutineScope()

    AppBottomSheet(
        show = show,
        onDismiss = onDismiss,
        sheetState = sheetState
    ) {
        SheetDialog(
            modifier = modifier,
            icon = icon,
            label = dialogLabel,
            title = title,
            labelFirst = labelFirst,
            endContent = endContent
        ) {
            // The selected ones first. Kept while the sheet is open, so that ticking a label doesn't move the rows.
            val [selected, others] = remember(labels.toSet()) {
                labels.partition { it in (expense?.labels ?: selectedLabels) }
            }
            val orderedLabels = selected + others
            var showAll by remember { mutableStateOf(false) }
            val visibleLabels = if (showAll) orderedLabels else orderedLabels.take(maxOf(SHORT_LIST_SIZE, selected.size))

            LazyColumn {
                itemsIndexed(
                    items = visibleLabels,
                    key = { _, label -> label }
                ) { index, label ->
                    LabelItem(
                        label = label,
                        icon = labelIcons[label],
                        initialSelected = expense?.labels?.contains(label)
                            ?: selectedLabels.contains(label),
                        onLabelCheckedChanged = onLabelCheckedChanged,
                        index = index,
                        count = visibleLabels.size
                    )
                }
                if (visibleLabels.size < orderedLabels.size) {
                    item(key = SHOW_ALL_KEY, contentType = SHOW_ALL_KEY) {
                        FilledTonalButton(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .padding(top = 8.dp)
                                .height(56.dp),
                            onClick = {
                                showAll = true
                                scope.launch { sheetState.expand() }
                            },
                            shapes = ButtonDefaults.shapes()
                        ) {
                            Text(text = stringResource(id = R.string.show_all_labels))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LabelItem(
    modifier: Modifier = Modifier,
    label: String,
    icon: CustomIcon?,
    initialSelected: Boolean,
    onLabelCheckedChanged: (String, Boolean) -> Unit,
    index: Int,
    count: Int
) {
    var checked by remember(label, initialSelected) {
        mutableStateOf(initialSelected)
    }
    // The spec that SegmentedListItem uses for its own colors.
    val colorSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Color>()
    val iconContainerColor by animateColorAsState(
        targetValue = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer,
        animationSpec = colorSpec,
        label = "icon_container"
    )
    val iconColor by animateColorAsState(
        targetValue = if (checked) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer,
        animationSpec = colorSpec,
        label = "icon_content"
    )

    SegmentedListItem(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = if (index == count - 1) 0.dp else 2.dp),
        checked = checked,
        onCheckedChange = {
            onLabelCheckedChanged(label, it)
            checked = it
        },
        colors = ListItemDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        shapes = ListItemDefaults.segmentedShapes(
            index = index,
            count = count
        ),
        leadingContent = {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(iconContainerColor),
                contentAlignment = Alignment.Center
            ) {
                CustomIconImage(
                    icon = icon,
                    defaultRes = R.drawable.ic_sell_filled,
                    tint = iconColor
                )
            }
        },
        content = {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        trailingContent = {
            Checkbox(
                modifier = Modifier.padding(8.dp),
                checked = checked,
                onCheckedChange = null
            )
        }
    )
}

@Preview(showBackground = true)
@Composable
fun LabelsSheetPreview() {
    MyFinanceTheme {
        LabelsSheet(
            modifier = Modifier
                .background(color = MaterialTheme.colorScheme.surfaceContainerLow),
            show = true,
            onDismiss = {},
            labels = listOf(
                "Travel",
                "Dinner",
                "Work",
                "Gift",
                "Holiday"
            ),
            onLabelCheckedChanged = { _, _ -> },
        )
    }
}
