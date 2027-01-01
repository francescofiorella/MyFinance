package com.frafio.myfinance.features.expenses

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.frafio.myfinance.R
import com.frafio.myfinance.core.components.LocalTabBottomSpace
import com.frafio.myfinance.core.components.AppDateRangePickerDialog
import com.frafio.myfinance.core.components.ConfirmationSheetDialog
import com.frafio.myfinance.core.components.EditTransactionSheet
import com.frafio.myfinance.core.components.EmptyListItem
import com.frafio.myfinance.core.components.EmptyStateTransition
import com.frafio.myfinance.core.components.EmptyView
import com.frafio.myfinance.core.components.ScrollRequest
import com.frafio.myfinance.core.components.animateScrollToEntry
import com.frafio.myfinance.core.components.awaitScrollTarget
import com.frafio.myfinance.core.components.pageWidth
import com.frafio.myfinance.core.components.rememberListGeneration
import com.frafio.myfinance.core.components.SearchBar
import com.frafio.myfinance.core.components.TotalItem
import com.frafio.myfinance.core.components.TransactionListItem
import com.frafio.myfinance.core.components.preview.PreviewTransactions
import com.frafio.myfinance.core.data.enums.db.FirestoreEnums
import com.frafio.myfinance.core.data.model.CustomIcon
import com.frafio.myfinance.core.data.model.Expense
import com.frafio.myfinance.core.data.model.ExpenseCategories
import com.frafio.myfinance.core.theme.MyFinanceTheme
import com.frafio.myfinance.core.utils.dayTotalId
import com.frafio.myfinance.core.utils.doubleToPrice
import com.frafio.myfinance.features.expenses.components.CategorySheet
import com.frafio.myfinance.features.expenses.components.FilterChipBar
import com.frafio.myfinance.features.expenses.components.FilterExpensesSheet
import com.frafio.myfinance.features.expenses.components.LabelsSheet
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flowOf
import java.time.LocalDate

