package com.frafio.myfinance.features.budget

import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.frafio.myfinance.R
import com.frafio.myfinance.core.components.AddButtonSpace
import com.frafio.myfinance.core.components.ConfirmationSheetDialog
import com.frafio.myfinance.core.components.EditTransactionSheet
import com.frafio.myfinance.core.components.EmptyListItem
import com.frafio.myfinance.core.components.EmptyView
import com.frafio.myfinance.core.components.ScrollRequest
import com.frafio.myfinance.core.components.animateScrollToEntry
import com.frafio.myfinance.core.components.awaitScrollTarget
import com.frafio.myfinance.core.components.rememberListGeneration
import com.frafio.myfinance.core.components.TotalItem
import com.frafio.myfinance.core.components.TransactionListItem
import com.frafio.myfinance.core.components.preview.PreviewTransactions
import com.frafio.myfinance.core.data.enums.db.FirestoreEnums
import com.frafio.myfinance.core.data.model.Income
import com.frafio.myfinance.core.theme.MyFinanceTheme
import com.frafio.myfinance.core.utils.doubleToPrice
import com.frafio.myfinance.features.budget.components.EditBudgetSheet
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filter
import kotlin.math.ceil

private const val INCOMES_TITLE_INDEX = 1

@Composable
fun BudgetScreen(
    viewModel: BudgetViewModel,
    onEditIncome: (Income, Int) -> Unit,
    onDuplicateIncome: (Income) -> Unit,
    modifier: Modifier = Modifier,
    titleTarget: () -> Float = { 0f },
    onTitleProgressChange: (Float) -> Unit = {},
) {
    val incomes by viewModel.incomes.collectAsStateWithLifecycle()
    val isIncomesEmpty by viewModel.isIncomesEmpty.collectAsStateWithLifecycle()
    val itemMetadata by viewModel.itemMetadata.collectAsStateWithLifecycle()
    val monthlyBudget by viewModel.monthlyBudget.collectAsStateWithLifecycle()
    val annualBudget by viewModel.annualBudget.collectAsStateWithLifecycle()

    var showEditBudgetSheet by remember { mutableStateOf(value = false) }
    var showEditIncomeSheet by remember { mutableStateOf(value = false) }
    var showDeletionConfirmationSheet by remember { mutableStateOf(value = false) }
    var editTargetIncome by remember { mutableStateOf<Income?>(value = null) }

    EditBudgetSheet(
        show = showEditBudgetSheet,
        budget = monthlyBudget,
        onDismiss = {
            if (showEditBudgetSheet) {
                showEditBudgetSheet = false
            }
        },
        onEditBudget = { viewModel.setMonthlyBudget(it) },
    )

    EditTransactionSheet(
        show = showEditIncomeSheet,
        transaction = editTargetIncome ?: Income(),
        onDismiss = {
            if (showEditIncomeSheet) {
                showEditIncomeSheet = false
            }
        },
        onLabels = {},
        onEdit = {
            editTargetIncome?.let {
                onEditIncome(it, incomes.indexOf(it))
            }
            if (showEditIncomeSheet) {
                showEditIncomeSheet = false
            }
        },
        onDuplicate = {
            editTargetIncome?.let {
                onDuplicateIncome(it)
            }
            if (showEditIncomeSheet) {
                showEditIncomeSheet = false
            }
        },
        onDelete = {
            if (showEditIncomeSheet) {
                showEditIncomeSheet = false
            }
            showDeletionConfirmationSheet = true
        },
    )

    ConfirmationSheetDialog(
        show = showDeletionConfirmationSheet,
        onDismiss = {
            if (showDeletionConfirmationSheet) {
                showDeletionConfirmationSheet = false
            }
        },
        headerText = R.string.delete_confirmation,
        actionIcon = R.drawable.ic_delete_outline,
        actionText = R.string.delete_permanently,
        onActionClick = {
            editTargetIncome?.let { viewModel.deleteIncome(it) }
            if (showDeletionConfirmationSheet) {
                showDeletionConfirmationSheet = false
            }
        }
    )

    BudgetContent(
        incomes = incomes,
        isIncomesEmpty = isIncomesEmpty,
        itemMetadata = itemMetadata,
        monthlyBudget = monthlyBudget,
        annualBudget = annualBudget,
        scrollRequests = viewModel.scrollRequests,
        onLoadMore = viewModel::loadMore,
        onItemLongClick = { income, _ ->
            editTargetIncome = income
            showEditIncomeSheet = true
        },
        onEditBudgetClick = { showEditBudgetSheet = true },
        onDeleteBudget = viewModel::deleteMonthlyBudget,
        modifier = modifier,
        titleTarget = titleTarget,
        onTitleProgressChange = onTitleProgressChange
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BudgetContent(
    incomes: List<Income>,
    isIncomesEmpty: Boolean?,
    monthlyBudget: Double,
    annualBudget: Double,
    onEditBudgetClick: () -> Unit,
    onDeleteBudget: () -> Unit,
    itemMetadata: Map<Int, Pair<Int, Int>>,
    onItemLongClick: (Income, Int) -> Unit,
    onLoadMore: () -> Unit,
    scrollRequests: Flow<ScrollRequest?>,
    modifier: Modifier = Modifier,
    titleTarget: () -> Float = { 0f },
    onTitleProgressChange: (Float) -> Unit = {},
) {
    val listState = rememberLazyListState()
    val currentIncomes by rememberUpdatedState(newValue = incomes)

    val headerCount = 2 // Budget Card + Header Text

    LaunchedEffect(listState) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index }
            .filter { index ->
                val threshold = (currentIncomes.size + headerCount) - 5
                (index != null) && (index >= threshold)
            }
            .distinctUntilChanged()
            .collect {
                onLoadMore()
            }
    }

    val addButtonSpace = with(LocalDensity.current) { AddButtonSpace.roundToPx() }
    LaunchedEffect(scrollRequests) {
        scrollRequests.collect { request ->
            val target = request?.let { awaitScrollTarget(it) { currentIncomes } }
            if (target == null) {
                listState.animateScrollToEntry(0)
            } else {
                listState.animateScrollToEntry(
                    index = target.index + headerCount,
                    headerIndex = target.headerIndex + headerCount,
                    coveredBottom = addButtonSpace
                )
            }
        }
    }

    var titleProgress by remember { mutableFloatStateOf(0f) }
    val currentOnTitleProgressChange by rememberUpdatedState(onTitleProgressChange)
    LaunchedEffect(listState) {
        snapshotFlow { listState.incomesTitleProgress(titleTarget()) }.collect {
            titleProgress = it
            currentOnTitleProgressChange(it)
        }
    }
    LaunchedEffect(listState) {
        snapshotFlow { !listState.isScrollInProgress && listState.incomesTitleProgress(titleTarget()).isPartial() }
            .filter { it }
            .collectLatest { listState.settleIncomesTitle(titleTarget()) }
    }

    if (isIncomesEmpty == null) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            LoadingIndicator()
        }
    } else {
        val fadeSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
        val slideSpec = MaterialTheme.motionScheme.fastSpatialSpec<IntOffset>()
        key(rememberListGeneration(incomes)) {
            LazyColumn(
                state = listState,
                modifier = modifier
                    .testTag("budget_list")
                    .fillMaxSize()
            ) {
                item {
                    BudgetOverview(
                        monthlyBudget = monthlyBudget,
                        annualBudget = annualBudget,
                        onEditBudgetClick = onEditBudgetClick,
                        onDeleteBudget = onDeleteBudget
                    )
                }

                item {
                    SectionHeader(
                        // The top bar draws the title while it moves.
                        modifier = Modifier.graphicsLayer { alpha = if (titleProgress > 0f) 0f else 1f },
                        title = stringResource(R.string.incomes)
                    )
                }

                if (isIncomesEmpty) {
                    item(key = "empty_view") {
                        EmptyView(
                            modifier = Modifier
                                .animateItem(fadeInSpec = fadeSpec, placementSpec = null, fadeOutSpec = fadeSpec)
                                .fillMaxWidth(),
                            image = R.drawable.image_savings_cuate,
                            message = R.string.warning_budget,
                            contentAlignment = Alignment.TopCenter
                        )
                    }
                } else {
                    itemsIndexed(
                        items = incomes,
                        key = { _, income -> income.id },
                        contentType = { _, income ->
                            when (income.category) {
                                FirestoreEnums.CATEGORIES.TOTAL.value -> "total"
                                FirestoreEnums.CATEGORIES.JOLLY.value -> "jolly"
                                else -> "income"
                            }
                        }
                    ) { index, income ->
                        val metadata = itemMetadata[index] ?: Pair(0, 1)
                        IncomeItem(
                            modifier = Modifier.animateItem(fadeSpec, slideSpec, fadeSpec),
                            income = income,
                            indexInGroup = metadata.first,
                            countInGroup = metadata.second,
                            onLongClick = { onItemLongClick(income, index) }
                        )
                    }
                    item {
                        Spacer(modifier = Modifier.height(AddButtonSpace))
                    }
                }
            }
        }
    }
}

