package com.frafio.myfinance.core.components

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ListGenerationTest {

    private val page = (1..50).map { "id$it" }

    @Test
    fun oneAdded_orOneRemoved_isSmall() {
        assertThat(isSmallListChange(page, listOf("new") + page)).isTrue()
        assertThat(isSmallListChange(page, page - "id7")).isTrue()
        assertThat(isSmallListChange(listOf("id1"), emptyList())).isTrue()
    }

    @Test
    fun oneAddedAndOneRemoved_isSmall() {
        // Deleting from a full page brings in the first row of the next one.
        assertThat(isSmallListChange(page, page - "id7" + "id51")).isTrue()
    }

    @Test
    fun aDifferentOrder_isSmall() {
        assertThat(isSmallListChange(page, page.reversed())).isTrue()
    }

    @Test
    fun theNextPage_isSmall() {
        assertThat(isSmallListChange(page, page + (51..100).map { "id$it" })).isTrue()
    }

    @Test
    fun theFirstLoad_isNotSmall() {
        assertThat(isSmallListChange(emptyList(), page)).isFalse()
    }

    @Test
    fun aFilter_isNotSmall() {
        assertThat(isSmallListChange(page, listOf("id3", "id9"))).isFalse()
        assertThat(isSmallListChange(listOf("id3", "id9"), page)).isFalse()
    }
}
