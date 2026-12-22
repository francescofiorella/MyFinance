package com.frafio.myfinance.core.data.model

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import java.text.Normalizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** A group to browse the items of a [PickerCatalog] by; [key] is its name in the catalogue's file. */
interface PickerGroup {
    val key: String

    @get:StringRes
    val titleRes: Int

    @get:DrawableRes
    val iconRes: Int
}

/** Items to pick from, browsed by group or searched by their names and search words. */
open class PickerCatalog<T>(private val entries: List<Entry<T>>) {

    /**
     * [names], one per language, and [words] are lowercase words without accents, separated by spaces. An item has an
     * entry for each of its groups.
     */
    class Entry<T>(val item: T, val group: String, names: List<String>, words: String) {
        // They start with a space, so that " car" finds the words starting with "car".
        internal val names = names.map { " $it " }
        internal val allWords = this.names.joinToString("") + " $words "
    }

    private val byGroup: Map<String, List<T>> = entries.groupBy({ it.group }, { it.item })

    val items: List<T> get() = entries.map { it.item }.distinct()

    fun group(group: PickerGroup): List<T> = byGroup[group.key].orEmpty()

    /** The items matching every word of the [query], best match first: by name, then by search words. */
    fun search(query: String): List<T> {
        val words = wordsOf(query)
        if (words.isEmpty()) return emptyList()
        return entries
            .mapNotNull { entry -> entry.rank(words)?.let { it to entry.item } }
            .sortedBy { it.first }
            .map { it.second }
            .distinct()
    }

    private fun Entry<T>.rank(query: List<String>): Int? = when {
        query.joinToString(" ", prefix = " ", postfix = " ") in names -> 0
        names.any { name -> query.all { " $it " in name } } -> 1
        names.any { name -> query.all { " $it" in name } } -> 2
        query.all { " $it " in allWords } -> 3
        query.all { " $it" in allWords } -> 4
        else -> null
    }

    private companion object {
        val ACCENTS = Regex("\\p{M}+")
        val SEPARATORS = Regex("[^a-z0-9]+")

        /** As the scripts in `tools` split the names: "l'Aperò" is "l" and "apero". */
        fun wordsOf(query: String): List<String> =
            Normalizer.normalize(query, Normalizer.Form.NFKD).replace(ACCENTS, "").lowercase()
                .split(SEPARATORS).filter { it.isNotEmpty() }
    }
}

/** Reads the catalogue in the file [asset] once, then keeps it. */
abstract class PickerCatalogLoader<C : PickerCatalog<*>>(
    private val asset: String,
    private val parse: (Sequence<String>) -> C
) {
    private val loading = Mutex()

    /** Null before the first [load]. */
    @Volatile
    var loaded: C? = null
        private set

    suspend fun load(context: Context): C =
        loaded ?: loading.withLock { loaded ?: withContext(Dispatchers.IO) { read(context) } }

    fun read(context: Context): C =
        context.assets.open(asset).bufferedReader().useLines(parse).also { loaded = it }
}
