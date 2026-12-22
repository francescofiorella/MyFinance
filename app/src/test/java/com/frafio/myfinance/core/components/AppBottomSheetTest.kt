package com.frafio.myfinance.core.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.frafio.myfinance.testing.util.setThemedContent
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AppBottomSheetTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun aSheet_takesTheFullHeight_onlyWhenItReachesTheTopInset() {
        composeTestRule.setThemedContent {
            val topInset = with(LocalDensity.current) { 24.dp.roundToPx() }
            listOf("reaching" to 180.dp, "shorter" to 170.dp).forEach { (tag, height) ->
                Box(modifier = Modifier.size(200.dp)) {
                    Box(modifier = Modifier.testTag(tag).fillIfReachingTopInset(topInset)) {
                        Spacer(modifier = Modifier.height(height))
                    }
                }
            }
        }

        composeTestRule.onNodeWithTag("reaching").assertHeightIsEqualTo(200.dp)
        composeTestRule.onNodeWithTag("shorter").assertHeightIsEqualTo(170.dp)
    }
}