@Composable
fun ExpensesScreen(
    viewModel: ExpensesViewModel,
    onEditExpense: (Expense, Int) -> Unit,
    onDuplicateExpense: (Expense) -> Unit,
    onCategoriesClick: () -> Unit,
    onLabelsClick: () -> Unit,
    getDateLabel: (LocalDate, LocalDate) -> String,
    modifier: Modifier = Modifier,
) {
    val expenses by viewModel.expenses.collectAsStateWithLifecycle()
    val totalFilteredExpenses by viewModel.totalFilteredExpenses.collectAsStateWithLifecycle()
    val isExpensesEmpty by viewModel.isExpensesEmpty.collectAsStateWithLifecycle()
    val selectedCategories by viewModel.selectedCategories.collectAsStateWithLifecycle()
    val selectedLabels by viewModel.selectedLabels.collectAsStateWithLifecycle()
    val dateRange by viewModel.dateRange.collectAsStateWithLifecycle()
    val itemMetadata by viewModel.itemMetadata.collectAsStateWithLifecycle()
    val labels by viewModel.labels.collectAsStateWithLifecycle()
    val labelIcons by viewModel.labelIcons.collectAsStateWithLifecycle()
    val editingExpense by viewModel.editingExpense.collectAsStateWithLifecycle()

    var showFilterSheet by remember { mutableStateOf(value = false) }
    var showCategorySheet by remember { mutableStateOf(value = false) }
    var showEditSheet by remember { mutableStateOf(value = false) }
    var showLabelsSheet by remember { mutableStateOf(value = false) }
    var showDeletionConfirmationSheet by remember { mutableStateOf(value = false) }
    var showNewLabelInLabels by remember { mutableStateOf(value = true) }
    var showDatePickerRange by remember { mutableStateOf(value = false) }
    var isSearchExpanded by rememberSaveable { mutableStateOf(value = false) }

    FilterExpensesSheet(
        show = showFilterSheet,
        onDismiss = {
            if (showFilterSheet) {
                showFilterSheet = false
            }
        },
        categoryEnabled = selectedCategories.size != ExpenseCategories.all.size,
        labelEnabled = labels.isNotEmpty(),
        dateRangeEnabled = dateRange == null,
        onSelectCategory = {
            viewModel.setEditingExpense(null)
            showCategorySheet = true
        },
        onSelectLabel = {
            viewModel.setEditingExpense(null)
            showNewLabelInLabels = false
            showLabelsSheet = true
        },
        onSelectDateRange = {
            showDatePickerRange = true
        },
    )

    AppDateRangePickerDialog(
        show = showDatePickerRange,
        onDismiss = {
            if (showDatePickerRange) {
                showDatePickerRange = false
            }
        },
        onRangeSelected = { start, end ->
            viewModel.onDateFilterChanged(Pair(start, end))
        },
        initialStartDate = dateRange?.first,
        initialEndDate = dateRange?.second,
    )

    CategorySheet(
        show = showCategorySheet,
        onDismiss = {
            if (showCategorySheet) {
                showCategorySheet = false
            }
        },
        expense = editingExpense,
        disabledCategories = if (editingExpense == null) selectedCategories else emptyList(),
        onCategorySelected = { categoryId ->
            if (editingExpense == null) {
                viewModel.onCategoryFilterChanged(categoryId)
            } else {
                viewModel.updateCategory(editingExpense!!, categoryId)
            }
            if (showCategorySheet) {
                showCategorySheet = false
            }
        },
    )

    EditTransactionSheet(
        show = showEditSheet,
        transaction = editingExpense ?: Expense(),
        onDismiss = {
            if (showEditSheet) {
                showEditSheet = false
            }
        },
        onLabels = {
            showNewLabelInLabels = true
            showLabelsSheet = true
            if (showEditSheet) {
                showEditSheet = false
            }
        },
        onEdit = {
            editingExpense?.let {
                onEditExpense(it, expenses.indexOf(it))
            }
            if (showEditSheet) {
                showEditSheet = false
            }
        },
        onDuplicate = {
            editingExpense?.let {
                onDuplicateExpense(it)
            }
            if (showEditSheet) {
                showEditSheet = false
            }
        },
        onDelete = {
            if (showEditSheet) {
                showEditSheet = false
            }
            showDeletionConfirmationSheet = true
        },
    )

    LabelsSheet(
        show = showLabelsSheet,
        onDismiss = {
            if (showLabelsSheet) {
                showLabelsSheet = false
            }
        },
        expense = editingExpense,
        labels = labels,
        labelIcons = labelIcons,
        selectedLabels = selectedLabels,
        onLabelCheckedChanged = { label, checked ->
            if (editingExpense == null) {
                viewModel.onLabelFilterChanged(label, checked)
            } else {
                if (checked) {
                    viewModel.addLabelToExpense(editingExpense!!, label)
                } else {
                    viewModel.removeLabelFromExpense(editingExpense!!, label)
                }
            }
        }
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
            editingExpense?.let { viewModel.deleteExpense(it) }
            if (showDeletionConfirmationSheet) {
                showDeletionConfirmationSheet = false
            }
        }
    )

    ExpensesContent(
        expenses = expenses,
        totalFilteredExpenses = totalFilteredExpenses,
        isExpensesEmpty = isExpensesEmpty,
        searchQueryState = viewModel.searchQueryState,
        isSearchExpanded = isSearchExpanded,
        selectedCategories = selectedCategories,
        selectedLabels = selectedLabels,
        labelIcons = labelIcons,
        dateRange = dateRange,
        scrollRequests = viewModel.scrollRequests,
        itemMetadata = itemMetadata,
        onSearchExpandedChange = { isSearchExpanded = it },
        onCategoryFilterChanged = viewModel::onCategoryFilterChanged,
        onLabelFilterChanged = viewModel::onLabelFilterChanged,
        onDateFilterChanged = { viewModel.onDateFilterChanged(it) },
        onLoadMore = { viewModel.loadMore() },
        onFilterClick = { showFilterSheet = true },
        onItemLongClick = { expense, _ ->
            viewModel.setEditingExpense(expense)
            showEditSheet = true
        },
        onCategoryClick = { expense, _ ->
            viewModel.setEditingExpense(expense)
            showCategorySheet = true
        },
        onCategoriesClick = onCategoriesClick,
        onLabelsClick = onLabelsClick,
        getDateLabel = getDateLabel,
        modifier = modifier,
        opensOnToday = viewModel.opensOnToday,
        onListOpened = viewModel::onListOpened
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpensesContent(
    expenses: List<Expense>,
    totalFilteredExpenses: Double,
    isExpensesEmpty: Boolean?,
    searchQueryState: TextFieldState,
    isSearchExpanded: Boolean,
    selectedCategories: List<Int>,
    selectedLabels: List<String>,
    labelIcons: Map<String, CustomIcon>,
    dateRange: Pair<LocalDate, LocalDate>?,
    scrollRequests: Flow<ScrollRequest?>,
    itemMetadata: Map<Int, Pair<Int, Int>>,
    onSearchExpandedChange: (Boolean) -> Unit,
    onCategoryFilterChanged: (Int) -> Unit,
    onLabelFilterChanged: (String, Boolean) -> Unit,
    onDateFilterChanged: (Pair<LocalDate, LocalDate>?) -> Unit,
    onLoadMore: () -> Unit,
    onFilterClick: () -> Unit,
    onItemLongClick: (Expense, Int) -> Unit,
    onCategoryClick: (Expense, Int) -> Unit,
    onCategoriesClick: () -> Unit,
    onLabelsClick: () -> Unit,
    getDateLabel: (LocalDate, LocalDate) -> String,
    modifier: Modifier = Modifier,
    opensOnToday: Boolean = false,
    onListOpened: () -> Unit = {},
) {
    EmptyStateTransition(isEmpty = isExpensesEmpty, modifier = modifier.fillMaxSize()) { isEmpty ->
        when (isEmpty) {
            true -> {
                EmptyView(
                    modifier = Modifier.fillMaxSize(),
                    image = R.drawable.image_consulting_cuate,
                    message = R.string.warning_home
                )
            }

            false -> {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .pageWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SearchBar(
                            state = searchQueryState,
                            onFilterClick = onFilterClick,
                            expanded = isSearchExpanded,
                            onExpandedChange = onSearchExpandedChange,
                            modifier = Modifier
                                .weight(1f)
                        )
                        AnimatedVisibility(
                            visible = !isSearchExpanded,
                            enter = expandHorizontally(MaterialTheme.motionScheme.fastSpatialSpec()) +
                                    fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()),
                            exit = shrinkHorizontally(MaterialTheme.motionScheme.fastSpatialSpec()) +
                                    fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .padding(start = 8.dp)
                                    .background(
                                        MaterialTheme.colorScheme.surfaceContainer,
                                        RoundedCornerShape(40.dp)
                                    )
                            ) {
                                val categoriesInteractionSource =
                                    remember { MutableInteractionSource() }
                                val labelsInteractionSource =
                                    remember { MutableInteractionSource() }
                                ButtonGroup(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    overflowIndicator = { menuState ->
                                        ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
                                    },
                                    modifier = Modifier.padding(8.dp)
                                ) {
                                    customItem(
                                        {
                                            FilledTonalIconButton(
                                                onClick = onCategoriesClick,
                                                shapes = IconButtonDefaults.shapes(
                                                    shape = IconButtonDefaults.smallRoundShape,
                                                    pressedShape = IconButtonDefaults.smallRoundShape
                                                ),
                                                interactionSource = categoriesInteractionSource,
                                                modifier = Modifier
                                                    .testTag("expenses_categories")
                                                    .size(IconButtonDefaults.smallContainerSize())
                                                    .animateWidth(categoriesInteractionSource),
                                            ) {
                                                Icon(
                                                    painter = painterResource(id = R.drawable.ic_grid_3x3_filled),
                                                    contentDescription = stringResource(id = R.string.expenses_by_category),
                                                )
                                            }
                                        },
                                        {}
                                    )
                                    customItem(
                                        {
                                            FilledTonalIconButton(
                                                onClick = onLabelsClick,
                                                shapes = IconButtonDefaults.shapes(
                                                    shape = IconButtonDefaults.smallRoundShape,
                                                    pressedShape = IconButtonDefaults.smallRoundShape
                                                ),
                                                interactionSource = labelsInteractionSource,
                                                modifier = Modifier
                                                    .testTag("expenses_labels")
                                                    .size(IconButtonDefaults.smallContainerSize())
                                                    .animateWidth(labelsInteractionSource),
                                            ) {
                                                Icon(
                                                    painter = painterResource(id = R.drawable.ic_sell_outline),
                                                    contentDescription = stringResource(id = R.string.labels),
                                                )
                                            }
                                        },
                                        {}
                                    )
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = (selectedCategories.isNotEmpty()) || (selectedLabels.isNotEmpty()) || (dateRange != null),
                        enter = expandVertically(MaterialTheme.motionScheme.fastSpatialSpec()),
                        exit = shrinkVertically(MaterialTheme.motionScheme.fastSpatialSpec()),
                    ) {
                        Column {
                            var checked by remember { mutableStateOf(value = false) }
                            val colors = ListItemDefaults.colors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainer
                            )
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilterChipBar(
                                    modifier = Modifier
                                        .padding(end = 8.dp)
                                        .weight(1f),
                                    categories = selectedCategories,
                                    labels = selectedLabels,
                                    labelIcons = labelIcons,
                                    dateFilter = dateRange,
                                    getDateLabel = getDateLabel,
                                    onCategoryRemoved = onCategoryFilterChanged,
                                    onLabelRemoved = { onLabelFilterChanged(it, false) },
                                ) {
                                    onDateFilterChanged(null)
                                }
                                FilledTonalIconToggleButton(
                                    checked = checked,
                                    onCheckedChange = { checked = it },
                                    shapes = IconButtonDefaults.toggleableShapes()
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_query_stats_filled),
                                        contentDescription = stringResource(R.string.show_statistics)
                                    )
                                }
                            }
                            AnimatedVisibility(
                                visible = checked,
                                enter = expandVertically(MaterialTheme.motionScheme.fastSpatialSpec()),
                                exit = shrinkVertically(MaterialTheme.motionScheme.fastSpatialSpec()),
                            ) {
                                SegmentedListItem(
                                    onClick = { },
                                    shapes = ListItemDefaults.shapes(
                                        shape = ListItemDefaults.shapes().selectedShape
                                    ),
                                    colors = colors,
                                    leadingContent = {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(MaterialShapes.Pill.toShape())
                                                .background(MaterialTheme.colorScheme.secondaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                painter = painterResource(R.drawable.ic_bar_chart_4_bars_filled),
                                                contentDescription = null,
                                            )
                                        }
                                    },
                                    content = {
                                        Text(
                                            text = stringResource(id = R.string.total_expenses),
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    supportingContent = {
                                        Text(
                                            text = stringResource(id = R.string.on_filters),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    },
                                    trailingContent = {
                                        Text(
                                            modifier = Modifier.padding(end = 8.dp),
                                            text = doubleToPrice(totalFilteredExpenses),
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    ExpensesList(
                        expenses = expenses,
                        labelIcons = labelIcons,
                        onItemLongClick = onItemLongClick,
                        onCategoryClick = onCategoryClick,
                        onLoadMore = onLoadMore,
                        scrollRequests = scrollRequests,
                        itemMetadata = itemMetadata,
                        opensOnToday = opensOnToday,
                        onListOpened = onListOpened
                    )
                }
            }

            null -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    LoadingIndicator()
                }
            }
        }
    }
}

@Composable
fun ExpensesList(
    expenses: List<Expense>,
    labelIcons: Map<String, CustomIcon>,
    onItemLongClick: (Expense, Int) -> Unit,
    onCategoryClick: (Expense, Int) -> Unit,
    onLoadMore: () -> Unit,
    scrollRequests: Flow<ScrollRequest?>,
    itemMetadata: Map<Int, Pair<Int, Int>>,
    opensOnToday: Boolean,
    onListOpened: () -> Unit,
) {
    val listState = rememberLazyListState()
    val currentExpenses by rememberUpdatedState(newValue = expenses)

    // Runs before the first layout of the rows, so the days after today don't flash.
    DisposableEffect(expenses.isEmpty()) {
        if (opensOnToday && expenses.isNotEmpty()) {
            val todayIndex = expenses.indexOfFirst { it.id == dayTotalId(LocalDate.now()) }
            if (todayIndex > 0) listState.requestScrollToItem(todayIndex)
            onListOpened()
        }
        onDispose {}
    }

    LaunchedEffect(listState) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index }
            .filter { index ->
                val threshold = currentExpenses.size - 5
                (index != null) && (index >= threshold)
            }
            .distinctUntilChanged()
            .collect {
                onLoadMore()
            }
    }

    val bottomSpace = with(LocalDensity.current) { LocalTabBottomSpace.current.roundToPx() }
    LaunchedEffect(scrollRequests) {
        scrollRequests.collect { request ->
            val target = request?.let { awaitScrollTarget(it) { currentExpenses } }
            if (target == null) {
                listState.animateScrollToEntry(0)
            } else {
                listState.animateScrollToEntry(
                    index = target.index,
                    headerIndex = target.headerIndex,
                    coveredBottom = bottomSpace
                )
            }
        }
    }

    val fadeSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val slideSpec = MaterialTheme.motionScheme.fastSpatialSpec<IntOffset>()
    key(rememberListGeneration(expenses)) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .testTag("expenses_list")
                .fillMaxSize(),
        ) {
            itemsIndexed(
                items = expenses,
                key = { _, expense -> expense.id },
                contentType = { _, expense ->
                    when (expense.category) {
                        FirestoreEnums.CATEGORIES.TOTAL.value -> "total"
                        FirestoreEnums.CATEGORIES.JOLLY.value -> "jolly"
                        else -> "expense"
                    }
                }
            ) { index, expense ->
                val itemModifier = Modifier.animateItem(fadeSpec, slideSpec, fadeSpec)
                when (expense.category) {
                    FirestoreEnums.CATEGORIES.TOTAL.value -> {
                        TotalItem(modifier = itemModifier, transaction = expense)
                    }

                    FirestoreEnums.CATEGORIES.JOLLY.value -> {
                        EmptyListItem(modifier = itemModifier, messageRes = R.string.no_expenses)
                    }

                    else -> {
                        val metadata = itemMetadata[index] ?: Pair(0, 1)
                        TransactionListItem(
                            modifier = itemModifier.testTag("expense_item"),
                            transaction = expense,
                            indexInGroup = metadata.first,
                            countInGroup = metadata.second,
                            onLongClick = { onItemLongClick(expense, index) },
                            labelIcons = labelIcons,
                        ) {
                            onCategoryClick(expense, index)
                        }
                    }
                }
            }
            item {
                Spacer(modifier = Modifier.height(LocalTabBottomSpace.current))
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ExpensesPreview() {
    MyFinanceTheme {
        ExpensesContent(
            expenses = PreviewTransactions.expensesByDay,
            totalFilteredExpenses = 150.0,
            isExpensesEmpty = false,
            searchQueryState = rememberTextFieldState(),
            isSearchExpanded = false,
            selectedCategories = emptyList(),
            selectedLabels = emptyList(),
            labelIcons = emptyMap(),
            dateRange = null,
            scrollRequests = flowOf(null),
            onSearchExpandedChange = {},
            onCategoryFilterChanged = {},
            onLabelFilterChanged = { _, _ -> },
            onDateFilterChanged = {},
            onLoadMore = {},
            onFilterClick = {},
            onItemLongClick = { _, _ -> },
            onCategoryClick = { _, _ -> },
            onCategoriesClick = {},
            onLabelsClick = {},
            getDateLabel = { _, _ -> "Oct 27, 2023" },
            itemMetadata = emptyMap(),
        )
    }
}