/** How much of its way to the [target] in the top bar the incomes title has made, from 0 to 1. */
private fun LazyListState.incomesTitleProgress(target: Float): Float = when {
    firstVisibleItemIndex < INCOMES_TITLE_INDEX -> 0f
    firstVisibleItemIndex > INCOMES_TITLE_INDEX -> 1f
    else -> incomesTitleItem()?.let { (-it.offset / it.distanceTo(target)).coerceIn(0f, 1f) } ?: 0f
}

/** The way from the top of the list to the top bar. The list scrolls as much, so the title follows the finger. */
private fun LazyListItemInfo.distanceTo(target: Float): Float = (size / 2f - target).coerceAtMost(size.toFloat())

private fun LazyListState.incomesTitleItem() =
    layoutInfo.visibleItemsInfo.find { it.index == INCOMES_TITLE_INDEX && it.size > 0 }

private fun Float.isPartial() = this > 0f && this < 1f

/** Scrolls to the nearest end of the title's movement, or back if the list is too short to complete it. */
private suspend fun LazyListState.settleIncomesTitle(target: Float) {
    val title = incomesTitleItem() ?: return
    val scrolled = -title.offset
    val missing = title.distanceTo(target) - scrolled
    val last = layoutInfo.visibleItemsInfo.last()
    val canComplete = last.index < layoutInfo.totalItemsCount - 1 ||
        last.offset + last.size - layoutInfo.viewportEndOffset >= missing
    animateScrollBy(if (canComplete && missing <= scrolled) ceil(missing) else -scrolled.toFloat())
}

