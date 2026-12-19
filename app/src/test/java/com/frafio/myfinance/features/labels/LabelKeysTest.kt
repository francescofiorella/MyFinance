package com.frafio.myfinance.features.labels

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class LabelKeysTest {

    private val labelKeys = LabelKeys()

    @Test
    fun keys_areDistinct_andKeptWhenOtherLabelsChange() {
        val before = labelKeys.keysFor(listOf("Food", "Rent"))

        val after = labelKeys.keysFor(listOf("Gift", "Rent"))

        assertThat(before.values).containsNoDuplicates()
        assertThat(after["Rent"]).isEqualTo(before["Rent"])
        assertThat(before.values).doesNotContain(after["Gift"])
    }

    @Test
    fun aRenamedLabel_keepsItsKey() {
        val before = labelKeys.keysFor(listOf("Food", "Rent"))
        labelKeys.onRename("Food", "Meals")

        val after = labelKeys.keysFor(listOf("Meals", "Rent"))

        assertThat(after["Meals"]).isEqualTo(before["Food"])
    }

    @Test
    fun theOldNameCreatedAgain_getsItsOwnKey() {
        labelKeys.keysFor(listOf("Food"))
        labelKeys.onRename("Food", "Meals")
        labelKeys.keysFor(listOf("Meals"))

        assertThat(labelKeys.keysFor(listOf("Food", "Meals")).values).containsNoDuplicates()
    }

    @Test
    fun aFailedRename_followedByTheSameNameAdded_keepsTheKeysDistinct() {
        val before = labelKeys.keysFor(listOf("Food"))
        labelKeys.onRename("Food", "Meals")

        val after = labelKeys.keysFor(listOf("Food", "Meals"))

        assertThat(after["Food"]).isEqualTo(before["Food"])
        assertThat(after.values).containsNoDuplicates()
    }
}
