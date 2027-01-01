package com.frafio.myfinance.features.add

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.frafio.myfinance.R
import com.frafio.myfinance.core.components.AnimatedChipRow
import com.frafio.myfinance.core.components.AppTopBar
import com.frafio.myfinance.core.components.AvatarLetter
import com.frafio.myfinance.core.components.ChipItem
import com.frafio.myfinance.core.components.ConnectedPair
import com.frafio.myfinance.core.components.CustomIconImage
import com.frafio.myfinance.core.components.rememberImeTargetInsets
import com.frafio.myfinance.core.components.AppDatePickerDialog
import com.frafio.myfinance.core.components.SwipeableSnackbarHost
import com.frafio.myfinance.core.data.model.CustomIcon
import com.frafio.myfinance.core.data.model.ExpenseCategories
import com.frafio.myfinance.core.navigation.MyFinanceAppState
import com.frafio.myfinance.core.navigation.RootKey
import com.frafio.myfinance.core.navigation.rememberMyFinanceAppState
import com.frafio.myfinance.core.theme.MyFinanceTheme
import com.frafio.myfinance.features.add.components.AmountField
import com.frafio.myfinance.features.add.components.CategoryGrid
import com.frafio.myfinance.features.add.components.DateButtons
import com.frafio.myfinance.features.add.components.FormError
import com.frafio.myfinance.features.expenses.components.LabelsSheet
import java.time.LocalDate
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.ui.text.font.FontWeight
import com.frafio.myfinance.core.data.enums.db.FinanceCode
import com.frafio.myfinance.core.data.enums.db.FirestoreEnums
import kotlinx.coroutines.flow.first

