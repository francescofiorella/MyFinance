package com.frafio.myfinance.core.data.model

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class CustomIconTest {

    @Test
    fun encodedIcons_decodeBack() {
        val flight = CustomIcon.Symbol("flight", 0xe539)
        val ring = CustomIcon.Emoji("💍")

        assertThat(flight.encoded).isEqualTo("symbol:flight:e539")
        assertThat(ring.encoded).isEqualTo("emoji:💍")
        assertThat(CustomIcon.decode(flight.encoded)).isEqualTo(flight)
        assertThat(CustomIcon.decode(ring.encoded)).isEqualTo(ring)
    }

    @Test
    fun unreadableIcons_decodeToNull() {
        listOf("", "flight", "photo:me.png", "symbol:", "symbol:flight", "symbol::e539", "symbol:flight:plane", "symbol:flight:ffffff", "emoji:")
            .forEach { assertThat(CustomIcon.decode(it)).isNull() }
    }
}
