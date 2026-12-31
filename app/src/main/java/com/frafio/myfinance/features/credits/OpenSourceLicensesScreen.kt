package com.frafio.myfinance.features.credits

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.frafio.myfinance.R
import com.frafio.myfinance.core.components.AppTopBar
import com.frafio.myfinance.core.components.SwipeableSnackbarHost
import com.frafio.myfinance.core.navigation.MyFinanceAppState
import com.frafio.myfinance.core.theme.MyFinanceTheme
import com.frafio.myfinance.features.credits.components.LicenseSheet
import com.mikepenz.aboutlibraries.Libs
import com.mikepenz.aboutlibraries.entity.Library
import com.mikepenz.aboutlibraries.entity.License
import com.mikepenz.aboutlibraries.ui.compose.m3.style.accentDerivedLicenseHueResolver
import com.mikepenz.aboutlibraries.ui.compose.style.LicenseHueResolver
import com.mikepenz.aboutlibraries.util.withJson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun OpenSourceLicensesScreen(appState: MyFinanceAppState, onBackClick: () -> Unit) {
    val context = LocalContext.current
    // Generated at build time by the AboutLibraries Gradle plugin.
    val libraries by produceState<Libs?>(initialValue = null) {
        value = withContext(Dispatchers.IO) {
            Libs.Builder().withJson(context, R.raw.aboutlibraries).build()
        }
    }
    val uriHandler = LocalUriHandler.current
    OpenSourceLicensesContent(
        libraries = libraries,
        onBackClick = onBackClick,
        onOpenLink = { uriHandler.openUri(it) },
        snackbarHost = { SwipeableSnackbarHost(hostState = appState.snackbarHostState) }
    )
}