@Composable
private fun BudgetOverview(
    monthlyBudget: Double,
    annualBudget: Double,
    onEditBudgetClick: () -> Unit,
    onDeleteBudget: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(top = 48.dp, bottom = 64.dp)
    ) {
        Text(
            text = doubleToPrice(monthlyBudget),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = stringResource(R.string.annual_budget) + " ",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = doubleToPrice(annualBudget),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold,
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        val editInteractionSource = remember { MutableInteractionSource() }
        val deleteInteractionSource = remember { MutableInteractionSource() }
        ButtonGroup(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            overflowIndicator = { menuState ->
                ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
            }
        ) {
            customItem(
                {
                    FilledIconButton(
                        modifier = Modifier
                            .size(IconButtonDefaults.smallContainerSize())
                            .animateWidth(editInteractionSource),
                        onClick = onEditBudgetClick,
                        shapes = IconButtonDefaults.shapes(
                            shape = IconButtonDefaults.smallSquareShape,
                        ),
                        interactionSource = editInteractionSource
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_edit_filled),
                            contentDescription = stringResource(R.string.edit_budget),
                        )
                    }
                },
                {}
            )
            customItem(
                {
                    FilledIconButton(
                        modifier = Modifier
                            .size(IconButtonDefaults.smallContainerSize())
                            .animateWidth(deleteInteractionSource),
                        onClick = onDeleteBudget,
                        enabled = monthlyBudget != 0.0,
                        shapes = IconButtonDefaults.shapes(
                            shape = IconButtonDefaults.smallSquareShape,
                        ),
                        interactionSource = deleteInteractionSource
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_delete_filled),
                            contentDescription = stringResource(R.string.delete_budget)
                        )
                    }
                },
                {}
            )
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
) {
    Text(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        text = title,
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface
    )
}

@Composable
private fun IncomeItem(
    income: Income,
    indexInGroup: Int,
    countInGroup: Int,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (income.category) {
        FirestoreEnums.CATEGORIES.TOTAL.value -> {
            TotalItem(modifier = modifier, transaction = income)
        }

        FirestoreEnums.CATEGORIES.JOLLY.value -> {
            EmptyListItem(modifier = modifier, messageRes = R.string.no_incomes)
        }

        else -> {
            TransactionListItem(
                modifier = modifier,
                transaction = income,
                indexInGroup = indexInGroup,
                countInGroup = countInGroup,
                onLongClick = onLongClick
            )
        }
    }
}


@Preview(showBackground = true)
@Composable
fun BudgetPreview() {
    MyFinanceTheme {
        BudgetContent(
            incomes = PreviewTransactions.incomesOfYear,
            isIncomesEmpty = false,
            itemMetadata = mapOf(
                1 to Pair(0, 2),
                2 to Pair(1, 2)
            ),
            monthlyBudget = 1200.0,
            annualBudget = 14400.0,
            scrollRequests = emptyFlow(),
            onLoadMore = {},
            onItemLongClick = { _, _ -> },
            onEditBudgetClick = {},
            onDeleteBudget = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
fun BudgetEmptyPreview() {
    MyFinanceTheme {
        BudgetContent(
            incomes = listOf(),
            isIncomesEmpty = true,
            itemMetadata = mapOf(
                1 to Pair(0, 2),
                2 to Pair(1, 2)
            ),
            monthlyBudget = 0.0,
            annualBudget = 0.0,
            scrollRequests = emptyFlow(),
            onLoadMore = {},
            onItemLongClick = { _, _ -> },
            onEditBudgetClick = {},
            onDeleteBudget = {},
        )
    }
}
