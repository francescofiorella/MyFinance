package com.frafio.myfinance.core.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecondaryScrollableTabRow
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Tab
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.frafio.myfinance.R
import com.frafio.myfinance.core.data.model.CustomIcon
import com.frafio.myfinance.core.data.model.EmojiCatalog
import com.frafio.myfinance.core.data.model.EmojiGroup
import com.frafio.myfinance.core.data.model.EmojiItem
import com.frafio.myfinance.core.data.model.IconCatalog
import com.frafio.myfinance.core.data.model.IconGroup
import com.frafio.myfinance.core.data.model.PickerCatalog
import com.frafio.myfinance.core.data.model.PickerGroup
import com.frafio.myfinance.core.theme.MyFinanceTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val CellSize = 48.dp
private val IconSize = 32.dp
private val TabSize = 40.dp

private const val ICONS_PAGE = 0
private const val EMOJIS_PAGE = 1

/**
 * Picks an icon for the item named [title]. [onPick] gets null to go back to [defaultRes], and isn't called when the
 * choice doesn't change.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IconPickerSheet(
    show: Boolean,
    title: String,
    current: CustomIcon?,
    @DrawableRes defaultRes: Int,
    onPick: (CustomIcon?) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden)
    val scope = rememberCoroutineScope()

    // A choice closes the sheet, so it only shows the next time: nothing moves while the sheet closes.
    var shownIcon by remember { mutableStateOf(current) }
    if (show) shownIcon = current

    AppBottomSheet(
        show = show,
        onDismiss = onDismiss,
        sheetState = sheetState
    ) {
        val context = LocalContext.current
        // The one of the sheet, which has its own window.
        val focusManager = LocalFocusManager.current
        LaunchedEffect(sheetState) {
            snapshotFlow { sheetState.targetValue }.collect {
                // Closes the keyboard.
                if (it == SheetValue.PartiallyExpanded) focusManager.clearFocus()
            }
        }

        var isOpen by remember { mutableStateOf(false) }
        LaunchedEffect(sheetState) {
            snapshotFlow { sheetState.isVisible && !sheetState.isAnimationRunning }.first { it }
            isOpen = true
        }

        val icons by produceState(IconCatalog.loaded) { value = IconCatalog.load(context) }
        val emojis by produceState(EmojiCatalog.loaded) { value = EmojiCatalog.load(context) }
        IconPickerContent(
            modifier = modifier,
            icons = icons,
            emojis = emojis,
            title = title,
            current = shownIcon,
            defaultRes = defaultRes,
            onPick = {
                if (it != current) onPick(it)
                onDismiss()
            },
            onSearchFocus = { scope.launch { sheetState.expand() } },
            prepareBothPages = isOpen
        )
    }
}

/**
 * [icons] and [emojis] are null while loading. Building a page takes a long frame: with [prepareBothPages] the hidden one
 * is ready before it's needed, so that switching doesn't disturb the animations.
 */
