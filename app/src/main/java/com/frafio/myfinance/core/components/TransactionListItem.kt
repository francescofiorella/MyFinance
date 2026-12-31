package com.frafio.myfinance.core.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.LastBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.frafio.myfinance.R
import com.frafio.myfinance.core.components.preview.PreviewTransactions
import com.frafio.myfinance.core.data.model.CustomIcon
import com.frafio.myfinance.core.data.model.Expense
import com.frafio.myfinance.core.data.model.ExpenseCategories
import com.frafio.myfinance.core.data.model.Transaction
import com.frafio.myfinance.core.theme.MyFinanceTheme

/**
 * A transaction row. Each interaction is off when its callback is null: without [onClick] and
 * [onLongClick] the row can't be clicked, and without [onIconClick] the category icon isn't a button.
 * Null [labelIcons] leave the icons out of the label chips.
 */
@Composable
fun TransactionListItem(
    modifier: Modifier = Modifier,
    transaction: Transaction,
    indexInGroup: Int,
    countInGroup: Int,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    supportingText: String? = null,
    labelIcons: Map<String, CustomIcon>? = null,
    onIconClick: (() -> Unit)? = null
) {
    val expense = transaction as? Expense
    val secondLine = supportingText ?: if (expense != null) {
        stringResource(ExpenseCategories.get(expense.category).nameRes)
    } else {
        transaction.getDateString(extended = false)
    }

    val shapes = ListItemDefaults.segmentedShapes(
        index = indexInGroup,
        count = countInGroup,
        defaultShapes = ListItemDefaults.shapes()
    )
    val colors = ListItemDefaults.colors(
        containerColor = MaterialTheme.colorScheme.surfaceContainer
    )
    val itemModifier = modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp)
        .padding(
            bottom = if (indexInGroup == countInGroup - 1)
                0.dp else 2.dp
        )
    val supportingContent: @Composable () -> Unit = {
        key(transaction.id) {
            LabelChips(labels = expense?.labels.orEmpty(), icons = labelIcons)
        }
    }
    val content: @Composable () -> Unit = {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (expense != null) {
                if (onIconClick != null) {
                    CategoryIconButton(category = expense.category, onClick = onIconClick)
                } else {
                    CategoryIconPlain(category = expense.category)
                }
            } else {
                LetterAvatar(
                    text = transaction.name,
                    size = 40.dp,
                    modifier = Modifier.padding(end = 12.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = transaction.name,
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = secondLine,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                modifier = Modifier
                    .padding(start = 12.dp),
                text = transaction.getPriceString(true),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (onClick != null || onLongClick != null) {
        SegmentedListItem(
            onClick = onClick ?: {},
            onLongClick = onLongClick,
            shapes = shapes,
            colors = colors,
            content = content,
            supportingContent = supportingContent,
            modifier = itemModifier
        )
    } else {
        SegmentedListItem(
            shapes = shapes,
            colors = colors,
            content = content,
            supportingContent = supportingContent,
            modifier = itemModifier
        )
    }
}

@Composable
private fun CategoryIconButton(
    category: Int,
    onClick: () -> Unit
) {
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
        FilledTonalIconButton(
            modifier = Modifier
                .padding(end = 12.dp),
            onClick = onClick,
            shapes = IconButtonDefaults.shapes(
                shape = IconButtonDefaults.smallRoundShape,
            )
        ) {
            Icon(
                painter = painterResource(ExpenseCategories.get(category).iconRes),
                contentDescription = stringResource(
                    R.string.change_category,
                    stringResource(ExpenseCategories.get(category).nameRes)
                ),
            )
        }
    }
}

/** Looks like [CategoryIconButton] but isn't one: no click, and nothing to announce. */
@Composable
private fun CategoryIconPlain(category: Int) {
    val colors = IconButtonDefaults.filledTonalIconButtonColors()
    Box(
        modifier = Modifier
            .padding(end = 12.dp)
            .size(IconButtonDefaults.smallContainerSize())
            .clip(IconButtonDefaults.smallRoundShape)
            .background(colors.containerColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(ExpenseCategories.get(category).iconRes),
            contentDescription = null,
            tint = colors.contentColor
        )
    }
}

@Composable
private fun LabelChips(labels: List<String>, icons: Map<String, CustomIcon>?) {
    // Removing the last label shrinks the row away; keep drawing the old chips until it is gone.
    var shownLabels by remember { mutableStateOf(labels) }
    if (labels.isNotEmpty()) {
        shownLabels = labels
    }

    AnimatedVisibility(
        visible = labels.isNotEmpty(),
        modifier = Modifier.singleBaseline(),
        enter = expandVertically(MaterialTheme.motionScheme.fastSpatialSpec()),
        exit = shrinkVertically(MaterialTheme.motionScheme.fastSpatialSpec())
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(top = 4.dp, start = 52.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            shownLabels.forEach { label ->
                Row(
                    modifier = Modifier
                        .clip(AssistChipDefaults.shape)
                        .background(MaterialTheme.colorScheme.secondaryContainer)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (icons != null) {
                        CustomIconImage(
                            icon = icons[label],
                            defaultRes = R.drawable.ic_sell_filled,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            size = 16.dp
                        )
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        fontWeight = FontWeight.Normal
                    )
                }
            }
        }
    }
}

/**
 * The list item takes different first and last baselines for a third line of text, and keeps that height once the chips
 * are gone. An emoji or a symbol is text too, rarely on the baseline of its label.
 */
private fun Modifier.singleBaseline(): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    layout(placeable.width, placeable.height, mapOf(FirstBaseline to 0, LastBaseline to 0)) {
        placeable.place(0, 0)
    }
}

@Preview(showBackground = true)
@Composable
fun PreviewExpenseListItems() {
    MyFinanceTheme {
        Column(modifier = Modifier.padding(bottom = 16.dp)) {
            TransactionListItem(
                transaction = PreviewTransactions.pizza,
                indexInGroup = 0,
                countInGroup = 2,
                onClick = {},
                onLongClick = {},
                onIconClick = {}
            )
            TransactionListItem(
                transaction = PreviewTransactions.cola,
                indexInGroup = 1,
                countInGroup = 2,
                onClick = {},
                onLongClick = {},
                onIconClick = {}
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun PreviewIncomeListItems() {
    MyFinanceTheme {
        Column(modifier = Modifier.padding(bottom = 16.dp)) {
            TransactionListItem(
                transaction = PreviewTransactions.salary,
                indexInGroup = 0,
                countInGroup = 1,
                onClick = {},
                onLongClick = {}
            )
        }
    }
}