@Composable
fun AddScreen(
    appState: MyFinanceAppState,
    viewModel: AddViewModel,
    onBackClick: () -> Unit
) {
    val focusManager = LocalFocusManager.current

    val isAdding by viewModel.isAdding.collectAsStateWithLifecycle()
    val allLabels by viewModel.allLabels.collectAsStateWithLifecycle()
    val labelIcons by viewModel.labelIcons.collectAsStateWithLifecycle()
    val currencyCode by viewModel.currencyCode.collectAsStateWithLifecycle()

    val nameState = rememberTextFieldState(viewModel.name)
    val priceState = rememberTextFieldState(viewModel.priceString)

    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var showLabelsSheet by rememberSaveable { mutableStateOf(false) }

    var nameError by remember { mutableStateOf<Int?>(null) }
    var priceError by remember { mutableStateOf<Int?>(null) }
    var categoryError by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(nameState.text) {
        nameError = null
    }

    LaunchedEffect(priceState.text) {
        priceError = null
    }

    AddScreen(
        appState = appState,
        isAdding = isAdding,
        nameState = nameState,
        priceState = priceState,
        date = viewModel.date,
        today = viewModel.today,
        onDateSelected = { viewModel.date = it },
        onOtherDateClick = {
            focusManager.clearFocus()
            showDatePicker = true
        },
        category = viewModel.category,
        onCategorySelected = {
            viewModel.category = it
            categoryError = null
        },
        labels = viewModel.labels,
        labelIcons = labelIcons,
        onLabelClick = {
            focusManager.clearFocus()
            showLabelsSheet = true
        },
        onLabelCheckedChanged = viewModel::onLabelCheckedChanged,
        navKey = viewModel.navKey,
        onNavKeyChange = { newNavKey ->
            viewModel.navKey = newNavKey
            nameError = null
            priceError = null
            categoryError = null
        },
        onSaveClick = {
            focusManager.clearFocus()

            val name = nameState.text.toString().trim()
            val priceString = priceState.text.toString().trim()
            var hasError = false

            if (name.isEmpty()) {
                nameError = FinanceCode.EMPTY_NAME.messageRes
                hasError = true
            } else if (name in FirestoreEnums.NAMES.TOTAL.reserved) {
                nameError = FinanceCode.WRONG_NAME_TOTAL.messageRes
                hasError = true
            }

            if (priceString.isEmpty()) {
                priceError = FinanceCode.EMPTY_AMOUNT.messageRes
                hasError = true
            } else if (priceString.toDoubleOrNull() == null || priceString.toDouble() == 0.0) {
                priceError = FinanceCode.WRONG_AMOUNT.messageRes
                hasError = true
            }

            if (viewModel.navKey.expenseCode != AddViewModel.REQUEST_INCOME_CODE && viewModel.category == -1) {
                categoryError = FinanceCode.EMPTY_CATEGORY.messageRes
                hasError = true
            }

            if (!hasError) {
                viewModel.onAddButtonClick(
                    name = name,
                    priceString = priceString,
                    category = viewModel.category,
                    year = viewModel.year,
                    month = viewModel.month,
                    day = viewModel.day,
                    labels = viewModel.labels
                )
            }
        },
        onBackClick = onBackClick,
        nameError = nameError?.let { stringResource(it) },
        priceError = priceError?.let { stringResource(it) },
        categoryError = categoryError?.let { stringResource(it) },
        currencyCode = currencyCode
    )

    LabelsSheet(
        show = showLabelsSheet,
        onDismiss = {
            if (showLabelsSheet) {
                showLabelsSheet = false
            }
        },
        labels = allLabels,
        labelIcons = labelIcons,
        selectedLabels = viewModel.labels,
        onLabelCheckedChanged = viewModel::onLabelCheckedChanged
    )

    AppDatePickerDialog(
        show = showDatePicker,
        onDismiss = {
            if (showDatePicker) {
                showDatePicker = false
            }
        },
        onDateSelected = {
            viewModel.date = it
            if (showDatePicker) {
                showDatePicker = false
            }
        },
        initialDate = viewModel.date
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddScreen(
    appState: MyFinanceAppState,
    isAdding: Boolean,
    nameState: TextFieldState,
    priceState: TextFieldState,
    date: LocalDate,
    today: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    onOtherDateClick: () -> Unit,
    category: Int,
    onCategorySelected: (Int) -> Unit,
    labels: List<String>,
    labelIcons: Map<String, CustomIcon>,
    onLabelClick: () -> Unit,
    onLabelCheckedChanged: (String, Boolean) -> Unit,
    navKey: RootKey.AddEditTransaction,
    onNavKeyChange: (RootKey.AddEditTransaction) -> Unit,
    onSaveClick: () -> Unit,
    onBackClick: () -> Unit,
    nameError: String? = null,
    priceError: String? = null,
    categoryError: String? = null,
    currencyCode: String = "EUR"
) {
    val isExpense = navKey.expenseCode == AddViewModel.REQUEST_EXPENSE_CODE

    val amountFocusRequester = remember { FocusRequester() }
    val windowInfo = LocalWindowInfo.current
    // Only once, and not when the form is already filled in.
    var isAmountFocusPending by rememberSaveable { mutableStateOf(navKey.transaction == null) }
    LaunchedEffect(Unit) {
        if (isAmountFocusPending) {
            // Before that the keyboard wouldn't open, such as when a launcher shortcut starts the app.
            snapshotFlow { windowInfo.isWindowFocused }.first { it }
            amountFocusRequester.requestFocus()
            isAmountFocusPending = false
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        snackbarHost = {
            SwipeableSnackbarHost(hostState = appState.snackbarHostState)
        },
        // Edge-to-edge disables adjustResize: the form must make room for the keyboard itself.
        contentWindowInsets = ScaffoldDefaults.contentWindowInsets.union(rememberImeTargetInsets())
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            AppTopBar(
                title = {
                    if (navKey.requestType == RootKey.RequestType.Add) {
                        ConnectedPair(
                            first = stringResource(R.string.expense),
                            second = stringResource(R.string.income),
                            selectedIndex = if (isExpense) 0 else 1,
                            onSelect = { index ->
                                onNavKeyChange(
                                    navKey.copy(expenseCode = if (index == 0) AddViewModel.REQUEST_EXPENSE_CODE else AddViewModel.REQUEST_INCOME_CODE)
                                )
                            },
                            secondModifier = Modifier.testTag("add_type_income"),
                            enabled = !isAdding
                        )
                    } else {
                        Text(
                            text = stringResource(if (isExpense) R.string.expense else R.string.income),
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                },
                onNavigationClick = onBackClick,
                navigationIcon = R.drawable.ic_close_filled,
                navigationContentDescription = stringResource(id = R.string.close),
                navigationModifier = Modifier.testTag("add_close_button"),
                action = {
                    FilledIconButton(
                        modifier = Modifier
                            .testTag("add_save_button")
                            .padding(end = 4.dp)
                            .width(52.dp),
                        onClick = onSaveClick,
                        enabled = !isAdding,
                        shapes = IconButtonDefaults.shapes()
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_check_filled),
                            contentDescription = stringResource(R.string.save),
                        )
                    }
                }
            )

            Column(
                modifier = Modifier
                    .widthIn(max = BottomSheetDefaults.SheetMaxWidth)
                    .align(Alignment.CenterHorizontally)
                    .verticalScroll(rememberScrollState())
            ) {
                AmountField(
                    modifier = Modifier.focusRequester(amountFocusRequester),
                    priceState = priceState,
                    priceError = priceError,
                    enabled = !isAdding,
                    currencyCode = currencyCode
                )

                NameAndLabelsCard(
                    nameState = nameState,
                    nameError = nameError,
                    isAdding = isAdding,
                    navKey = navKey,
                    category = category,
                    labels = labels,
                    labelIcons = labelIcons,
                    onLabelClick = onLabelClick,
                    onLabelCheckedChanged = onLabelCheckedChanged
                )

                AnimatedVisibility(
                    visible = isExpense,
                    enter = fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()) + expandVertically(MaterialTheme.motionScheme.fastSpatialSpec()),
                    exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) + shrinkVertically(MaterialTheme.motionScheme.fastSpatialSpec())
                ) {
                    CategoryGrid(
                        category = category,
                        onCategorySelected = onCategorySelected,
                        error = categoryError,
                        enabled = !isAdding
                    )
                }

                DateButtons(
                    date = date,
                    today = today,
                    onDateSelected = onDateSelected,
                    onOtherDateClick = onOtherDateClick,
                    enabled = !isAdding
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NameAndLabelsCard(
    nameState: TextFieldState,
    nameError: String?,
    isAdding: Boolean,
    navKey: RootKey.AddEditTransaction,
    category: Int,
    labels: List<String>,
    labelIcons: Map<String, CustomIcon>,
    onLabelClick: () -> Unit,
    onLabelCheckedChanged: (String, Boolean) -> Unit
) {
    val focusManager = LocalFocusManager.current
    val isExpense = navKey.expenseCode == AddViewModel.REQUEST_EXPENSE_CODE
    val placeholderColor by animateColorAsState(
        targetValue = if (nameError != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 16.dp),
        shape = ListItemDefaults.shapes().selectedShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TransactionIcon(
                isExpense = isExpense,
                name = nameState.text.toString().trim(),
                category = category,
                modifier = Modifier
                    .padding(start = 16.dp)
                    .padding(vertical = 16.dp)
            )

            Column(modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    TextField(
                        state = nameState,
                        placeholder = {
                            Text(
                                text = stringResource(
                                    id = if (isExpense)
                                        R.string.expense_name
                                    else
                                        R.string.income_name
                                ),
                                style = MaterialTheme.typography.headlineSmall
                            )
                        },
                        modifier = Modifier
                            .testTag("add_name_field")
                            .fillMaxWidth()
                            .padding(end = 16.dp),
                        enabled = !isAdding,
                        textStyle = MaterialTheme.typography.headlineSmall,
                        trailingIcon = {
                            if (nameState.text.isNotEmpty() && !isAdding) {
                                IconButton(onClick = { nameState.edit { replace(0, length, "") } }) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_cancel_filled),
                                        contentDescription = stringResource(id = R.string.clear)
                                    )
                                }
                            }
                        },
                        isError = nameError != null,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            disabledContainerColor = Color.Transparent,
                            errorContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            disabledIndicatorColor = Color.Transparent,
                            errorIndicatorColor = Color.Transparent,
                            focusedPlaceholderColor = placeholderColor,
                            unfocusedPlaceholderColor = placeholderColor,
                            errorPlaceholderColor = placeholderColor,
                            errorTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            autoCorrectEnabled = false,
                            imeAction = ImeAction.Done
                        ),
                        onKeyboardAction = { focusManager.clearFocus() },
                        lineLimits = TextFieldLineLimits.SingleLine
                    )
                    FormError(
                        error = nameError,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .offset(y = 2.dp)
                            .padding(start = 16.dp)
                    )
                }

                // Keeps the error away from the labels.
                AnimatedVisibility(
                    visible = isExpense && nameError != null,
                    enter = expandVertically(MaterialTheme.motionScheme.fastSpatialSpec()),
                    exit = shrinkVertically(MaterialTheme.motionScheme.fastSpatialSpec())
                ) {
                    Spacer(modifier = Modifier.height(10.dp))
                }
// ...

                AnimatedVisibility(
                    visible = isExpense,
                    enter = fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()) + expandVertically(MaterialTheme.motionScheme.fastSpatialSpec()),
                    exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) + shrinkVertically(MaterialTheme.motionScheme.fastSpatialSpec())
                ) {
                    val labelChips = labels.distinct().map { label ->
                        ChipItem(key = "label_$label") {
                            LabelChip(
                                label = label,
                                icon = labelIcons[label],
                                onClick = { onLabelCheckedChanged(label, false) }
                            )
                        }
                    }
                    AnimatedChipRow(
                        chips = labelChips + ChipItem(key = "add") { AddLabelChip(onClick = onLabelClick) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                    )
                }
            }
        }
    }
}

