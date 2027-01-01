package com.frafio.myfinance.features.labeldetail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.frafio.charts.PieChart
import com.frafio.myfinance.R
import com.frafio.myfinance.core.components.CategoryShareItem
import com.frafio.myfinance.core.components.CustomIconImage
import com.frafio.myfinance.core.components.DetailRow
import com.frafio.myfinance.core.components.DockingSubtitleState
import com.frafio.myfinance.core.components.DockingSubtitleTopBar
import com.frafio.myfinance.core.components.EmptyListItem
import com.frafio.myfinance.core.components.SectionTitle
import com.frafio.myfinance.core.components.StatCard
import com.frafio.myfinance.core.components.SwipeableSnackbarHost
import com.frafio.myfinance.core.components.TransactionListItem
import com.frafio.myfinance.core.components.categoryPieChartItem
import com.frafio.myfinance.core.components.dockingSubtitle
import com.frafio.myfinance.core.components.dockingSubtitleScroll
import com.frafio.myfinance.core.components.inMotion
import com.frafio.myfinance.core.components.rememberDockingSubtitleState
import com.frafio.myfinance.core.data.enums.db.FirestoreEnums.CATEGORIES
import com.frafio.myfinance.core.data.model.CustomIcon
import com.frafio.myfinance.core.data.model.Expense
import com.frafio.myfinance.core.data.model.ExpenseCategories
import com.frafio.myfinance.core.data.model.ExpenseCategory
import com.frafio.myfinance.core.navigation.MyFinanceAppState
import com.frafio.myfinance.core.navigation.RootKey
import com.frafio.myfinance.core.theme.MyFinanceTheme
import com.frafio.myfinance.core.utils.dateRangeToString
import com.frafio.myfinance.core.utils.doubleToPercent
import com.frafio.myfinance.core.utils.doubleToPrice
import com.frafio.myfinance.core.utils.doubleToPriceWithoutDecimals
import com.frafio.myfinance.features.categorydetail.FrequentExpense
import java.time.LocalDate

