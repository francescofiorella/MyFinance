package com.frafio.myfinance.core.theme

import android.content.Context
import android.graphics.Typeface
import android.graphics.fonts.FontStyle.FONT_SLANT_UPRIGHT
import androidx.compose.ui.text.font.AndroidFont
import androidx.compose.ui.text.font.FontLoadingStrategy
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.frafio.myfinance.R
import java.nio.ByteBuffer

/**
 * Google Sans Flex at a given [weight]. A font resource wouldn't tell Android its weight, and the letters missing from the
 * font, such as the Cyrillic ones, would never be bold.
 */
internal class GoogleSansFlexFont(override val weight: FontWeight, roundness: Float) : AndroidFont(
    loadingStrategy = FontLoadingStrategy.Blocking,
    typefaceLoader = GoogleSansFlexLoader,
    variationSettings = FontVariation.Settings(
        FontVariation.weight(weight.weight),
        FontVariation.grade(0),
        FontVariation.slant(0f),
        FontVariation.width(100f),
        FontVariation.Setting(name = "ROND", value = roundness)
    )
) {
    override val style = FontStyle.Normal
}

private object GoogleSansFlexLoader : AndroidFont.TypefaceLoader {
    // The file is large: every weight shares it.
    private var file: ByteBuffer? = null

    override fun loadBlocking(context: Context, font: AndroidFont): Typeface {
        val weight = font.weight.weight
        val weightedFont = android.graphics.fonts.Font.Builder(loadFile(context))
            .setWeight(weight)
            .setFontVariationSettings(
                font.variationSettings.settings.joinToString { "'${it.axisName}' ${it.toVariationValue(null)}" }
            )
            .build()
        return Typeface.CustomFallbackBuilder(android.graphics.fonts.FontFamily.Builder(weightedFont).build())
            .setStyle(android.graphics.fonts.FontStyle(weight, FONT_SLANT_UPRIGHT))
            .build()
    }

    override suspend fun awaitLoad(context: Context, font: AndroidFont): Typeface = loadBlocking(context, font)

    @Synchronized
    private fun loadFile(context: Context): ByteBuffer = file
        ?: android.graphics.fonts.Font.Builder(context.resources, R.font.google_sans_flex).build().buffer.also { file = it }
}
