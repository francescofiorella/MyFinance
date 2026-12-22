package com.frafio.myfinance.core.components

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.frafio.myfinance.R
import com.frafio.myfinance.core.data.model.CustomIcon
import com.frafio.myfinance.testing.util.setThemedContent
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "xxhdpi")
class CustomIconImageTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun whatTheDeviceCannotDraw_showsTheDefault() {
        // In no font.
        val unknown = 0x10FFFD
        setIcons(
            "default" to null,
            "emoji" to CustomIcon.Emoji("🍕"),
            "unknown emoji" to CustomIcon.Emoji(Character.toString(unknown)),
            "unknown symbol" to CustomIcon.Symbol("unknown", unknown)
        )

        assertThat(drawn("unknown emoji").sameAs(drawn("default"))).isTrue()
        assertThat(drawn("unknown symbol").sameAs(drawn("default"))).isTrue()
        assertThat(drawn("emoji").sameAs(drawn("default"))).isFalse()
    }

    @Test
    fun aSymbolAndAnEmoji_areAsBigAsTheDefault_andInTheSamePlace() {
        // All three fill the width of an icon.
        setIcons("default" to null, "symbol" to CustomIcon.Symbol("sell", 0xf05b), "emoji" to CustomIcon.Emoji("⬛"))

        val default = drawn("default").edges()
        listOf("symbol", "emoji").forEach { tag ->
            drawn(tag).edges().zip(default).forEach { (edge, expected) -> assertThat(edge).isWithin(1).of(expected) }
        }
    }

    private fun setIcons(vararg icons: Pair<String, CustomIcon?>) = composeTestRule.setThemedContent {
        Row {
            icons.forEach { (tag, icon) ->
                // The margin shows what is drawn outside the icon's box.
                Box(modifier = Modifier.testTag(tag).background(Color.White).padding(8.dp)) {
                    CustomIconImage(icon = icon, defaultRes = R.drawable.ic_sell_filled, tint = Color.Black)
                }
            }
        }
    }

    private fun drawn(tag: String): Bitmap = composeTestRule.onNodeWithTag(tag).captureToImage().asAndroidBitmap()

    /** Left, top, right and bottom of what is drawn, in pixels. */
    private fun Bitmap.edges(): List<Int> {
        val drawn = (0 until width * height).filter { getColor(it % width, it / width).luminance() < 0.5f }
        val columns = drawn.map { it % width }
        val rows = drawn.map { it / width }
        return listOf(columns.min(), rows.min(), columns.max(), rows.max())
    }
}
