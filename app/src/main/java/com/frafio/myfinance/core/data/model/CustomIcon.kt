package com.frafio.myfinance.core.data.model

import androidx.compose.runtime.Immutable

/** An icon picked by the user: one of Google's Material Symbols or an emoji. Stored as its [encoded] form. */
@Immutable
sealed interface CustomIcon {
    val encoded: String

    /** The [codepoint] draws the symbol without looking its [name] up. */
    data class Symbol(val name: String, val codepoint: Int) : CustomIcon {
        override val encoded: String get() = "$SYMBOL_PREFIX$name:${codepoint.toString(HEX)}"
    }

    data class Emoji(val value: String) : CustomIcon {
        override val encoded: String get() = "$EMOJI_PREFIX$value"
    }

    companion object {
        private const val SYMBOL_PREFIX = "symbol:"
        private const val EMOJI_PREFIX = "emoji:"
        private const val HEX = 16

        /** Null when [encoded] is not an icon this version can read. */
        fun decode(encoded: String): CustomIcon? = when {
            encoded.startsWith(SYMBOL_PREFIX) -> {
                val name = encoded.removePrefix(SYMBOL_PREFIX).substringBeforeLast(':', missingDelimiterValue = "")
                val codepoint = encoded.substringAfterLast(':').toIntOrNull(HEX)?.takeIf(Character::isValidCodePoint)
                if (name.isNotEmpty() && codepoint != null) Symbol(name, codepoint) else null
            }
            encoded.startsWith(EMOJI_PREFIX) -> encoded.removePrefix(EMOJI_PREFIX).takeIf { it.isNotBlank() }?.let(::Emoji)
            else -> null
        }
    }
}