/** The category of an expense or the first letter of an income, as in the lists; the type until then. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TransactionIcon(
    isExpense: Boolean,
    name: String,
    category: Int,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(64.dp)
            .clip(MaterialShapes.Cookie12Sided.toShape())
            .background(MaterialTheme.colorScheme.secondaryContainer),
        contentAlignment = Alignment.Center
    ) {
        if (!isExpense && name.isNotEmpty()) {
            AvatarLetter(
                text = name,
                modifier = Modifier.semantics { hideFromAccessibility() }
            )
        } else {
            val iconRes = if (isExpense) {
                ExpenseCategories.all.find { it.id == category }?.iconRes ?: R.drawable.ic_shortcut_payments_outline
            } else {
                R.drawable.ic_shortcut_account_balance_filled
            }
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun LabelChip(
    label: String,
    icon: CustomIcon?,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(AssistChipDefaults.shape)
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .clickable(onClickLabel = stringResource(id = R.string.remove), role = Role.Button) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            CustomIconImage(
                icon = icon,
                defaultRes = R.drawable.ic_sell_filled,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                size = 16.dp
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                fontWeight = FontWeight.Normal
            )
            Icon(
                modifier = Modifier.size(16.dp),
                painter = painterResource(id = R.drawable.ic_close_filled),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

@Composable
fun AddLabelChip(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(AssistChipDefaults.shape)
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .clickable(role = Role.Button) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            modifier = Modifier
                .padding(horizontal = 8.dp, vertical = 4.dp)
                .size(AssistChipDefaults.IconSize),
            painter = painterResource(id = R.drawable.ic_add_filled),
            contentDescription = stringResource(id = R.string.add_label),
            tint = MaterialTheme.colorScheme.onSecondaryContainer
        )
    }
}

@Preview(showBackground = true)
@Composable
fun AddScreenPreview() {
    MyFinanceTheme {
        val appState = rememberMyFinanceAppState()
        AddScreen(
            appState = appState,
            isAdding = false,
            nameState = rememberTextFieldState("Test Expense"),
            priceState = rememberTextFieldState("10.0"),
            date = LocalDate.of(2026, 5, 29),
            today = LocalDate.of(2026, 5, 29),
            onDateSelected = {},
            onOtherDateClick = {},
            category = 1,
            onCategorySelected = {},
            labels = listOf("Dinner", "Cheat Meal"),
            labelIcons = mapOf("Dinner" to CustomIcon.Emoji("🍝")),
            onLabelClick = {},
            onLabelCheckedChanged = { _, _ -> },
            navKey = RootKey.AddEditTransaction(
                requestType = RootKey.RequestType.Add,
                expenseCode = AddViewModel.REQUEST_EXPENSE_CODE
            ),
            onNavKeyChange = {},
            onSaveClick = {},
            onBackClick = {},
            nameError = "Error message",
            priceError = "Error message",
            categoryError = "Error message"
        )
    }
}
