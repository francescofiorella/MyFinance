package com.frafio.myfinance.core.data.model

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EmojiCatalogTest {

    @Test
    fun theBundledList_fillsEveryGroup_andNeverRepeatsAnEmoji() {
        val bundled = EmojiCatalog.read(ApplicationProvider.getApplicationContext())

        EmojiGroup.entries.forEach { group ->
            val emojis = bundled.group(group).map { it.icon }
            assertThat(emojis).isNotEmpty()
            assertThat(emojis).containsNoDuplicates()
        }
        // Both in Smileys and in Symbols.
        assertThat(bundled.search("red heart").map { it.icon }).containsNoDuplicates()
        assertThat(bundled.search("red heart").first().icon).isEqualTo(CustomIcon.Emoji("❤️"))
        assertThat(bundled.search("pizza").first().icon).isEqualTo(CustomIcon.Emoji("🍕"))
    }

    @Test
    fun search_worksInItalianToo_withOrWithoutAccents() {
        val bundled = EmojiCatalog.read(ApplicationProvider.getApplicationContext())

        assertThat(bundled.search("spiaggia").map { it.icon.value }).contains("🏖️")
        assertThat(bundled.search("Caffè").map { it.icon.value }).contains("☕")
        assertThat(bundled.search("caffe")).isEqualTo(bundled.search("Caffè"))
        // An Italian name counts as much as an English one.
        assertThat(bundled.search("bandiera italia").first().icon.value).isEqualTo("🇮🇹")
        assertThat(bundled.search("dell'acqua")).isNotEmpty()
    }

    @Test
    fun variants_haveARowPerGender_andCouplesARowPerFirstSkinTone() {
        // Unfiltered: the font of the tests lacks some of the couples.
        val bundled = ApplicationProvider.getApplicationContext<Context>().assets.open("emojis.tsv").bufferedReader()
            .useLines { EmojiCatalog(it) }
        fun rowSizes(emoji: String) = bundled.items.single { it.icon.value == emoji }.variants.map { it.size }

        assertThat(rowSizes("👋")).containsExactly(6)
        assertThat(rowSizes("🙋")).containsExactly(6, 6, 6)
        assertThat(rowSizes("👭")).containsExactly(1, 5, 5, 5, 5, 5).inOrder()
        assertThat(rowSizes("🍕")).isEmpty()
    }

    @Test
    fun whatTheDeviceCannotDraw_isLeftOut() {
        val catalog = EmojiCatalog(
            sequenceOf("😀\tsmileys\tgrinning face\t\t", "👋\tpeople\twaving hand\t\t👋 👋🏻 👋🏼 👋🏽 👋🏾 👋🏿"),
            canDraw = { it != "😀" && it != "👋🏿" }
        )

        val wave = catalog.items.single()
        assertThat(wave.icon.value).isEqualTo("👋")
        assertThat(wave.variants.single().map { it.value }).containsExactly("👋", "👋🏻", "👋🏼", "👋🏽", "👋🏾").inOrder()
    }
}