@Composable
fun IconPickerContent(
    icons: IconCatalog?,
    emojis: EmojiCatalog?,
    title: String,
    current: CustomIcon?,
    @DrawableRes defaultRes: Int,
    onPick: (CustomIcon?) -> Unit,
    modifier: Modifier = Modifier,
    onSearchFocus: () -> Unit = {},
    prepareBothPages: Boolean = true
) {
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState { 2 }
    val iconSections = remember(icons) { sectionsOf(icons, IconGroup.entries) }
    val emojiSections = remember(emojis) { sectionsOf(emojis, EmojiGroup.entries) }
    val iconGridState = rememberLazyGridState()
    val emojiGridState = rememberLazyGridState()
    val searchState = rememberTextFieldState()
    val query = searchState.text.toString()

    SheetDialog(
        modifier = modifier.fillMaxHeight(),
        avatar = {
            CustomIconImage(
                icon = current,
                defaultRes = defaultRes,
                tint = MaterialTheme.colorScheme.onSecondaryContainer
            )
        },
        title = title,
        label = stringResource(id = R.string.choose_icon)
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SearchBar(
                modifier = Modifier.weight(1f),
                state = searchState,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                onExpandedChange = { onSearchFocus() }
            )
            if (current != null) UseDefaultButton(onClick = { onPick(null) })
        }

        Row(
            modifier = Modifier.padding(start = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val page = pagerState.targetPage
            KindToggle(page = page, onChange = { scope.launch { pagerState.animateScrollToPage(it) } })
            if (query.isBlank()) {
                key(page) {
                    GroupTabs(
                        groups = if (page == EMOJIS_PAGE) EmojiGroup.entries else IconGroup.entries,
                        sections = if (page == EMOJIS_PAGE) emojiSections else iconSections,
                        gridState = if (page == EMOJIS_PAGE) emojiGridState else iconGridState,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            beyondViewportPageCount = if (prepareBothPages) 1 else 0,
            // Only the toggle switches page.
            userScrollEnabled = false
        ) { page ->
            if (page == EMOJIS_PAGE) {
                CatalogPage(
                    catalog = emojis,
                    sections = emojiSections,
                    gridState = emojiGridState,
                    query = query,
                    emptyRes = R.string.no_emojis_found,
                    itemKey = { it.icon.encoded },
                    modifier = Modifier.testTag("emoji_picker_grid")
                ) { emoji ->
                    EmojiButton(emoji = emoji, current = current, onPick = onPick)
                }
            } else {
                CatalogPage(
                    catalog = icons,
                    sections = iconSections,
                    gridState = iconGridState,
                    query = query,
                    emptyRes = R.string.no_icons_found,
                    itemKey = { it.name },
                    modifier = Modifier.testTag("icon_picker_grid")
                ) { icon ->
                    PickerCell(
                        icon = icon,
                        description = icon.name.replace('_', ' '),
                        isCurrent = icon == current,
                        onClick = { onPick(icon) }
                    )
                }
            }
        }
    }
}

@Composable
private fun KindToggle(page: Int, onChange: (Int) -> Unit) {
    ConnectedToggleRow(
        count = 2,
        selectedIndex = page,
        onSelect = onChange,
        // Two buttons of 56dp and the space between them.
        modifier = Modifier.width(112.dp + ButtonGroupDefaults.ConnectedSpaceBetween)
    ) {
        Icon(
            painter = painterResource(id = if (it == ICONS_PAGE) R.drawable.ic_interests_filled else R.drawable.ic_mood_filled),
            contentDescription = stringResource(id = if (it == ICONS_PAGE) R.string.icon_kind_icons else R.string.icon_kind_emoji),
            modifier = Modifier.size(ToggleButtonDefaults.IconSize)
        )
    }
}

@Composable
private fun UseDefaultButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    FilledTonalIconButton(
        onClick = onClick,
        // As high as the search bar.
        modifier = modifier
            .testTag("icon_picker_default")
            .size(IconButtonDefaults.mediumContainerSize()),
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        shapes = IconButtonDefaults.shapes()
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_settings_backup_restore_filled),
            contentDescription = stringResource(id = R.string.use_default_icon)
        )
    }
}

/** A group with its place in the list, where [start] is the index of its title. */
private class Section(val group: PickerGroup, val start: Int)

/** The [groups] that the [catalog] has something for. */
private fun sectionsOf(catalog: PickerCatalog<*>?, groups: List<PickerGroup>): List<Section> {
    var next = 0
    return groups.mapNotNull { group ->
        val size = catalog?.group(group).orEmpty().size
        if (size == 0) null else Section(group, start = next).also { next += size + 1 }
    }
}

/** All the [sections] of the [catalog] in one list, or what matches the [query]; the [modifier] is for the list. */
@Composable
private fun <T> CatalogPage(
    catalog: PickerCatalog<T>?,
    sections: List<Section>,
    gridState: LazyGridState,
    query: String,
    @StringRes emptyRes: Int,
    itemKey: (T) -> String,
    modifier: Modifier = Modifier,
    itemContent: @Composable (T) -> Unit
) {
    // Keeps the last results until the next ones are found.
    val results by produceState<List<T>?>(null, catalog, query) {
        value = if (query.isBlank()) null else withContext(Dispatchers.Default) { catalog?.search(query) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp)
    ) {
        if (query.isBlank()) {
            PickerGrid(state = gridState, modifier = modifier) {
                sections.forEach { section ->
                    item(key = section.group.key, span = { GridItemSpan(maxLineSpan) }, contentType = "title") {
                        SectionTitle(text = stringResource(id = section.group.titleRes), horizontalPadding = 8.dp)
                    }
                    items(
                        items = catalog?.group(section.group).orEmpty(),
                        // An item can be in more than one group.
                        key = { "${section.group.key} ${itemKey(it)}" },
                        contentType = { "item" }
                    ) { GridCell { itemContent(it) } }
                }
            }
        } else if (results?.isEmpty() == true) {
            EmptyView(modifier = Modifier.fillMaxSize(), message = emptyRes)
        } else {
            // New results start from the top.
            PickerGrid(state = remember(results) { LazyGridState() }, modifier = modifier) {
                items(items = results.orEmpty(), key = itemKey) { GridCell { itemContent(it) } }
            }
        }
    }
}

@Composable
private fun PickerGrid(state: LazyGridState, modifier: Modifier, content: LazyGridScope.() -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = CellSize),
        state = state,
        modifier = modifier.fillMaxSize(),
        content = content
    )
}

/** Centres the [content] in its column, which can be a little wider. */
@Composable
private fun GridCell(content: @Composable () -> Unit) {
    Box(contentAlignment = Alignment.Center) { content() }
}

