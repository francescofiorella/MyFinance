package com.frafio.myfinance.core.components

import androidx.compose.foundation.text.input.InputTransformation

/** Ignores what would make the text no longer a number with a decimal dot, such as a comma. */
internal val NumbersOnly = InputTransformation {
    val newText = asCharSequence().toString()
    if (newText.isNotEmpty() && newText.toDoubleOrNull() == null && newText != ".") {
        revertAllChanges()
    }
}
