package com.frafio.myfinance.core.data.model

import android.graphics.Paint
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.frafio.myfinance.R

enum class EmojiGroup(
    override val key: String,
    @get:StringRes override val titleRes: Int,
    @get:DrawableRes override val iconRes: Int
) : PickerGroup {
    SMILEYS("smileys", R.string.emojis_smileys, R.drawable.ic_mood_filled),
    PEOPLE("people", R.string.icons_people, R.drawable.ic_emoji_people_filled),
    NATURE("nature", R.string.emojis_nature, R.drawable.ic_emoji_nature_filled),
    FOOD("food", R.string.emojis_food, R.drawable.ic_emoji_food_beverage_filled),
    TRAVEL("travel", R.string.emojis_travel, R.drawable.ic_emoji_transportation_filled),
    ACTIVITIES("activities", R.string.emojis_activities, R.drawable.ic_trophy_filled),
    OBJECTS("objects", R.string.emojis_objects, R.drawable.ic_emoji_objects_filled),
    SYMBOLS("symbols", R.string.emojis_symbols, R.drawable.ic_emoji_symbols_filled),
    FLAGS("flags", R.string.emojis_flags, R.drawable.ic_flag_filled)
}

/** An emoji with its skin tones and genders, if any, in the rows to show them in; they include the [icon] itself. */
data class EmojiItem(val icon: CustomIcon.Emoji, val variants: List<List<CustomIcon.Emoji>> = emptyList()) {
    operator fun contains(icon: CustomIcon?): Boolean = icon == this.icon || variants.any { icon in it }
}

/** The emojis of the list that `tools/generate_emojis.py` writes, without those the device [canDraw] not. */
class EmojiCatalog(lines: Sequence<String>, canDraw: (String) -> Boolean = { true }) :
    PickerCatalog<EmojiItem>(parse(lines, canDraw)) {

    companion object : PickerCatalogLoader<EmojiCatalog>("emojis.tsv", { EmojiCatalog(it, Paint()::hasGlyph) }) {
        private const val SKIN_TONES = 5

        private fun parse(lines: Sequence<String>, canDraw: (String) -> Boolean): List<Entry<EmojiItem>> =
            lines.mapNotNull { line ->
                val [emoji, group, names, words, variants] = line.split('\t')
                if (!canDraw(emoji)) return@mapNotNull null
                val rows = rows(variants.split(' ').filter { it.isNotEmpty() })
                    .map { row -> row.filter(canDraw).map(CustomIcon::Emoji) }
                    .filter { it.isNotEmpty() }
                Entry(EmojiItem(CustomIcon.Emoji(emoji), rows), group, names.split(','), words)
            }.toList()

        /** A row per gender: the neutral emoji and its skin tones. A couple has every pair of tones instead. */
        private fun rows(variants: List<String>): List<List<String>> =
            if (variants.size == 1 + SKIN_TONES * SKIN_TONES) {
                listOf(variants.take(1)) + variants.drop(1).chunked(SKIN_TONES)
            } else {
                variants.chunked(1 + SKIN_TONES)
            }
    }
}
