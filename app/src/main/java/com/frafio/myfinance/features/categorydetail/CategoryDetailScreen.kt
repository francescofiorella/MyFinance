package com.frafio.myfinance.features.categorydetail

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.frafio.charts.LineChartDefaults
import com.frafio.myfinance.R
import com.frafio.myfinance.core.components.CategoryIcon
import com.frafio.myfinance.core.components.DetailRow
import com.frafio.myfinance.core.components.DockingSubtitleState
import com.frafio.myfinance.core.components.DockingSubtitleTopBar
import com.frafio.myfinance.core.components.MonthlyRangeLineChart
import com.frafio.myfinance.core.components.SectionTitle
import com.frafio.myfinance.core.components.SpendingChangeChip
import com.frafio.myfinance.core.components.StatCard
import com.frafio.myfinance.core.components.SwipeableSnackbarHost
import com.frafio.myfinance.core.components.TransactionListItem
import com.frafio.myfinance.core.components.dockingSubtitle
import com.frafio.myfinance.core.components.dockingSubtitleScroll
import com.frafio.myfinance.core.components.inMotion
import com.frafio.myfinance.core.components.rememberDockingSubtitleState
import com.frafio.myfinance.core.data.model.CategoryColors
import com.frafio.myfinance.core.data.model.Expense
import com.frafio.myfinance.core.data.model.ExpenseCategories
import com.frafio.myfinance.core.data.model.ExpenseCategory
import com.frafio.myfinance.core.data.model.MonthlyTotal
import com.frafio.myfinance.core.navigation.MyFinanceAppState
import com.frafio.myfinance.core.navigation.RootKey
import com.frafio.myfinance.core.theme.MyFinanceTheme
import com.frafio.myfinance.core.utils.ALL_MONTH_RANGES
import com.frafio.myfinance.core.utils.doubleToPercent
import com.frafio.myfinance.core.utils.doubleToPrice
import com.frafio.myfinance.core.utils.monthNameToString
import com.frafio.myfinance.core.utils.monthToString
import java.time.LocalDate

