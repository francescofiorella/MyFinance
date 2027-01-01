package com.frafio.myfinance.core.components

import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.insert

/** Ignores what would make the text no longer a number with a decimal dot, such as a comma. */
internal val NumbersOnly = InputTransformation {
    val newText = asCharSequence().toString()
    if (newText.isNotEmpty() && newText.toDoubleOrNull() == null && newText != ".") {
        revertAllChanges()
    }
}

/** Shows the thousands separator of a number while it is typed; the text of the field stays without it. */
internal val ThousandsSeparator = OutputTransformation {
    separatorPositions(asCharSequence()).forEach { insert(it, ",") }
}

/** The [number] as [ThousandsSeparator] shows it. */
internal fun withThousandsSeparator(number: CharSequence): String =
    separatorPositions(number).fold(StringBuilder(number)) { text, position -> text.insert(position, ",") }.toString()

// From the last one, so that inserting a separator doesn't move the others.
private fun separatorPositions(number: CharSequence): List<Int> {
    val integerEnd = number.indexOf('.').takeIf { it != -1 } ?: number.length
    return (integerEnd - 3 downTo 1 step 3).filter { number[it - 1].isDigit() }
}
