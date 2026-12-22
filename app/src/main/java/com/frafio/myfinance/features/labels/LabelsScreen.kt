package com.frafio.myfinance.features.labels

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.frafio.myfinance.R
import com.frafio.myfinance.core.components.AppTopBar
import com.frafio.myfinance.core.components.ConfirmationSheetDialog
import com.frafio.myfinance.core.components.CustomIconImage
import com.frafio.myfinance.core.components.EmptyStateTransition
import com.frafio.myfinance.core.components.EmptyView
import com.frafio.myfinance.core.components.IconPickerSheet
import com.frafio.myfinance.core.components.SectionTitle
import com.frafio.myfinance.core.components.SwipeableSnackbarHost
import com.frafio.myfinance.core.components.animateScrollToEntry
import com.frafio.myfinance.core.components.rememberImeTargetInsets
import com.frafio.myfinance.core.data.model.CustomIcon
import com.frafio.myfinance.core.data.model.EmojiCatalog
import com.frafio.myfinance.core.data.model.IconCatalog
import com.frafio.myfinance.core.navigation.MyFinanceAppState
import com.frafio.myfinance.core.theme.MyFinanceTheme
import com.frafio.myfinance.core.utils.dateRangeToString
import com.frafio.myfinance.core.utils.doubleToPrice
import java.time.LocalDate
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private const val KEYBOARD_CLOSE_TIMEOUT_MS = 500L

private val CustomIconSaver = Saver<CustomIcon?, String>(save = { it?.encoded }, restore = CustomIcon::decode)

/** With [startEditing] the screen opens in edit mode, and going back closes it instead of ending the edit mode. */
@Composable
fun LabelsScreen(
    appState: MyFinanceAppState,
    viewModel: LabelsViewModel,
    startEditing: Boolean,
    onBackClick: () -> Unit,
    onLabelClick: (String) -> Unit
) {
    val groups by viewModel.groups.collectAsStateWithLifecycle()
    val editingLabel by viewModel.editingLabel.collectAsStateWithLifecycle()

    var isEditing by rememberSaveable { mutableStateOf(startEditing) }
    var showDeletionConfirmationSheet by remember { mutableStateOf(value = false) }

    // Ready before the icon picker opens.
    val context = LocalContext.current
    LaunchedEffect(isEditing) {
        if (isEditing) {
            launch { IconCatalog.load(context) }
            launch { EmojiCatalog.load(context) }
        }
    }

    val backEndsEditing = isEditing && !startEditing
    BackHandler(enabled = backEndsEditing) { isEditing = false }

    ConfirmationSheetDialog(
        show = showDeletionConfirmationSheet,
        onDismiss = {
            if (showDeletionConfirmationSheet) {
                showDeletionConfirmationSheet = false
            }
            viewModel.setEditingLabel(null)
        },
        headerText = R.string.delete_label_confirmation,
        actionIcon = R.drawable.ic_delete_outline,
        actionText = R.string.delete_permanently,
        onActionClick = {
            editingLabel?.let { viewModel.deleteLabel(it) }
            if (showDeletionConfirmationSheet) {
                showDeletionConfirmationSheet = false
            }
            viewModel.setEditingLabel(null)
        }
    )

    LabelsContent(
        groups = groups,
        isEditing = isEditing,
        onStartEditing = { isEditing = true },
        onBackClick = { if (backEndsEditing) isEditing = false else onBackClick() },
        onLabelClick = onLabelClick,
        onAddLabel = viewModel::addLabel,
        onDeleteLabel = {
            viewModel.setEditingLabel(it)
            showDeletionConfirmationSheet = true
        },
        onEditLabel = { old, new -> viewModel.editLabel(old, new) },
        onSetIcon = viewModel::setLabelIcon,
        snackbarHost = { SwipeableSnackbarHost(hostState = appState.snackbarHostState) }
    )
}