@Composable
fun CategoryDetailScreen(
    appState: MyFinanceAppState,
    viewModel: CategoryDetailViewModel,
    onBackClick: () -> Unit,
    onSeeAllExpenses: () -> Unit,
    onFrequentExpenseClick: (RootKey.FrequentExpenses) -> Unit,
    onLabelClick: (RootKey.LabelDetail) -> Unit
) {
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val trend by viewModel.trend.collectAsStateWithLifecycle()
    val trendRange by viewModel.trendRange.collectAsStateWithLifecycle()
    val trendShownCount by viewModel.trendShownCount.collectAsStateWithLifecycle()
    val trendTrackingStart by viewModel.trendTrackingStart.collectAsStateWithLifecycle()
    val trendAvailableRanges by viewModel.trendAvailableRanges.collectAsStateWithLifecycle()
    CategoryDetailContent(
        category = viewModel.category,
        month = viewModel.month,
        annual = viewModel.annual,
        stats = stats,
        trend = trend,
        trendRange = trendRange,
        onTrendRangeChange = viewModel::selectTrendRange,
        trendShownCount = trendShownCount,
        onTrendVisibleCountChanged = viewModel::setTrendVisibleItems,
        trendAvailableRanges = trendAvailableRanges,
        trendTrackingStart = trendTrackingStart,
        onBackClick = onBackClick,
        onSeeAllExpenses = {
            viewModel.onSeeAllExpenses()
            onSeeAllExpenses()
        },
        onFrequentExpenseClick = { frequent ->
            onFrequentExpenseClick(
                RootKey.FrequentExpenses(
                    RootKey.FrequentExpenses.Scope.NameInCategory(
                        name = frequent.name,
                        categoryId = viewModel.category.id,
                        fromYear = viewModel.periodStart.year,
                        fromMonth = viewModel.periodStart.monthValue,
                        toYear = viewModel.month.year,
                        toMonth = viewModel.month.monthValue
                    )
                )
            )
        },
        onLabelClick = { label -> onLabelClick(RootKey.LabelDetail(label)) },
        snackbarHost = { SwipeableSnackbarHost(hostState = appState.snackbarHostState) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryDetailContent(
    category: ExpenseCategory,
    month: LocalDate,
    stats: CategoryDetailStats?,
    onBackClick: () -> Unit,
    annual: Boolean = false,
    onSeeAllExpenses: () -> Unit,
    onFrequentExpenseClick: (FrequentExpense) -> Unit,
    onLabelClick: (String) -> Unit,
    trend: List<MonthlyTotal> = stats?.trend.orEmpty(),
    trendRange: Int = 0,
    onTrendRangeChange: (Int) -> Unit = {},
    trendShownCount: Int = trend.size,
    onTrendVisibleCountChanged: (Int) -> Unit = {},
    trendAvailableRanges: List<Int> = ALL_MONTH_RANGES,
    trendTrackingStart: LocalDate? = null,
    snackbarHost: @Composable () -> Unit = {}
) {
    val period = if (annual) month.year.toString() else monthToString(month)
    val periodState = rememberDockingSubtitleState()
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
                title = stringResource(id = category.nameRes),
                subtitle = period,
                subtitleStyle = periodStyle,
                subtitleColor = MaterialTheme.colorScheme.onSurface,
                state = periodState,
                onNavigationClick = onBackClick
            )

            Column(
                modifier = Modifier
                    .testTag("category_detail_scroll")
                    .widthIn(max = BottomSheetDefaults.SheetMaxWidth)
                    .fillMaxHeight()
                    .align(Alignment.CenterHorizontally)
                    .dockingSubtitleScroll(periodState)
            ) {
                Header(category = category, period = period, periodState = periodState)

                if (stats != null) {
                    StatsGrid(stats = stats, year = month.year, annual = annual)
                    TrendCard(
                        colors = category.colors,
                        trend = trend,
                        range = trendRange,
                        onRangeChange = onTrendRangeChange,
                        shownCount = trendShownCount,
                        onVisibleCountChanged = onTrendVisibleCountChanged,
                        availableRanges = trendAvailableRanges,
                        trackingStart = trendTrackingStart
                    )

                    if (stats.topExpenses.isNotEmpty()) {
                        SectionTitle(text = stringResource(id = R.string.biggest_expenses))
                        stats.topExpenses.forEachIndexed { index, expense ->
                            TransactionListItem(
                                transaction = expense,
                                indexInGroup = index,
                                countInGroup = stats.topExpenses.size,
                                supportingText = expense.getDateString()
                            )
                        }
                    }

                    if (stats.labels.isNotEmpty()) {
                        SectionTitle(text = stringResource(id = R.string.by_label))
                        stats.labels.forEachIndexed { index, label ->
                            DetailRow(
                                title = label.label,
                                subtitle = null,
                                value = doubleToPrice(label.total),
                                index = index,
                                count = stats.labels.size,
                                modifier = Modifier.testTag("category_label_item"),
                                onClick = { onLabelClick(label.label) }
                            )
                        }
                    }

                    if (stats.frequent.isNotEmpty()) {
                        SectionTitle(text = stringResource(id = R.string.most_frequent))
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
                            .testTag("category_see_all")
                            .fillMaxWidth()
                            .height(56.dp)
                            .padding(horizontal = 16.dp),
                        onClick = onSeeAllExpenses,
                        shapes = ButtonDefaults.shapes()
                    ) {
                        Text(text = stringResource(id = R.string.see_all_expenses))
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

// Shared by the header and the top bar, where the period moves on scroll.
private val periodStyle: TextStyle
    @Composable get() = MaterialTheme.typography.titleLarge.inMotion()

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun Header(category: ExpenseCategory, period: String, periodState: DockingSubtitleState) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CategoryIcon(
            category = category,
            size = IconButtonDefaults.largeContainerSize().height,
            iconSize = IconButtonDefaults.largeIconSize,
            shape = MaterialShapes.Cookie12Sided.toShape()
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            modifier = Modifier.dockingSubtitle(periodState),
            text = period,
            style = periodStyle,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = stringResource(id = category.descriptionRes),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun StatsGrid(stats: CategoryDetailStats, year: Int, annual: Boolean) {
    Column(
        modifier = Modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            StatCard(
                modifier = Modifier.weight(1f),
                label = stringResource(id = if (annual) R.string.category_year_spending else R.string.category_month_spending),
                value = doubleToPrice(stats.total),
                extra = {
                    SpendingChangeChip(
                        change = stats.change,
                        textStyle = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal)
                    )
                }
            )
            StatCard(
                modifier = Modifier.weight(1f),
                label = stringResource(id = R.string.monthly_average),
                value = doubleToPrice(stats.average),
                extra = {
                    StatExtra(
                        text = if (annual) {
                            pluralStringResource(R.plurals.average_over_months, stats.averageMonths, stats.averageMonths)
                        } else {
                            stringResource(id = R.string.category_month_spending_description)
                        }
                    )
                }
            )
        }
        Row(
            modifier = Modifier.height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (annual) {
                val peak = stats.peakMonth
                StatCard(
                    modifier = Modifier.weight(1f),
                    label = stringResource(id = R.string.peak_month),
                    value = doubleToPrice(peak?.value ?: 0.0),
                    extra = {
                        if (peak != null) StatExtra(text = monthNameToString(LocalDate.of(peak.year, peak.month, 1)))
                    }
                )
            } else {
                StatCard(
                    modifier = Modifier.weight(1f),
                    label = stringResource(id = R.string.year_to_date),
                    value = doubleToPrice(stats.yearToDate ?: 0.0),
                    extra = { StatExtra(text = year.toString()) }
                )
            }
            StatCard(
                modifier = Modifier.weight(1f),
                label = stringResource(id = if (annual) R.string.share_of_year else R.string.share_of_month),
                value = doubleToPercent(stats.share),
                extra = { StatExtra(text = stringResource(id = R.string.share_of_month_description)) }
            )
        }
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TrendCard(
    colors: CategoryColors,
    trend: List<MonthlyTotal>,
    range: Int,
    onRangeChange: (Int) -> Unit,
    shownCount: Int,
    onVisibleCountChanged: (Int) -> Unit,
    availableRanges: List<Int>,
    trackingStart: LocalDate?
) {
    // Index into trend; -1 selects none, showing the average.
    var selectedMonth by rememberSaveable { mutableIntStateOf(-1) }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 16.dp),
        shape = ListItemDefaults.shapes().selectedShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)) {
            Text(
                modifier = Modifier.padding(bottom = 8.dp),
                text = stringResource(id = R.string.spending_trend),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            MonthlyRangeLineChart(
                totals = trend,
                shownCount = shownCount,
                selectedRange = range,
                onSelectedRangeChange = onRangeChange,
                selectedMonth = selectedMonth,
                onSelectedMonthChange = { selectedMonth = it },
                availableRanges = availableRanges,
                trackingStart = trackingStart,
                onVisibleCountChanged = onVisibleCountChanged,
                colors = colors.text(isSystemInDarkTheme()).let { LineChartDefaults.colors(lineColor = it, pointColor = it) },
                selectedPointShape = MaterialShapes.SoftBurst
            )
        }
    }
}

/** Fixed sample data for previews and screenshots: Dining over the year up to [month]. */
fun sampleCategoryDetailStats(month: LocalDate): CategoryDetailStats =
    buildCategoryDetail(month, sampleDiningExpenses(month), monthTotalAll = 1140.0)

/** Like [sampleCategoryDetailStats], for the year up to [month]; tracking starts with the sample's first month. */
fun sampleAnnualCategoryDetailStats(month: LocalDate): CategoryDetailStats =
    buildAnnualCategoryDetail(
        lastMonth = month,
        expenses = sampleDiningExpenses(month),
        yearTotalAll = 4660.0,
        trackingStart = month.minusMonths(11)
    )

// Twelve months up to [month], newest first.
private fun sampleDiningExpenses(month: LocalDate): List<Expense> {
    val dining = ExpenseCategories.get(5)
    val monthlyTotals =
        listOf(180.0, 240.0, 210.0, 260.0, 300.0, 230.0, 270.0, 250.0, 310.0, 285.0, 0.0, 320.0)
    return monthlyTotals.flatMapIndexed { index, total ->
        val date = month.minusMonths((monthlyTotals.size - 1 - index).toLong()).withDayOfMonth(10)
        if (total == 0.0) {
            emptyList()
        } else {
            listOf(
                sampleExpense(
                    "Sushi Bar",
                    total * 0.2,
                    date,
                    dining.id,
                    listOf("Dinner"),
                    "s$index"
                ),
                sampleExpense(
                    "Sushi Bar",
                    total * 0.2,
                    date.plusDays(12),
                    dining.id,
                    listOf("Dinner"),
                    "t$index"
                ),
                sampleExpense(
                    "Pizzeria Da Mario",
                    total * 0.35,
                    date.plusDays(5),
                    dining.id,
                    listOf("Dinner", "Friends"),
                    "p$index"
                ),
                sampleExpense(
                    "Coffee",
                    total * 0.25,
                    date.plusDays(9),
                    dining.id,
                    emptyList(),
                    "c$index"
                ),
            )
        }
    }.sortedWith(compareByDescending<Expense> { it.year }.thenByDescending { it.month }
        .thenByDescending { it.day })
}

private fun sampleExpense(
    name: String,
    price: Double,
    date: LocalDate,
    category: Int,
    labels: List<String>,
    id: String
) =
    Expense(
        name = name,
        price = price,
        year = date.year,
        month = date.monthValue,
        day = date.dayOfMonth,
        category = category,
        labels = labels,
        id = id
    )

@Preview(showBackground = true)
@Composable
fun CategoryDetailPreview() {
    MyFinanceTheme {
        val month = LocalDate.of(2024, 5, 1)
        CategoryDetailContent(
            category = ExpenseCategories.get(5),
            month = month,
            stats = sampleCategoryDetailStats(month),
            onBackClick = {},
            onSeeAllExpenses = {},
            onFrequentExpenseClick = {},
            onLabelClick = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun CategoryDetailAnnualPreview() {
    MyFinanceTheme {
        val month = LocalDate.of(2024, 5, 1)
        CategoryDetailContent(
            category = ExpenseCategories.get(5),
            month = month,
            annual = true,
            stats = sampleAnnualCategoryDetailStats(month),
            onBackClick = {},
            onSeeAllExpenses = {},
            onFrequentExpenseClick = {},
            onLabelClick = {}
        )
    }
}
