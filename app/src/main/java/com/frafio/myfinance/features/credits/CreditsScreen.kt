package com.frafio.myfinance.features.credits

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.frafio.myfinance.BuildConfig
import com.frafio.myfinance.R
import com.frafio.myfinance.core.components.AppTopBar
import com.frafio.myfinance.core.components.SwipeableSnackbarHost
import com.frafio.myfinance.core.navigation.MyFinanceAppState
import com.frafio.myfinance.core.theme.MyFinanceTheme

internal data class LinkCredit(
    val tag: String,
    @DrawableRes val iconRes: Int,
    @StringRes val titleRes: Int,
    @StringRes val descriptionRes: Int,
    val url: String
)

internal val appCredits = listOf(
    LinkCredit(
        tag = "credits_author",
        iconRes = R.drawable.ic_article_person_filled,
        titleRes = R.string.credits_author,
        descriptionRes = R.string.credits_author_description,
        url = "https://github.com/francescofiorella"
    ),
    LinkCredit(
        tag = "credits_source_code",
        iconRes = R.drawable.ic_code_xml_filled,
        titleRes = R.string.credits_source_code,
        descriptionRes = R.string.credits_source_code_description,
        url = "https://github.com/francescofiorella/MyFinance"
    ),
    LinkCredit(
        tag = "credits_report_issue",
        iconRes = R.drawable.ic_bug_report_filled,
        titleRes = R.string.credits_report_issue,
        descriptionRes = R.string.credits_report_issue_description,
        url = "https://github.com/francescofiorella/MyFinance/issues"
    )
)

internal val designCredits = listOf(
    LinkCredit(
        tag = "credits_storyset",
        iconRes = R.drawable.ic_wallpaper_filled,
        titleRes = R.string.credits_storyset,
        descriptionRes = R.string.credits_storyset_description,
        url = "https://storyset.com"
    ),
    LinkCredit(
        tag = "credits_google_sans_flex",
        iconRes = R.drawable.ic_text_fields_filled,
        titleRes = R.string.credits_google_sans_flex,
        descriptionRes = R.string.credits_google_sans_flex_description,
        url = "https://fonts.google.com/specimen/Google+Sans+Flex"
    ),
    LinkCredit(
        tag = "credits_material_symbols",
        iconRes = R.drawable.ic_interests_filled,
        titleRes = R.string.credits_material_symbols,
        descriptionRes = R.string.credits_material_symbols_description,
        url = "https://fonts.google.com/icons"
    )
)

@Composable
fun CreditsScreen(appState: MyFinanceAppState, onBackClick: () -> Unit, onOpenSourceLicenses: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    CreditsContent(
        versionName = BuildConfig.VERSION_NAME,
        onBackClick = onBackClick,
        onOpenLink = { uriHandler.openUri(it) },
        onOpenSourceLicenses = onOpenSourceLicenses,
        snackbarHost = { SwipeableSnackbarHost(hostState = appState.snackbarHostState) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreditsContent(
    versionName: String,
    onBackClick: () -> Unit,
    onOpenLink: (String) -> Unit,
    onOpenSourceLicenses: () -> Unit,
    snackbarHost: @Composable () -> Unit = {}
) {
    Scaffold(
        snackbarHost = snackbarHost,
        containerColor = MaterialTheme.colorScheme.surface,
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            AppTopBar(
                title = { Text(text = stringResource(id = R.string.credits), maxLines = 1) },
                onNavigationClick = onBackClick
            )

            LazyColumn(
                modifier = Modifier
                    .testTag("credits_list")
                    .widthIn(max = BottomSheetDefaults.SheetMaxWidth)
                    .fillMaxHeight()
                    .align(Alignment.CenterHorizontally),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                item(key = "app_header") { SectionHeader(text = stringResource(id = R.string.app_name)) }
                itemsIndexed(appCredits, key = { _, credit -> credit.tag }) { index, credit ->
                    LinkCreditRow(credit = credit, index = index, count = appCredits.size, onOpenLink = onOpenLink)
                }

                item(key = "design_header") {
                    SectionHeader(text = stringResource(id = R.string.credits_design), modifier = Modifier.padding(top = 16.dp))
                }
                itemsIndexed(designCredits, key = { _, credit -> credit.tag }) { index, credit ->
                    LinkCreditRow(credit = credit, index = index, count = designCredits.size, onOpenLink = onOpenLink)
                }

                item(key = "software_header") {
                    SectionHeader(text = stringResource(id = R.string.credits_software), modifier = Modifier.padding(top = 16.dp))
                }
                item(key = "credits_open_source_licenses") {
                    CreditRow(
                        tag = "credits_open_source_licenses",
                        iconRes = R.drawable.ic_license_filled,
                        title = stringResource(id = R.string.open_source_licenses),
                        description = stringResource(id = R.string.open_source_licenses_description),
                        trailingIconRes = R.drawable.ic_keyboard_arrow_right_filled,
                        index = 0,
                        count = 1,
                        onClick = onOpenSourceLicenses
                    )
                }

                item(key = "credits_version") {
                    SectionHeader(
                        text = stringResource(id = R.string.credits_version, versionName),
                        modifier = Modifier
                            .testTag("credits_version")
                            .padding(top = 16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun LinkCreditRow(credit: LinkCredit, index: Int, count: Int, onOpenLink: (String) -> Unit) {
    CreditRow(
        tag = credit.tag,
        iconRes = credit.iconRes,
        title = stringResource(id = credit.titleRes),
        description = stringResource(id = credit.descriptionRes),
        trailingIconRes = R.drawable.ic_open_in_new_filled,
        index = index,
        count = count,
        onClick = { onOpenLink(credit.url) }
    )
}

@Composable
private fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 24.dp, bottom = 8.dp),
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurface
    )
}

@Composable
private fun CreditRow(
    tag: String,
    @DrawableRes iconRes: Int,
    title: String,
    description: String,
    @DrawableRes trailingIconRes: Int,
    index: Int,
    count: Int,
    onClick: () -> Unit
) {
    SegmentedListItem(
        onClick = onClick,
        verticalAlignment = Alignment.CenterVertically,
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shapes = ListItemDefaults.segmentedShapes(
            index = index,
            count = count,
            defaultShapes = ListItemDefaults.shapes()
        ),
        leadingContent = {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        },
        content = {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        supportingContent = {
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        trailingContent = {
            Box(
                modifier = Modifier
                    .width(32.dp)
                    .height(40.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = trailingIconRes),
                    contentDescription = null,
                )
            }
        },
        modifier = Modifier
            .testTag(tag)
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = if (index == count - 1) 0.dp else 2.dp)
    )
}

@Preview(showBackground = true)
@Composable
fun CreditsPreview() {
    MyFinanceTheme {
        CreditsContent(versionName = "1.0.0", onBackClick = {}, onOpenLink = {}, onOpenSourceLicenses = {})
    }
}