// [libraries] is null while they load.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OpenSourceLicensesContent(
    libraries: Libs?,
    onBackClick: () -> Unit,
    onOpenLink: (String) -> Unit,
    snackbarHost: @Composable () -> Unit = {}
) {
    var sheetLibrary by remember { mutableStateOf<Library?>(null) }
    // AboutLibraries' licence colours, derived from the app's primary colour.
    val hueResolver = accentDerivedLicenseHueResolver()

    LicenseSheet(library = sheetLibrary, onDismiss = { sheetLibrary = null })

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
                title = { Text(text = stringResource(id = R.string.open_source_licenses), maxLines = 1) },
                onNavigationClick = onBackClick
            )

            val items = libraries?.libraries.orEmpty()
            LazyColumn(
                modifier = Modifier
                    .testTag("open_source_licenses_list")
                    .widthIn(max = BottomSheetDefaults.SheetMaxWidth)
                    .fillMaxHeight()
                    .align(Alignment.CenterHorizontally),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                itemsIndexed(items, key = { _, library -> library.uniqueId }) { index, library ->
                    // Licences with a text open in the sheet; those with only a link open their page.
                    val licenseUrl = library.licenseUrl
                    when {
                        library.licensesWithText.isNotEmpty() -> LibraryRow(
                            library = library,
                            index = index,
                            count = items.size,
                            hueResolver = hueResolver,
                            tag = "open_source_license_item",
                            trailingIconRes = R.drawable.ic_keyboard_arrow_right_filled,
                            onClick = { sheetLibrary = library }
                        )

                        licenseUrl != null -> LibraryRow(
                            library = library,
                            index = index,
                            count = items.size,
                            hueResolver = hueResolver,
                            tag = "open_source_license_link_item",
                            trailingIconRes = R.drawable.ic_open_in_new_filled,
                            onClick = { onOpenLink(licenseUrl) }
                        )

                        else -> LibraryRow(
                            library = library,
                            index = index,
                            count = items.size,
                            hueResolver = hueResolver,
                            tag = "open_source_license_static_item",
                            trailingIconRes = null,
                            onClick = null
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryRow(
    library: Library,
    index: Int,
    count: Int,
    hueResolver: LicenseHueResolver,
    tag: String,
    @DrawableRes trailingIconRes: Int?,
    onClick: (() -> Unit)?
) {
    val colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    val shapes = ListItemDefaults.segmentedShapes(index = index, count = count, defaultShapes = ListItemDefaults.shapes())
    val modifier = Modifier
        .testTag(tag)
        .fillMaxWidth()
        .padding(horizontal = 16.dp)
        .padding(bottom = if (index == count - 1) 0.dp else 2.dp)
    val content: @Composable () -> Unit = {
        Text(
            text = library.name,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
    val supportingContent: @Composable () -> Unit = {
        Column {
            val details = listOfNotNull(library.author, library.artifactVersion?.takeIf { it.isNotBlank() }).joinToString(" · ")
            if (details.isNotEmpty()) {
                Text(
                    text = details,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (library.licenses.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    library.licenses.forEach { LicenseChip(license = it, hueResolver = hueResolver) }
                }
            }
        }
    }
    val trailingContent: @Composable () -> Unit = {
        if (trailingIconRes != null) {
            Box(
                modifier = Modifier
                    .width(32.dp)
                    .height(40.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(painter = painterResource(id = trailingIconRes), contentDescription = null)
            }
        }
    }

    if (onClick != null) {
        SegmentedListItem(
            onClick = onClick,
            colors = colors,
            shapes = shapes,
            content = content,
            supportingContent = supportingContent,
            trailingContent = trailingContent,
            verticalAlignment = Alignment.CenterVertically,
            modifier = modifier
        )
    } else {
        SegmentedListItem(
            colors = colors,
            shapes = shapes,
            content = content,
            supportingContent = supportingContent,
            modifier = modifier
        )
    }
}

@Composable
private fun LicenseChip(license: License, hueResolver: LicenseHueResolver) {
    val hue = license.spdxId?.let { hueResolver.colorFor(it) }
        ?: hueResolver.colorFor(license.name)
        ?: MaterialTheme.colorScheme.onSurfaceVariant
    Text(
        text = license.name,
        style = MaterialTheme.typography.labelSmall,
        color = hue,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        fontWeight = FontWeight.Normal,
        modifier = Modifier
            .clip(CircleShape)
            .background(hue.copy(alpha = 0.15f))
            .padding(horizontal = 10.dp, vertical = 3.dp)
    )
}

internal val Library.licensesWithText get() = licenses.filter { !it.licenseContent.isNullOrBlank() }

internal val Library.licenseUrl: String? get() = licenses.firstNotNullOfOrNull { license -> license.url?.takeIf { it.isNotBlank() } }

private val Library.author: String?
    get() = developers.mapNotNull { it.name?.takeIf(String::isNotBlank) }.joinToString(", ").ifBlank { null }
        ?: organization?.name?.takeIf(String::isNotBlank)

// A library with a licence text and one with only a link.
private val previewLibrariesJson = """
    {
      "libraries": [
        {
          "uniqueId": "com.squareup.okhttp3:okhttp",
          "artifactVersion": "5.5.1",
          "name": "okhttp",
          "developers": [{ "name": "Square, Inc." }],
          "licenses": ["Apache-2.0"]
        },
        {
          "uniqueId": "com.google.android.play:core-common",
          "artifactVersion": "2.0.3",
          "name": "core-common",
          "developers": [],
          "licenses": ["PCSDKToS"]
        }
      ],
      "licenses": {
        "Apache-2.0": {
          "name": "Apache License 2.0",
          "url": "https://spdx.org/licenses/Apache-2.0.html",
          "spdxId": "Apache-2.0",
          "hash": "Apache-2.0",
          "content": "Licensed under the Apache License, Version 2.0."
        },
        "PCSDKToS": {
          "name": "Play Core Software Development Kit Terms of Service",
          "url": "https://developer.android.com/guide/playcore/license",
          "hash": "PCSDKToS"
        }
      }
    }
""".trimIndent()

@Preview(showBackground = true)
@Composable
fun OpenSourceLicensesPreview() {
    val libraries = remember { Libs.Builder().withJson(previewLibrariesJson).build() }
    MyFinanceTheme {
        OpenSourceLicensesContent(libraries = libraries, onBackClick = {}, onOpenLink = {})
    }
}
