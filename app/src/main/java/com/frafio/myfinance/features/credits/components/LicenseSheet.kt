package com.frafio.myfinance.features.credits.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.frafio.myfinance.R
import com.frafio.myfinance.core.components.AppBottomSheet
import com.frafio.myfinance.core.components.SheetDialog
import com.frafio.myfinance.features.credits.licensesWithText
import com.mikepenz.aboutlibraries.entity.Library

// Shows the licence texts of [library]; hidden when it is null.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LicenseSheet(library: Library?, onDismiss: () -> Unit) {
    // Keeps the content while the sheet animates out.
    var shownLibrary by remember { mutableStateOf(library) }
    if (library != null) {
        shownLibrary = library
    }

    AppBottomSheet(show = library != null, onDismiss = onDismiss) {
        shownLibrary?.let { LicenseSheetContent(library = it) }
    }
}

@Composable
private fun LicenseSheetContent(library: Library) {
    val licenses = library.licensesWithText
    SheetDialog(
        icon = R.drawable.ic_license_filled,
        title = licenses.joinToString(" · ") { it.name },
        label = library.name
    ) {
        Column(
            modifier = Modifier
                .testTag("license_sheet_text")
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
        ) {
            licenses.forEachIndexed { index, license ->
                if (licenses.size > 1) {
                    Text(
                        text = license.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = if (index > 0) 16.dp else 0.dp, bottom = 8.dp)
                    )
                }
                Text(
                    text = license.licenseContent.orEmpty().trim(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