@Composable
fun LabelDetailScreen(
    appState: MyFinanceAppState,
    viewModel: LabelDetailViewModel,
    onBackClick: () -> Unit,
    onSeeAllExpenses: () -> Unit,
    onExpensesClick: (RootKey.FrequentExpenses) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LabelDetailContent(
        label = viewModel.label,
        state = state,
        onBackClick = onBackClick,
        onSeeAllExpenses = {
            viewModel.onSeeAllExpenses()
            onSeeAllExpenses()
        },
        onFrequentExpenseClick = { frequent ->
            onExpensesClick(
                RootKey.FrequentExpenses(
                    RootKey.FrequentExpenses.Scope.NameInLabel(
                        frequent.name,
                        viewModel.label
                    )
                )
            )
        },
        onCategoryClick = { category ->
            onExpensesClick(
                RootKey.FrequentExpenses(
                    RootKey.FrequentExpenses.Scope.CategoryInLabel(
                        category.id,
                        viewModel.label
                    )
                )
            )
        },
        snackbarHost = { SwipeableSnackbarHost(hostState = appState.snackbarHostState) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LabelDetailContent(
    label: String,
    state: LabelDetailUiState,
    onBackClick: () -> Unit,
    onSeeAllExpenses: () -> Unit,
    onFrequentExpenseClick: (FrequentExpense) -> Unit,
    onCategoryClick: (ExpenseCategory) -> Unit,
    snackbarHost: @Composable () -> Unit = {}
) {
    val dates = (state as? LabelDetailUiState.Loaded)?.stats?.let { dateRangeToString(it.first, it.last) }
    val datesState = rememberDockingSubtitleState()
    Scaffold(
        snackbarHost = snackbarHost,
        containerColor = MaterialTheme.colorScheme.surface,
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            DockingSubtitleTopBar(
                title = label,
                subtitle = dates,
                subtitleStyle = datesStyle,
                subtitleColor = MaterialTheme.colorScheme.onSurfaceVariant,
                state = datesState,
                onNavigationClick = onBackClick
            )

            Column(
                modifier = Modifier
                    .testTag("label_detail_scroll")
                    .widthIn(max = BottomSheetDefaults.SheetMaxWidth)
                    .fillMaxHeight()
                    .align(Alignment.CenterHorizontally)
                    .dockingSubtitleScroll(datesState)
            ) {
                when (state) {
                    LabelDetailUiState.Loading -> Unit
                    // The label lost its last expense while open.
                    LabelDetailUiState.Empty -> EmptyListItem(messageRes = R.string.no_expenses)

                    is LabelDetailUiState.Loaded -> {
                        val stats = state.stats
                        Overview(stats = stats, icon = state.icon, datesState = datesState)
                        StatsGrid(stats = stats)
                        CategoriesCard(
                            categories = stats.categories,
                            onCategoryClick = onCategoryClick
                        )

                        if (stats.topExpenses.isNotEmpty()) {
                            SectionTitle(text = stringResource(id = R.string.biggest_expenses_overall))
                            stats.topExpenses.forEachIndexed { index, expense ->
                                TransactionListItem(
                                    // Only the other labels: this one is on every row.
                                    transaction = expense.copy(labels = expense.labels - label),
                                    indexInGroup = index,
                                    countInGroup = stats.topExpenses.size,
                                    supportingText = expense.getDateString()
                                )
                            }
                        }

                        if (stats.frequent.isNotEmpty()) {
                            SectionTitle(text = stringResource(id = R.string.frequent_expenses_title))
                            stats.frequent.forEachIndexed { index, frequent ->
                                DetailRow(
                                    title = frequent.name,
                                    subtitle = pluralStringResource(
                                        R.plurals.frequent_expense_times,
                                        frequent.count,
                                        frequent.count
                                    ),
                                    value = doubleToPrice(frequent.total),
                                    index = index,
                                    count = stats.frequent.size,
                                    modifier = Modifier.testTag("frequent_expense_item"),
                                    onClick = { onFrequentExpenseClick(frequent) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        FilledTonalButton(
                            modifier = Modifier
                                .testTag("label_see_all")
                                .fillMaxWidth()
                                .height(56.dp)
                                .padding(horizontal = 16.dp),
                            onClick = onSeeAllExpenses,
                            shapes = ButtonDefaults.shapes()
                        ) {
                            Text(text = stringResource(id = R.string.see_all_expenses))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

// Shared by the overview and the top bar, where the dates move on scroll.
private val datesStyle: TextStyle
    @Composable get() = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold).inMotion()

/**
 * The label icon over the total in big, styled as BudgetScreen's overview and spaced as CategoryDetail's header,
 * with the date range below.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun Overview(stats: LabelDetailStats, icon: CustomIcon?, datesState: DockingSubtitleState) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 24.dp, bottom = 24.dp)
    ) {
        Box(
            modifier = Modifier
                .size(IconButtonDefaults.largeContainerSize().height)
                .clip(MaterialShapes.Cookie12Sided.toShape())
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            CustomIconImage(
                icon = icon,
                defaultRes = R.drawable.ic_sell_filled,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                size = IconButtonDefaults.largeIconSize
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = doubleToPrice(stats.total),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold
        )

        Text(
            modifier = Modifier.dockingSubtitle(datesState),
            text = dateRangeToString(stats.first, stats.last),
            style = datesStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun StatsGrid(stats: LabelDetailStats) {
    Column(
        modifier = Modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        StatRow(
            start = { modifier ->
                StatCard(
                    modifier = modifier,
                    label = stringResource(id = R.string.average),
                    value = doubleToPrice(stats.averagePerActiveDay),
                    extra = {
                        StatExtra(
                            text = pluralStringResource(
                                R.plurals.out_of_active_days,
                                stats.activeDays,
                                stats.activeDays
                            )
                        )
                    }
                )
            },
            end = { modifier ->
                StatCard(
                    modifier = modifier,
                    label = stringResource(id = R.string.average),
                    value = doubleToPrice(stats.averagePerExpense),
                    extra = {
                        StatExtra(
                            text = pluralStringResource(
                                R.plurals.out_of_expenses,
                                stats.count,
                                stats.count
                            )
                        )
                    }
                )
            }
        )
        StatRow(
            start = { modifier ->
                StatCard(
                    modifier = modifier,
                    label = stringResource(id = R.string.weekend_share),
                    value = doubleToPercent(stats.weekendShare),
                    extra = {
                        StatExtra(text = doubleToPrice(stats.weekendTotal))
                    }
                )
            },
            end = { modifier ->
                StatCard(
                    modifier = modifier,
                    label = stringResource(id = R.string.most_expensive_day),
                    value = doubleToPrice(stats.biggestDay.total),
                    extra = {
                        StatExtra(text = dateRangeToString(stats.biggestDay.date, stats.biggestDay.date))
                    }
                )
            }
        )
    }
}

@Composable
private fun StatExtra(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontWeight = FontWeight.Normal
    )
}

/**
 * The pie over every category, in their fixed order like the dashboard, then a row per category with spending,
 * opening its expenses.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CategoriesCard(
    categories: List<CategoryShare>,
    onCategoryClick: (ExpenseCategory) -> Unit
) {
    // Index into ExpenseCategories.all; -1 selects none, showing the total.
    var selectedCategory by rememberSaveable { mutableIntStateOf(-1) }
    val totals = categories.associate { it.category.id to it.total }
    Column {
        Text(
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 32.dp),
            text = stringResource(id = R.string.expenses_by_category),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            PieChart(
                items = ExpenseCategories.all.map { category ->
                    categoryPieChartItem(
                        value = totals[category.id] ?: 0.0,
                        label = stringResource(category.nameRes),
                        icon = category.iconRes,
                        colors = category.colors
                    )
                },
                selectedIndex = selectedCategory,
                onSelectedIndexChange = { selectedCategory = it },
                totalLabel = stringResource(id = R.string.total),
                valueFormatter = ::doubleToPriceWithoutDecimals,
                selectedIconShape = MaterialShapes.VerySunny
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        categories.forEachIndexed { index, share ->
            CategoryShareItem(
                category = share.category,
                total = share.total,
                share = share.share,
                index = index,
                count = categories.size,
                onClick = { onCategoryClick(share.category) },
                modifier = Modifier.testTag("label_category_item")
            )
        }
    }
}

@Composable
private fun StatRow(
    start: @Composable (Modifier) -> Unit,
    end: @Composable (Modifier) -> Unit
) {
    Row(
        modifier = Modifier.height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        start(Modifier.weight(1f))
        end(Modifier.weight(1f))
    }
}

/** Fixed sample data for previews and screenshots: a trip booked months ahead, newest first. */
fun sampleTripExpenses(): List<Expense> {
    val transport = CATEGORIES.TRANSPORTATION.value
    val dining = CATEGORIES.DINING.value
    val housing = CATEGORIES.HOUSING.value
    val entertainment = CATEGORIES.ENTERTAINMENT.value
    val misc = CATEGORIES.MISCELLANEOUS.value
    return listOf(
        sampleExpense("Airport train", 32.0, LocalDate.of(2025, 8, 19), transport),
        sampleExpense("Souvenirs", 85.0, LocalDate.of(2025, 8, 18), misc),
        sampleExpense("Ramen", 14.5, LocalDate.of(2025, 8, 18), dining),
        sampleExpense("Sushi dinner", 120.0, LocalDate.of(2025, 8, 17), dining),
        sampleExpense("TeamLab", 28.0, LocalDate.of(2025, 8, 16), entertainment),
        sampleExpense("Ramen", 12.0, LocalDate.of(2025, 8, 15), dining),
        sampleExpense("Shinkansen", 95.0, LocalDate.of(2025, 8, 14), transport),
        sampleExpense("Ramen", 13.0, LocalDate.of(2025, 8, 13), dining),
        sampleExpense("Airport train", 30.0, LocalDate.of(2025, 8, 12), transport),
        sampleExpense("JR Pass", 310.0, LocalDate.of(2025, 7, 20), transport),
        sampleExpense("Hotel Kyoto", 540.0, LocalDate.of(2025, 4, 10), housing),
        sampleExpense("Flight", 920.0, LocalDate.of(2025, 2, 3), transport)
    ).withLabel("Japan 2025")
}

/** Fixed sample data for previews and screenshots: a label used over more than a year, newest first. */
fun sampleLongRunningExpenses(): List<Expense> {
    val housing = CATEGORIES.HOUSING.value
    val misc = CATEGORIES.MISCELLANEOUS.value
    return listOf(
        sampleExpense("Paint", 140.0, LocalDate.of(2025, 4, 28), housing),
        sampleExpense("Plumber", 380.0, LocalDate.of(2025, 2, 11), housing),
        sampleExpense("Hardware store", 65.0, LocalDate.of(2025, 1, 18), misc),
        sampleExpense("Kitchen", 2400.0, LocalDate.of(2024, 11, 5), housing),
        sampleExpense("Hardware store", 48.0, LocalDate.of(2024, 9, 21), misc),
        sampleExpense("Electrician", 420.0, LocalDate.of(2024, 6, 3), housing),
        sampleExpense("Hardware store", 72.0, LocalDate.of(2024, 5, 12), misc),
        sampleExpense("Tiles", 1595.0, LocalDate.of(2024, 3, 2), housing)
    ).withLabel("Home renovation")
}

private fun sampleExpense(name: String, price: Double, date: LocalDate, category: Int) =
    Expense(
        name = name,
        price = price,
        year = date.year,
        month = date.monthValue,
        day = date.dayOfMonth,
        category = category,
        id = "$name-$date"
    )

private fun List<Expense>.withLabel(label: String) = map { it.copy(labels = listOf(label)) }

@Preview(showBackground = true)
@Composable
fun LabelDetailPreview() {
    MyFinanceTheme {
        LabelDetailContent(
            label = "Japan 2025",
            state = LabelDetailUiState.Loaded(buildLabelDetail(sampleTripExpenses())!!),
            onBackClick = {},
            onSeeAllExpenses = {},
            onFrequentExpenseClick = {},
            onCategoryClick = {}
        )
    }
}
