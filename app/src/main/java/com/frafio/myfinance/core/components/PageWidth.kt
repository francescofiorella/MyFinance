package com.frafio.myfinance.core.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp

/** The widest a page gets: on a large screen, longer lines would be hard to follow. */
@OptIn(ExperimentalMaterial3Api::class)
internal val MaxPageWidth: Dp = BottomSheetDefaults.SheetMaxWidth

/** Takes the whole width, with the content in the middle and never wider than [MaxPageWidth]. */
internal fun Modifier.pageWidth(): Modifier =
    fillMaxWidth().wrapContentWidth().widthIn(max = MaxPageWidth).fillMaxWidth()
