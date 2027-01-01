package com.frafio.myfinance.features.add.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.frafio.myfinance.R
import com.frafio.myfinance.core.components.NumbersOnly
import com.frafio.myfinance.core.components.ThousandsSeparator
import com.frafio.myfinance.core.components.withThousandsSeparator
import com.frafio.myfinance.core.theme.MyFinanceTheme
import com.frafio.myfinance.core.utils.currencySymbol

private val CursorWidth = 2.dp

// Below this, an amount that is still too long scrolls.
private const val MinScale = 0.5f

/** The amount at the top of the form, after the currency symbol; it shrinks when it is too long for the width. */
@Composable
fun AmountField(
    priceState: TextFieldState,
    priceError: String?,
    enabled: Boolean,
    currencyCode: String,
    modifier: Modifier = Modifier
) {
    val label = stringResource(R.string.amount)
    val colors = MaterialTheme.colorScheme
    val isEmpty = priceState.text.isEmpty()
    val style = MaterialTheme.typography.displayLarge.copy(
        fontSize = 52.sp,
        lineHeight = 64.sp,
        fontWeight = FontWeight.SemiBold
    )
    val zeroColor by animateColorAsState(
        targetValue = if (priceError != null) colors.error else colors.outline,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()
    )
    val color = when {
        !enabled -> colors.onSurface.copy(alpha = 0.38f)
        isEmpty -> zeroColor
        else -> colors.onSurface
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        val symbol = "${currencySymbol(currencyCode)} "
        val number = withThousandsSeparator(priceState.text).ifEmpty { "0" }
        val (fittingStyle, numberWidth) = rememberFittingStyle(symbol, number, style, constraints.maxWidth)
        val shownStyle = fittingStyle.copy(color = color)

        BasicTextField(
            state = priceState,
            modifier = modifier
                .testTag("add_amount_field")
                .fillMaxWidth()
                // Looks equal on both sides: the top bar already leaves space, and the digits sit high in their line.
                .padding(top = 8.dp, bottom = 24.dp)
                .semantics {
                    contentDescription = label
                    if (priceError != null) error(priceError)
                },
            enabled = enabled,
            inputTransformation = NumbersOnly,
            outputTransformation = ThousandsSeparator,
            // At the end, so that the cursor of an empty field comes after the zero.
            textStyle = shownStyle.copy(textAlign = TextAlign.End),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal,
                imeAction = ImeAction.Next
            ),
            lineLimits = TextFieldLineLimits.SingleLine,
            cursorBrush = SolidColor(if (priceError != null) colors.error else colors.primary),
            decorator = { innerTextField ->
                Box(contentAlignment = Alignment.Center) {
                    Row {
                        Text(text = symbol, style = shownStyle, maxLines = 1, modifier = Modifier.clearAndSetSemantics {})
                        Box(
                            modifier = Modifier.width(with(LocalDensity.current) { numberWidth.toDp() }),
                            propagateMinConstraints = true
                        ) {
                            if (isEmpty) {
                                Text(text = number, style = shownStyle, maxLines = 1, modifier = Modifier.clearAndSetSemantics {})
                            }
                            innerTextField()
                        }
                    }
                }
            }
        )
        FormError(
            error = priceError,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 4.dp)
        )
    }
}

/** [style], shrunk until the [symbol] and the [number] fit in [maxWidth], and the width of the number with its cursor. */
@Composable
private fun rememberFittingStyle(symbol: String, number: String, style: TextStyle, maxWidth: Int): Pair<TextStyle, Int> {
    val textMeasurer = rememberTextMeasurer()
    val cursorWidth = with(LocalDensity.current) { CursorWidth.roundToPx() }
    return remember(textMeasurer, symbol, number, style, maxWidth, cursorWidth) {
        fun width(text: String, style: TextStyle) = textMeasurer.measure(text, style, maxLines = 1, softWrap = false).size.width

        val fullWidth = width(symbol, style) + width(number, style) + cursorWidth
        val scale = (maxWidth.toFloat() / fullWidth).coerceIn(MinScale, 1f)
        val fittingStyle = if (scale < 1f) style.copy(fontSize = style.fontSize * scale) else style
        val spaceLeft = maxWidth - width(symbol, fittingStyle)
        fittingStyle to (width(number, fittingStyle) + cursorWidth).coerceAtMost(spaceLeft)
    }
}

@Preview(showBackground = true)
@Composable
fun AmountFieldPreview() {
    MyFinanceTheme {
        AmountField(priceState = rememberTextFieldState("8.50"), priceError = null, enabled = true, currencyCode = "EUR")
    }
}
