package com.frafio.myfinance.features.credits

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.frafio.myfinance.R
import com.google.common.truth.Truth.assertThat
import com.mikepenz.aboutlibraries.Libs
import com.mikepenz.aboutlibraries.util.withJson
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

// Guards the AboutLibraries plugin configuration: what it generates is what the licences screen shows.
@RunWith(RobolectricTestRunner::class)
class GeneratedLicensesTest {

    private val libs: Libs = Libs.Builder()
        .withJson(ApplicationProvider.getApplicationContext(), R.raw.aboutlibraries)
        .build()

    private val ids = libs.libraries.map { it.uniqueId }

    @Test
    fun includesTheShippedDependencies() {
        assertThat(ids).containsAtLeast(
            "androidx.compose.material3:material3",
            "com.google.firebase:firebase-auth",
            "com.squareup.okhttp3:okhttp",
            "com.mikepenz:aboutlibraries-core"
        )
    }

    @Test
    fun includesGoogleSansFlex_withTheOflAndTheFontCopyright() {
        val font = libs.libraries.single { it.uniqueId == "com.google.fonts:google-sans-flex" }
        val license = font.licenses.single()

        assertThat(license.name).isEqualTo("SIL Open Font License 1.1")
        assertThat(license.licenseContent).startsWith("Copyright 2015 Google LLC. All Rights Reserved.")
        assertThat(license.licenseContent).contains("SIL OPEN FONT LICENSE Version 1.1")
    }

    @Test
    fun includesMaterialSymbols_underApache2() {
        val icons = libs.libraries.single { it.uniqueId == "com.google.fonts:material-symbols" }

        assertThat(icons.licenses.map { it.spdxId }).containsExactly("Apache-2.0")
    }

    @Test
    fun includesTheEmojis_withTheUnicodeLicenseForTheirNames() {
        assertThat(ids).contains("androidx.emoji2:emoji2-emojipicker")
        val names = libs.libraries.single { it.uniqueId == "org.unicode:cldr" }

        assertThat(names.licenses.single().licenseContent).startsWith("UNICODE LICENSE V3")
    }

    @Test
    fun excludesTestOnlyDependencies() {
        listOf("robolectric", "roborazzi", "turbine", "com.google.truth", "mockwebserver", "junit").forEach { testOnly ->
            assertThat(ids.filter { it.contains(testOnly) }).isEmpty()
        }
    }

    @Test
    fun everyLibrary_hasALicenseTextOrALink() {
        val withNeither = libs.libraries.filter { it.licensesWithText.isEmpty() && it.licenseUrl == null }

        assertThat(withNeither.map { it.uniqueId }).isEmpty()
    }

    @Test
    fun everyLibraryHasALicense() {
        assertThat(libs.libraries.filter { it.licenses.isEmpty() }.map { it.uniqueId }).isEmpty()
    }
}
