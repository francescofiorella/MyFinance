package com.frafio.myfinance.core.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.frafio.myfinance.R
import com.frafio.myfinance.core.data.model.CustomIcon
import com.frafio.myfinance.core.theme.MyFinanceTheme

private val MaterialSymbolsFamily = FontFamily(Font(R.font.material_symbols_rounded_filled))

// Emojis are wider than their font size, while the icons keep a margin: this makes them look as big.
private const val EMOJI_SCALE = 0.75f

/**
 * The [icon] picked by the user, or [defaultRes] without one or when this device can't draw it, such as an emoji picked
 * on a newer phone. Silent for TalkBack, so the text or the control around it must say what it stands for. The [tint]
 * doesn't apply to emojis.
 */
@Composable
fun CustomIconImage(
    icon: CustomIcon?,
    @DrawableRes defaultRes: Int,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
    size: Dp = 24.dp
) {
    if (icon != null && canDraw(icon)) {
        CustomIconGlyph(icon = icon, tint = tint, size = size, modifier = modifier)
    } else {
        Icon(
            painter = painterResource(id = defaultRes),
            contentDescription = null,
            tint = tint,
            modifier = modifier.size(size)
        )
    }
}

/** As [CustomIconImage], for an [icon] that this device is known to draw: it skips the check, which adds up in a grid. */
@Composable
fun CustomIconGlyph(icon: CustomIcon, tint: Color, size: Dp, modifier: Modifier = Modifier) {
    when (icon) {
        is CustomIcon.Emoji -> Glyph(icon.text, icon.fontFamily, size, size * EMOJI_SCALE, Color.Unspecified, modifier)
        is CustomIcon.Symbol -> Glyph(icon.text, icon.fontFamily, size, size, tint, modifier)
    }
}

private val CustomIcon.text: String
    get() = when (this) {
        is CustomIcon.Emoji -> value
        is CustomIcon.Symbol -> Character.toString(codepoint)
    }

private val CustomIcon.fontFamily: FontFamily
    get() = when (this) {
        is CustomIcon.Emoji -> FontFamily.Default
        is CustomIcon.Symbol -> MaterialSymbolsFamily
    }

@Composable
private fun canDraw(icon: CustomIcon): Boolean {
    val typeface by LocalFontFamilyResolver.current.resolve(icon.fontFamily)
    return remember(icon, typeface) {
        val paint = Paint().apply { setTypeface(typeface as? Typeface) }
        paint.hasGlyph(icon.text)
    }
}

/** A character drawn as an icon: [fontSize] is in dp, so it ignores the font scale. */
@Composable
private fun Glyph(text: String, fontFamily: FontFamily, size: Dp, fontSize: Dp, color: Color, modifier: Modifier) {
    val textSize = with(LocalDensity.current) { fontSize.toSp() }
    Box(
        modifier = modifier
            .size(size)
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            // The line is higher than the box, which would push the icon down.
            modifier = Modifier.wrapContentSize(unbounded = true),
            color = color,
            softWrap = false,
            maxLines = 1,
            overflow = TextOverflow.Visible,
            style = TextStyle(
                fontFamily = fontFamily,
                fontSize = textSize,
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            )
        )
    }
}

@Preview(showBackground = true)
@Composable
fun CustomIconImagePreview() {
    MyFinanceTheme {
        Row {
            CustomIconImage(icon = null, defaultRes = R.drawable.ic_sell_filled)
            CustomIconImage(icon = CustomIcon.Symbol("flight", 0xe539), defaultRes = R.drawable.ic_sell_filled)
            CustomIconImage(icon = CustomIcon.Emoji("💍"), defaultRes = R.drawable.ic_sell_filled)
        }
    }
}
