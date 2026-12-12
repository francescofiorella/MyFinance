package com.frafio.myfinance.features.credits

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import com.frafio.myfinance.features.credits.components.LicenseSheet
import com.frafio.myfinance.testing.screenshot.DefaultTestDevices
import com.frafio.myfinance.testing.screenshot.captureForDevice
import com.frafio.myfinance.testing.screenshot.captureMultiDevice
import com.frafio.myfinance.testing.screenshot.capturePhoneDark
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class OpenSourceLicensesScreenScreenshotTests {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun openSourceLicenses() {
        composeTestRule.captureMultiDevice("OpenSourceLicensesScreen") {
            OpenSourceLicensesContent(libraries = testLibraries(), onBackClick = {}, onOpenLink = {})
        }
    }

    @Test
    fun openSourceLicenses_dark() {
        composeTestRule.capturePhoneDark("OpenSourceLicensesScreen") {
            OpenSourceLicensesContent(libraries = testLibraries(), onBackClick = {}, onOpenLink = {})
        }
    }

    @Test
    fun licenseSheet() {
        val library = testLibraries().libraries.first { it.uniqueId == "com.example:beta" }
        composeTestRule.captureForDevice(DefaultTestDevices.PHONE.spec, "LicenseSheet", deviceName = "phone") {
            LicenseSheet(library = library, onDismiss = {})
        }
    }
}