/**
 * [groups] is null while loading. With [isEditing] labels can be added, renamed and deleted instead of opened;
 * going back during a rename only cancels it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LabelsContent(
    groups: List<LabelGroup>?,
    isEditing: Boolean,
    onStartEditing: () -> Unit,
    onBackClick: () -> Unit,
    onLabelClick: (String) -> Unit,
    onAddLabel: (String, CustomIcon?) -> Unit,
    onDeleteLabel: (String) -> Unit,
    onEditLabel: (String, String) -> Unit,
    onSetIcon: (String, CustomIcon?) -> Unit,
    snackbarHost: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current

    val newLabelState = rememberTextFieldState()
    var newLabelIcon by rememberSaveable(stateSaver = CustomIconSaver) { mutableStateOf(null) }
    val clearNewLabel = {
        newLabelState.clearText()
        newLabelIcon = null
    }
    // Leaving edit mode discards the rename.
    var renamingLabel by remember(isEditing) { mutableStateOf<String?>(null) }
    val editLabelState = rememberTextFieldState()
    val cancelRename = {
        renamingLabel = null
        editLabelState.clearText()
    }
    BackHandler(enabled = renamingLabel != null, onBack = cancelRename)
    val focusRequester = remember { FocusRequester() }
    val listState = rememberLazyListState()
    var addedLabel by remember { mutableStateOf<String?>(null) }

    val allLabels = remember(groups) { groups.orEmpty().flatMap { group -> group.summaries.map { it.label } } }

    val labelKeys = remember { LabelKeys() }
    val keys = remember(allLabels) { labelKeys.keysFor(allLabels) }

    // Leaving edit mode also discards a half-typed label.
    LaunchedEffect(isEditing) {
        if (!isEditing) {
            clearNewLabel()
            focusManager.clearFocus()
        }
    }

    LaunchedEffect(renamingLabel) {
        if (renamingLabel != null) {
            focusRequester.requestFocus()
        }
    }

    val imeInsets = rememberImeTargetInsets()
    val imeBottom by rememberUpdatedState(imeInsets.getBottom(LocalDensity.current))

    // The list keeps its position by key, so a label added above the visible rows would stay hidden.
    LaunchedEffect(groups, addedLabel) {
        val label = addedLabel ?: return@LaunchedEffect
        // One null per section title.
        val rows = groups.orEmpty().flatMap { group -> listOf(null) + group.summaries.map { it.label } }
        val index = rows.indexOf(label)
        if (index > 0) {
            // The closing keyboard still shortens the list.
            withTimeoutOrNull(KEYBOARD_CLOSE_TIMEOUT_MS.milliseconds) { snapshotFlow { imeBottom }.first { it == 0 } }
            listState.animateScrollToEntry(index, headerIndex = rows.subList(0, index).lastIndexOf(null))
            addedLabel = null
        }
    }

    val fadeSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val scaleSpec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val slideSpec = MaterialTheme.motionScheme.fastSpatialSpec<IntOffset>()

    // Null is the label being created. It stays set while the sheet closes.
    var iconLabel by remember { mutableStateOf<String?>(null) }
    var showIconPicker by remember { mutableStateOf(value = false) }
    val pickIcon = { label: String? ->
        cancelRename()
        focusManager.clearFocus()
        iconLabel = label
        showIconPicker = true
    }

    val newLabel = newLabelState.text.trim().toString()
    val isLabelValid = groups != null && newLabel.isNotEmpty() && allLabels.none { it.equals(newLabel, ignoreCase = true) }

    Scaffold(
        modifier = modifier,
        snackbarHost = snackbarHost,
        containerColor = MaterialTheme.colorScheme.surface,
        // Edge-to-edge disables adjustResize: the list must make room for the keyboard itself.
        contentWindowInsets = ScaffoldDefaults.contentWindowInsets.union(imeInsets)
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AppTopBar(
                title = { Text(text = stringResource(id = R.string.labels)) },
                onNavigationClick = { if (renamingLabel != null) cancelRename() else onBackClick() },
                action = {
                    AnimatedVisibility(
                        visible = !isEditing,
                        enter = fadeIn(fadeSpec) + scaleIn(scaleSpec),
                        exit = fadeOut(fadeSpec) + scaleOut(scaleSpec)
                    ) {
                        IconButton(
                            modifier = Modifier
                                .testTag("labels_manage")
                                .padding(end = 4.dp),
                            onClick = onStartEditing,
                            shapes = IconButtonDefaults.shapes()
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_edit_outline),
                                contentDescription = stringResource(id = R.string.manage_labels),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            )

            AnimatedVisibility(
                visible = isEditing,
                enter = fadeIn(fadeSpec) + expandVertically(MaterialTheme.motionScheme.fastSpatialSpec()),
                exit = fadeOut(fadeSpec) + shrinkVertically(MaterialTheme.motionScheme.fastSpatialSpec())
            ) {
                NewLabelItem(
                    modifier = Modifier.widthIn(max = BottomSheetDefaults.SheetMaxWidth),
                    state = newLabelState,
                    icon = newLabelIcon,
                    isValid = isLabelValid,
                    onIconClick = { pickIcon(null) },
                    onClear = clearNewLabel,
                    onConfirm = {
                        addedLabel = newLabel
                        onAddLabel(newLabel, newLabelIcon)
                        clearNewLabel()
                        focusManager.clearFocus()
                    }
                )
            }

            EmptyStateTransition(
                isEmpty = groups?.isEmpty(),
                modifier = Modifier.fillMaxSize()
            ) { isEmpty ->
                when (isEmpty) {
                    null -> Unit
                    true -> EmptyView(
                        modifier = Modifier.fillMaxSize(),
                        image = R.drawable.image_file_searching_rafiki,
                        message = R.string.warning_labels
                    )

                    false -> LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .testTag("labels_list")
                            .widthIn(max = BottomSheetDefaults.SheetMaxWidth)
                    ) {
                        groups.orEmpty().forEach { group ->
                            item(key = "group_${group.year}") {
                                SectionTitle(
                                    text = group.year?.toString() ?: stringResource(id = R.string.no_expenses),
                                    modifier = Modifier.animateItem(fadeSpec, slideSpec, fadeSpec)
                                )
                            }
                            itemsIndexed(
                                items = group.summaries,
                                key = { _, summary -> "label_${keys[summary.label]}" }
                            ) { index, summary ->
                                val label = summary.label
                                LabelItem(
                                    modifier = Modifier.animateItem(fadeSpec, slideSpec, fadeSpec),
                                    summary = summary,
                                    allLabels = allLabels,
                                    isEditing = isEditing,
                                    isRenaming = renamingLabel == label,
                                    editLabelState = editLabelState,
                                    onClick = { onLabelClick(label) },
                                    onEditClick = {
                                        editLabelState.setTextAndPlaceCursorAtEnd(label)
                                        renamingLabel = label
                                    },
                                    onDeleteClick = { onDeleteLabel(label) },
                                    onIconClick = { pickIcon(label) },
                                    onConfirmEdit = {
                                        val newName = editLabelState.text.trim().toString()
                                        labelKeys.onRename(label, newName)
                                        onEditLabel(label, newName)
                                        renamingLabel = null
                                    },
                                    onCancelEdit = cancelRename,
                                    focusRequester = focusRequester,
                                    index = index,
                                    count = group.summaries.size
                                )
                            }
                        }

                        item(key = "bottom_space") { Spacer(modifier = Modifier.animateItem(fadeSpec, slideSpec, fadeSpec).height(16.dp)) }
                    }
                }
            }
        }
    }

    IconPickerSheet(
        show = showIconPicker,
        title = iconLabel ?: newLabel.ifEmpty { stringResource(id = R.string.create_label) },
        current = if (iconLabel == null) newLabelIcon else groups.orEmpty().flatMap { it.summaries }.find { it.label == iconLabel }?.icon,
        defaultRes = R.drawable.ic_sell_filled,
        onPick = { icon -> iconLabel?.let { onSetIcon(it, icon) } ?: run { newLabelIcon = icon } },
        onDismiss = { showIconPicker = false }
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NewLabelItem(
    state: TextFieldState,
    icon: CustomIcon?,
    isValid: Boolean,
    onIconClick: () -> Unit,
    onClear: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier
) {
    SegmentedListItem(
        colors = ListItemDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        shapes = ListItemDefaults.shapes(
            shape = ListItemDefaults.shapes().selectedShape
        ),
        leadingContent = {
            EditableIcon(
                isEditable = true,
                showBadge = icon != null,
                description = stringResource(id = R.string.choose_icon),
                shape = MaterialShapes.Cookie12Sided.toShape(),
                onClick = onIconClick
            ) {
                CustomIconImage(
                    icon = icon,
                    defaultRes = R.drawable.ic_add_filled,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        },
        content = {
            BasicTextField(
                state = state,
                modifier = Modifier.fillMaxWidth(),
                textStyle = LocalTextStyle.current.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Done,
                    keyboardType = KeyboardType.Text
                ),
                onKeyboardAction = { if (isValid) onConfirm() },
                lineLimits = TextFieldLineLimits.SingleLine,
                decorator = { innerTextField ->
                    if (state.text.isEmpty()) {
                        Text(
                            text = stringResource(id = R.string.create_label),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    innerTextField()
                }
            )
        },
        trailingContent = {
            Row {
                if (state.text.isNotEmpty() || icon != null) {
                    IconButton(onClick = onClear) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_cancel_filled),
                            contentDescription = stringResource(id = R.string.clear)
                        )
                    }
                }
                if (state.text.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(14.dp))
                    FilledIconButton(
                        onClick = onConfirm,
                        enabled = isValid,
                        shapes = IconButtonDefaults.shapes(
                            shape = IconButtonDefaults.smallSquareShape,
                        )
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_check_filled),
                            contentDescription = stringResource(id = R.string.confirm)
                        )
                    }
                }
            }
        },
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 8.dp)
    )
}

@Composable
fun LabelItem(
    modifier: Modifier = Modifier,
    summary: LabelSummary,
    allLabels: List<String>,
    isEditing: Boolean,
    isRenaming: Boolean,
    editLabelState: TextFieldState,
    onClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onIconClick: () -> Unit,
    onConfirmEdit: () -> Unit,
    onCancelEdit: () -> Unit,
    focusRequester: FocusRequester,
    index: Int,
    count: Int
) {
    val label = summary.label
    val first = summary.first
    val last = summary.last
    val editedLabel = editLabelState.text.trim().toString()
    val isLabelValid = editedLabel.isNotEmpty() && allLabels.none { existing ->
        if (existing == label) {
            existing == editedLabel
        } else {
            existing.equals(editedLabel, ignoreCase = true)
        }
    }
    val colors = if (isRenaming)
        ListItemDefaults.colors(
            containerColor = ListItemDefaults.colors().selectedContainerColor
        )
    else
        ListItemDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        )
    val shapes = ListItemDefaults.segmentedShapes(
        index = index,
        count = count,
        defaultShapes = ListItemDefaults.shapes(
            shape = if (isRenaming) {
                ListItemDefaults.shapes().selectedShape
            } else {
                ListItemDefaults.shapes().shape
            }
        )
    )
    val rowModifier = modifier
        .testTag(if (summary.count > 0) "label_item" else "label_item_unused")
        .fillMaxWidth()
        .padding(horizontal = 16.dp)
        .padding(bottom = if (index == count - 1) 0.dp else 2.dp)
    val leadingContent: @Composable () -> Unit = {
        EditableIcon(
            isEditable = isEditing && !isRenaming,
            description = stringResource(id = R.string.change_icon_of, label),
            color = if (isRenaming) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer,
            onClick = onIconClick
        ) {
            CustomIconImage(
                icon = summary.icon.takeUnless { isRenaming },
                defaultRes = if (isRenaming)
                    R.drawable.ic_edit_outline
                else
                    R.drawable.ic_sell_filled,
                tint = if (isRenaming)
                    MaterialTheme.colorScheme.onPrimary
                else
                    MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
    val content: @Composable () -> Unit = {
        // Not supportingContent, which makes the row taller.
        Column {
            if (isRenaming) {
                BasicTextField(
                    state = editLabelState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                    textStyle = LocalTextStyle.current.copy(color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done,
                        keyboardType = KeyboardType.Text
                    ),
                    onKeyboardAction = { if (isLabelValid) onConfirmEdit() },
                    lineLimits = TextFieldLineLimits.SingleLine
                )
            } else {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (first != null && last != null) {
                Text(
                    text = dateRangeToString(first, last),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
    val fadeSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    // Outside the row: the two kinds of row below don't share their state.
    val editTransition = updateTransition(isEditing, label = "edit")
    val trailingContent: @Composable () -> Unit = {
        editTransition.AnimatedContent(
            transitionSpec = { fadeIn(fadeSpec) togetherWith fadeOut(fadeSpec) using null },
            contentAlignment = Alignment.CenterEnd
        ) { showActions ->
            if (showActions) {
                LabelActions(
                    isRenaming = isRenaming,
                    isLabelValid = isLabelValid,
                    onEditClick = onEditClick,
                    onDeleteClick = onDeleteClick,
                    onConfirmEdit = onConfirmEdit,
                    onCancelEdit = onCancelEdit
                )
            } else if (summary.count > 0) {
                Text(
                    text = doubleToPrice(summary.total),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    // A label without expenses has no detail to show.
    if (!isEditing && summary.count > 0) {
        SegmentedListItem(
            onClick = onClick,
            colors = colors,
            shapes = shapes,
            leadingContent = leadingContent,
            content = content,
            trailingContent = trailingContent,
            modifier = rowModifier
        )
    } else {
        SegmentedListItem(
            colors = colors,
            shapes = shapes,
            leadingContent = leadingContent,
            content = content,
            trailingContent = trailingContent,
            modifier = rowModifier
        )
    }
}

/** The [icon] of a row; when [isEditable] a tap changes it, as a small pencil shows. */
@Composable
private fun EditableIcon(
    isEditable: Boolean,
    description: String,
    onClick: () -> Unit,
    shape: Shape = CircleShape,
    color: Color = MaterialTheme.colorScheme.secondaryContainer,
    showBadge: Boolean = isEditable,
    icon: @Composable () -> Unit
) {
    val clickModifier = if (isEditable) {
        Modifier
            .testTag("label_icon")
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }
    } else {
        Modifier
    }

    Box {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(shape)
                .background(color)
                .then(clickModifier),
            contentAlignment = Alignment.Center
        ) {
            icon()
        }
        AnimatedVisibility(
            visible = showBadge,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 4.dp, y = 4.dp),
            enter = fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()),
            exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec())
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_edit_filled),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .padding(3.dp)
            )
        }
    }
}

