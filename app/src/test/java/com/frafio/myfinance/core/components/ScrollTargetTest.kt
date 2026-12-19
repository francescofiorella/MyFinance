package com.frafio.myfinance.core.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.frafio.myfinance.testing.util.setThemedContent
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The list is 600 dp tall; its rows are 72 dp tall, or 40 dp every seventh one. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-mdpi")
class ScrollTargetTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var state: LazyListState
    private lateinit var scope: CoroutineScope

    private fun setList(count: Int, from: Int = 0) {
        composeTestRule.setThemedContent {
            state = rememberLazyListState(initialFirstVisibleItemIndex = from)
            scope = rememberCoroutineScope()
            LazyColumn(state = state, modifier = Modifier.height(600.dp).testTag("list")) {
                items(count) {
                    Text(text = "Row $it", modifier = Modifier.fillMaxWidth().height(if (it % 7 == 0) 40.dp else 72.dp))
                }
            }
        }
    }

    private fun scrollTo(index: Int, headerIndex: Int = index, coveredBottom: Int = 0) {
        composeTestRule.runOnIdle { scope.launch { state.animateScrollToEntry(index, headerIndex, coveredBottom) } }
        composeTestRule.waitForIdle()
    }

    private fun assertOnTop(index: Int) {
        assertThat(state.firstVisibleItemIndex).isEqualTo(index)
        assertThat(state.firstVisibleItemScrollOffset).isEqualTo(0)
    }

    @Test
    fun farTarget_endsOnTop() {
        setList(count = 500)
        scrollTo(400)
        assertOnTop(400)
        scrollTo(2)
        assertOnTop(2)
    }

    @Test
    fun tooFewItemsBelow_alreadyVisible_doesNotMove() {
        setList(count = 10)
        scrollTo(6)
        assertOnTop(0)
    }

    @Test
    fun tooFewItemsBelow_hidden_endsAtTheEndOfTheList() {
        setList(count = 14)
        scrollTo(12)
        assertThat(state.canScrollForward).isFalse()
    }

    @Test
    fun itemThatFitsBelowItsHeader_putsTheHeaderOnTop() {
        setList(count = 60)
        scrollTo(index = 27, headerIndex = 20)
        assertOnTop(20)
    }

    @Test
    fun itemThatDoesNotFitBelowItsHeader_endsOnTop() {
        setList(count = 60)
        scrollTo(index = 35, headerIndex = 20)
        assertOnTop(35)
    }

    @Test
    fun itemCoveredBelowItsHeader_endsOnTop() {
        setList(count = 60)
        // From the top of row 20 to the end of row 27 there are 512 dp.
        scrollTo(index = 27, headerIndex = 20, coveredBottom = 100)
        assertOnTop(27)
    }

    @Test
    fun tooFewItemsBelow_withACoveredLastItem_endsAtTheEndOfTheList() {
        setList(count = 10)
        // Row 7 ends at 512 dp.
        scrollTo(index = 7, coveredBottom = 100)
        assertThat(state.canScrollForward).isFalse()
    }

    @Test
    fun aTouch_stopsTheScroll_butNotTheCaller() {
        setList(count = 60)
        var finished = false
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.runOnUiThread {
            scope.launch {
                state.animateScrollToEntry(25)
                finished = true
            }
        }
        composeTestRule.mainClock.advanceTimeBy(150)
        composeTestRule.onNodeWithTag("list").performTouchInput {
            down(center)
            moveBy(Offset(0f, 100f))
            up()
        }
        composeTestRule.mainClock.autoAdvance = true
        composeTestRule.waitForIdle()

        assertThat(finished).isTrue()
        assertThat(state.firstVisibleItemIndex).isLessThan(25)
    }
}
