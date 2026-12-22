package com.frafio.myfinance.core.data.model

import android.graphics.Paint
import androidx.core.content.res.ResourcesCompat
import androidx.test.core.app.ApplicationProvider
import com.frafio.myfinance.R
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class IconCatalogTest {

    private val bundled = IconCatalog.read(ApplicationProvider.getApplicationContext())

    @Test
    fun everyBundledIcon_isInTheFont() {
        val typeface = ResourcesCompat.getFont(ApplicationProvider.getApplicationContext(), R.font.material_symbols_rounded_filled)
        val paint = Paint().apply { setTypeface(typeface) }

        assertThat(bundled.items).isNotEmpty()
        assertThat(bundled.items.filterNot { paint.hasGlyph(Character.toString(it.codepoint)) }).isEmpty()
        // The check above can fail: this codepoint is in no font.
        assertThat(paint.hasGlyph(Character.toString(0x10FFFD))).isFalse()
    }

    @Test
    fun everyGroup_hasIcons() {
        assertThat(IconGroup.entries.filter { bundled.group(it).isEmpty() }).isEmpty()
    }

    @Test
    fun search_putsNamesBeforeSearchWords_andWholeWordsBeforeBeginnings() {
        val catalog = IconCatalog(
            sequenceOf(
                "garage\ta1\thome\tcar parking",
                "category\ta2\t\tcarousel",
                "card_giftcard\ta3\tbusiness\tpresent",
                "directions_car\ta4\ttransport\tdrive",
                "car\ta5\ttransport\tdrive",
                "flight\ta6\ttravel\tplane",
            )
        )

        assertThat(catalog.search("Car").map { it.name })
            .containsExactly("car", "directions_car", "card_giftcard", "garage", "category").inOrder()
        assertThat(catalog.search("car park").map { it.name }).containsExactly("garage")
        assertThat(catalog.search(" ")).isEmpty()
        assertThat(catalog.search("zzz")).isEmpty()
    }
}
