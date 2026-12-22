package com.frafio.myfinance.core.data.model

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.frafio.myfinance.R

enum class IconGroup(
    override val key: String,
    @get:StringRes override val titleRes: Int,
    @get:DrawableRes override val iconRes: Int
) : PickerGroup {
    TRAVEL("travel", R.string.icons_travel, R.drawable.ic_luggage_filled),
    TRANSPORT("transport", R.string.icons_transport, R.drawable.ic_directions_car_filled),
    HOME("home", R.string.icons_home, R.drawable.ic_home_filled),
    ACTIVITIES("activities", R.string.icons_activities, R.drawable.ic_sports_soccer_filled),
    BUSINESS("business", R.string.icons_business, R.drawable.ic_work_filled),
    PEOPLE("people", R.string.icons_people, R.drawable.ic_person_filled),
    MAPS("maps", R.string.icons_maps, R.drawable.ic_location_on_filled)
}

/** Google's icons, most popular first, from the list that `tools/generate_material_symbols.py` writes. */
class IconCatalog(lines: Sequence<String>) : PickerCatalog<CustomIcon.Symbol>(parse(lines)) {

    companion object : PickerCatalogLoader<IconCatalog>("material_symbols.tsv", ::IconCatalog) {
        private fun parse(lines: Sequence<String>): List<Entry<CustomIcon.Symbol>> =
            lines.map { line ->
                val [name, codepoint, group, words] = line.split('\t')
                Entry(CustomIcon.Symbol(name, codepoint.toInt(16)), group, listOf(name.replace('_', ' ')), words)
            }.toList()
    }
}
