package com.frafio.myfinance.core.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppBottomSheet(
    show: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden),
    content: @Composable () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val isPreview = LocalInspectionMode.current

    // Local state to keep the sheet in composition during animation
    var shouldRender by remember { mutableStateOf(show) }

    LaunchedEffect(show) {
        if (show) {
            shouldRender = true
        } else {
            if (sheetState.isVisible) {
                scope.launch { sheetState.hide() }.invokeOnCompletion {
                    shouldRender = false
                }
            } else {
                shouldRender = false
            }
        }
    }

    // Previews and the JVM tests (setThemedContent(inline = true)) have no window for the modal sheet.
    if (isPreview) {
        if (show) {
            content()
        }
    } else if (shouldRender) {
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = sheetState,
            dragHandle = null,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentWindowInsets = { BottomSheetDefaults.modalWindowInsets },
            content = {
                Column(modifier = Modifier.fillIfReachingTopInset(BottomSheetDefaults.modalWindowInsets.getTop(LocalDensity.current))) {
                    content()
                }
            },
            // The sheet has its own window, outside MainActivity's root: expose its test tags to UiAutomator here too.
            modifier = modifier.semantics { testTagsAsResourceId = true }
        )
    }
}

/**
 * Takes the full height when less than [topInset] is left. The sheet pads its content by that inset only at the top of
 * the screen: with a height that depends on the padding, it would move under the finger instead of scrolling its list.
 */
internal fun Modifier.fillIfReachingTopInset(topInset: Int): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val reachesInset = constraints.hasBoundedHeight && placeable.height > constraints.maxHeight - topInset
    layout(placeable.width, if (reachesInset) constraints.maxHeight else placeable.height) {
        placeable.placeRelative(0, 0)
    }
}
