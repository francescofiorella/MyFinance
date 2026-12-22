package com.frafio.myfinance.core.components

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import com.frafio.myfinance.R
import com.frafio.myfinance.core.data.model.CustomIcon
import com.frafio.myfinance.core.data.model.EmojiCatalog
import com.frafio.myfinance.core.data.model.IconCatalog
import com.frafio.myfinance.testing.screenshot.DefaultTestDevices
import com.frafio.myfinance.testing.screenshot.captureForDevice
import com.frafio.myfinance.testing.util.performClickAction
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
class IconPickerScreenshotTests {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun picker() = capture(current = CustomIcon.Symbol("flight", 0xe539))

    @Test
    fun picker_emojis() = capture(current = CustomIcon.Emoji("🙋🏽"), name = "IconPickerEmojis", showEmojis = true)

    @Test
    fun picker_withoutIcon_dark() = capture(current = null, darkMode = true)

    private fun capture(current: CustomIcon?, darkMode: Boolean = false, name: String = "IconPicker", showEmojis: Boolean = false) {
        val icons = IconCatalog.read(composeTestRule.activity)
        val emojis = EmojiCatalog.read(composeTestRule.activity)
        composeTestRule.captureForDevice(
            DefaultTestDevices.PHONE.spec, name, deviceName = if (darkMode) "phone_dark" else "phone", darkMode = darkMode, fullPage = false,
            capture = {
                if (showEmojis) {
                    // Without a touch, whose ripple would still be fading.
                    composeTestRule.onNodeWithContentDescription(composeTestRule.activity.getString(R.string.icon_kind_emoji)).performClickAction()
                    composeTestRule.waitForIdle()
                }
                composeTestRule.onRoot()
            }
        ) {
            Picker(icons, emojis, current)
        }
    }

    @Composable
    private fun Picker(icons: IconCatalog, emojis: EmojiCatalog, current: CustomIcon?) {
        IconPickerContent(
            modifier = Modifier.background(MaterialTheme.colorScheme.surfaceContainerLow),
            icons = icons,
            emojis = emojis,
            title = "Japan 2025",
            current = current,
            defaultRes = R.drawable.ic_sell_filled,
            onPick = {}
        )
    }
}