/** Edit and delete, or cancel and confirm while renaming. */
@Composable
private fun LabelActions(
    isRenaming: Boolean,
    isLabelValid: Boolean,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onConfirmEdit: () -> Unit,
    onCancelEdit: () -> Unit
) {
    val firstInteractionSource = remember { MutableInteractionSource() }
    val secondInteractionSource = remember { MutableInteractionSource() }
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
                        .testTag("label_edit")
                        .width(52.dp)
                        .animateWidth(firstInteractionSource),
                    onClick = if (isRenaming) onCancelEdit else onEditClick,
                    shapes = IconButtonDefaults.shapes(),
                    colors = if (isRenaming)
                        IconButtonDefaults.filledIconButtonColors()
                    else
                        IconButtonDefaults.filledTonalIconButtonColors(),
                    interactionSource = firstInteractionSource
                ) {
                    Icon(
                        painter = painterResource(
                            id = if (isRenaming)
                                R.drawable.ic_close_filled
                            else
                                R.drawable.ic_edit_outline
                        ),
                        contentDescription = stringResource(
                            id = if (isRenaming)
                                R.string.close
                            else
                                R.string.edit
                        ),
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
                        .animateWidth(secondInteractionSource),
                    onClick = if (isRenaming) onConfirmEdit else onDeleteClick,
                    enabled = !isRenaming || isLabelValid,
                    shapes = IconButtonDefaults.shapes(
                        shape = IconButtonDefaults.smallSquareShape,
                    ),
                    colors = if (isRenaming)
                        IconButtonDefaults.filledIconButtonColors()
                    else
                        IconButtonDefaults.filledTonalIconButtonColors(),
                    interactionSource = secondInteractionSource
                ) {
                    Icon(
                        painter = painterResource(
                            id = if (isRenaming)
                                R.drawable.ic_check_filled
                            else
                                R.drawable.ic_delete_outline
                        ),
                        contentDescription = stringResource(
                            id = if (isRenaming)
                                R.string.confirm
                            else
                                R.string.delete
                        )
                    )
                }
            },
            {}
        )
    }
}