/** An icon per group, with a circle behind the one being shown. */
@Composable
private fun GroupTabs(
    groups: List<PickerGroup>,
    sections: List<Section>,
    gridState: LazyGridState,
    modifier: Modifier = Modifier
) {
    val shown by remember(sections, gridState) {
        derivedStateOf {
            // The last group can be too short to reach the top.
            val isAtEnd = gridState.canScrollBackward && !gridState.canScrollForward
            sections.lastOrNull { isAtEnd || it.start <= gridState.firstVisibleItemIndex }?.group
        }
    }
    val selectedIndex = groups.indexOf(shown).coerceAtLeast(0)
    val scope = rememberCoroutineScope()

    SecondaryScrollableTabRow(
        selectedTabIndex = selectedIndex,
        modifier = modifier,
        containerColor = Color.Transparent,
        edgePadding = 0.dp,
        minTabWidth = TabSize,
        divider = {},
        indicator = {
            Box(
                modifier = Modifier
                    // Behind the icons.
                    .zIndex(-1f)
                    .tabIndicatorOffset(selectedIndex)
                    .height(TabSize)
                    .background(MaterialTheme.colorScheme.secondary, CircleShape)
            )
        }
    ) {
        groups.forEachIndexed { index, group ->
            Tab(
                selected = index == selectedIndex,
                onClick = {
                    sections.firstOrNull { it.group == group }?.let { scope.launch { gridState.scrollToItem(it.start) } }
                },
                modifier = Modifier.clip(CircleShape),
                selectedContentColor = MaterialTheme.colorScheme.onSecondary,
                unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant
            ) {
                Icon(
                    painter = painterResource(id = group.iconRes),
                    contentDescription = stringResource(id = group.titleRes),
                    modifier = Modifier
                        .size(TabSize)
                        .padding((TabSize - ToggleButtonDefaults.IconSize) / 2)
                )
            }
        }
    }
}

/** A long press opens the variants, if any, which a corner mark tells. */
@Composable
private fun EmojiButton(
    emoji: EmojiItem,
    current: CustomIcon?,
    onPick: (CustomIcon) -> Unit
) {
    var showVariants by remember { mutableStateOf(false) }
    val hasVariants = emoji.variants.isNotEmpty()

    Box {
        PickerCell(
            icon = emoji.icon,
            // TalkBack reads an emoji by its name in the user's language.
            description = emoji.icon.value,
            isCurrent = current in emoji,
            onClick = { onPick(emoji.icon) },
            onLongClick = if (hasVariants) ({ showVariants = true }) else null
        )
        if (hasVariants) {
            val markColor = MaterialTheme.colorScheme.outline
            Canvas(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(2.dp)
                    .size(5.dp)
            ) {
                val triangle = Path().apply {
                    moveTo(size.width, 0f)
                    lineTo(size.width, size.height)
                    lineTo(0f, size.height)
                    close()
                }
                drawPath(triangle, markColor)
            }
            DropdownMenu(
                expanded = showVariants,
                onDismissRequest = { showVariants = false },
                shape = RoundedCornerShape(30.dp)
            ) {
                emoji.variants.forEach { row ->
                    Row(modifier = Modifier.padding(horizontal = 10.dp)) {
                        row.forEach { variant ->
                            PickerCell(
                                icon = variant,
                                description = variant.value,
                                isCurrent = variant == current,
                                onClick = {
                                    showVariants = false
                                    onPick(variant)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PickerCell(
    icon: CustomIcon,
    description: String,
    isCurrent: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    Box(
        modifier = Modifier
            .size(CellSize)
            .clip(CircleShape)
            .combinedClickable(
                role = Role.RadioButton,
                onLongClickLabel = stringResource(id = R.string.emoji_variants).takeIf { onLongClick != null },
                onLongClick = onLongClick,
                onClick = onClick
            )
            .semantics {
                contentDescription = description
                // Only for TalkBack: on screen, the header shows the current icon.
                selected = isCurrent
            },
        contentAlignment = Alignment.Center
    ) {
        CustomIconGlyph(icon = icon, tint = MaterialTheme.colorScheme.onSurfaceVariant, size = IconSize)
    }
}

@Preview(showBackground = true)
@Composable
fun IconPickerPreview() {
    MyFinanceTheme {
        IconPickerContent(
            modifier = Modifier.background(MaterialTheme.colorScheme.surfaceContainerLow),
            emojis = null,
            icons = IconCatalog(sequenceOf("flight\te539\ttravel\tplane", "luggage\tf235\ttravel\tbag")),
            title = "Japan 2025",
            current = CustomIcon.Symbol("flight", 0xe539),
            defaultRes = R.drawable.ic_sell_filled,
            onPick = {}
        )
    }
}