/** Fixed sample data for previews and screenshots. */
fun sampleLabelGroups(): List<LabelGroup> = listOf(
    LabelGroup(
        year = null,
        summaries = listOf(LabelSummary("Paris 2026", 0.0, 0, null, null))
    ),
    LabelGroup(
        year = 2025,
        summaries = listOf(
            LabelSummary("Japan 2025", 3240.5, 18, LocalDate.of(2025, 2, 3), LocalDate.of(2025, 8, 19), CustomIcon.Symbol("flight", 0xe539)),
            LabelSummary("Wedding", 860.0, 1, LocalDate.of(2025, 5, 10), LocalDate.of(2025, 5, 10), CustomIcon.Emoji("💍")),
            LabelSummary("Home renovation", 5120.0, 23, LocalDate.of(2024, 3, 2), LocalDate.of(2025, 4, 28))
        )
    ),
    LabelGroup(
        year = 2024,
        summaries = listOf(
            LabelSummary("Christmas 2024", 420.0, 7, LocalDate.of(2024, 12, 1), LocalDate.of(2024, 12, 24)),
            LabelSummary("Lisbon 2024", 1180.4, 12, LocalDate.of(2024, 9, 12), LocalDate.of(2024, 9, 16))
        )
    )
)

@Preview(showBackground = true)
@Composable
fun LabelsPreview() {
    MyFinanceTheme {
        LabelsContent(
            groups = sampleLabelGroups(),
            isEditing = false,
            onStartEditing = {},
            onBackClick = {},
            onLabelClick = {},
            onAddLabel = { _, _ -> },
            onDeleteLabel = {},
            onEditLabel = { _, _ -> },
            onSetIcon = { _, _ -> },
            snackbarHost = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun LabelsEditingPreview() {
    MyFinanceTheme {
        LabelsContent(
            groups = sampleLabelGroups(),
            isEditing = true,
            onStartEditing = {},
            onBackClick = {},
            onLabelClick = {},
            onAddLabel = { _, _ -> },
            onDeleteLabel = {},
            onEditLabel = { _, _ -> },
            onSetIcon = { _, _ -> },
            snackbarHost = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun LabelsEmptyPreview() {
    MyFinanceTheme {
        LabelsContent(
            groups = emptyList(),
            isEditing = false,
            onStartEditing = {},
            onBackClick = {},
            onLabelClick = {},
            onAddLabel = { _, _ -> },
            onDeleteLabel = {},
            onEditLabel = { _, _ -> },
            onSetIcon = { _, _ -> },
            snackbarHost = {}
        )
    }
}
