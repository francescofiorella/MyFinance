package com.frafio.myfinance.features.labels

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.frafio.myfinance.R
import com.frafio.myfinance.core.data.enums.db.FinanceCode
import com.frafio.myfinance.core.data.model.Expense
import com.frafio.myfinance.core.data.repository.LoadingRepository
import com.frafio.myfinance.core.navigation.rememberMyFinanceAppState
import com.frafio.myfinance.testing.data.testExpense
import com.frafio.myfinance.testing.repository.TestExpensesLocalRepository
import com.frafio.myfinance.testing.repository.TestExpensesRepository
import com.frafio.myfinance.testing.repository.TestUserPreferencesRepository
import com.frafio.myfinance.testing.util.MainDispatcherRule
import com.frafio.myfinance.testing.util.performClickAction
import com.frafio.myfinance.testing.util.setThemedContent
import com.frafio.myfinance.testing.util.string
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp")
class LabelsScreenTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val composeTestRule = createComposeRule()

    private val expensesRepository = TestExpensesRepository()
    private val expensesLocalRepository = TestExpensesLocalRepository()
    private val userPreferencesRepository = TestUserPreferencesRepository()
    private lateinit var backDispatcher: OnBackPressedDispatcher
    private val events = mutableListOf<LabelsUiEvent>()
    private val openedLabels = mutableListOf<String>()
    private var backClicks = 0
    private var systemBacks = 0

    private fun setScreen(
        labels: List<String> = listOf("food", "travel"),
        startEditing: Boolean = false,
        expenses: List<Expense> = emptyList()
    ) {
        userPreferencesRepository.setLabels(labels)
        expensesLocalRepository.sendExpenses(expenses)
        val viewModel = LabelsViewModel(
            expensesRepository,
            LoadingRepository(),
            userPreferencesRepository,
            expensesLocalRepository,
            UnconfinedTestDispatcher()
        )
        composeTestRule.setThemedContent(inline = true) {
            LaunchedEffect(Unit) { viewModel.uiEvents.collect { events += it } }
            backDispatcher = LocalOnBackPressedDispatcherOwner.current!!.onBackPressedDispatcher
            // Stands for the navigation, which gets Back when the screen does not use it.
            BackHandler { systemBacks++ }
            LabelsScreen(
                appState = rememberMyFinanceAppState(),
                viewModel = viewModel,
                startEditing = startEditing,
                onBackClick = { backClicks++ },
                onLabelClick = { openedLabels += it }
            )
        }
    }

    private fun pressBack() {
        composeTestRule.runOnIdle { backDispatcher.onBackPressed() }
        composeTestRule.waitForIdle()
    }

    private fun pencil() = composeTestRule.onNodeWithContentDescription(string(R.string.manage_labels))

    private fun navigateUp() = composeTestRule.onNodeWithContentDescription(string(R.string.navigate_up))

    private fun confirm() = composeTestRule.onNodeWithContentDescription(string(R.string.confirm))

    @Test
    fun showsTheLabels_fromPreferences_andBack() {
        setScreen()

        composeTestRule.onNodeWithTag("labels_list").assertIsDisplayed()
        composeTestRule.onNodeWithText("food").assertIsDisplayed()
        composeTestRule.onNodeWithText("travel").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription(string(R.string.navigate_up)).performClick()
        assertThat(backClicks).isEqualTo(1)
    }

    @Test
    fun tappingALabel_opensIt() {
        setScreen(expenses = listOf(testExpense(labels = listOf("food"))))

        composeTestRule.onNodeWithText("food").performClick()

        assertThat(openedLabels).containsExactly("food")
    }

    @Test
    fun back_leavesEditModeFirst_thenTheScreen() {
        setScreen()
        pencil().performClick()
        pencil().assertDoesNotExist()

        pressBack()
        pencil().assertIsDisplayed()
        assertThat(systemBacks).isEqualTo(0)

        pressBack()
        assertThat(systemBacks).isEqualTo(1)
    }

    @Test
    fun navigateUp_leavesEditModeFirst_thenTheScreen() {
        setScreen()
        pencil().performClick()

        navigateUp().performClick()
        pencil().assertIsDisplayed()
        assertThat(backClicks).isEqualTo(0)

        navigateUp().performClick()
        assertThat(backClicks).isEqualTo(1)
    }

    @Test
    fun back_whileRenaming_onlyCancelsTheRename() {
        setScreen()
        pencil().performClick()
        startRenaming()

        pressBack()
        assertRenameCancelled()

        startRenaming()
        navigateUp().performClick()
        assertRenameCancelled()

        pressBack()
        pencil().assertIsDisplayed()
        assertThat(systemBacks).isEqualTo(0)
        assertThat(backClicks).isEqualTo(0)
        assertThat(expensesRepository.editedLabels).isEmpty()
    }

    @Test
    fun openedInEditMode_backWhileRenaming_onlyCancelsTheRename() {
        setScreen(startEditing = true)
        startRenaming()

        pressBack()
        assertRenameCancelled()
        assertThat(systemBacks).isEqualTo(0)

        pressBack()
        assertThat(systemBacks).isEqualTo(1)
    }

    private fun startRenaming() {
        composeTestRule.onAllNodesWithContentDescription(string(R.string.edit))[0].performClick()
        composeTestRule.onNodeWithContentDescription(string(R.string.close)).assertIsDisplayed()
    }

    /** The row is back to its name and buttons, still in edit mode. */
    private fun assertRenameCancelled() {
        composeTestRule.onNodeWithContentDescription(string(R.string.close)).assertDoesNotExist()
        composeTestRule.onNodeWithText("food").assertIsDisplayed()
        composeTestRule.onAllNodesWithContentDescription(string(R.string.edit))[0].assertIsDisplayed()
    }

    @Test
    fun openedInEditMode_goingBackLeavesTheScreen() {
        setScreen(startEditing = true)

        pressBack()
        assertThat(systemBacks).isEqualTo(1)

        navigateUp().performClick()
        assertThat(backClicks).isEqualTo(1)
        pencil().assertDoesNotExist()
    }

    @Test
    fun noLabels_showsTheEmptyView() {
        setScreen(emptyList())

        composeTestRule.onNodeWithText(string(R.string.warning_labels)).assertIsDisplayed()
    }

    @Test
    fun addLabel_callsTheRepository_andEmitsTheSnackbar() {
        setScreen(startEditing = true)

        composeTestRule.onAllNodes(hasSetTextAction())[0].performTextInput("Gift")
        confirm().performClick()

        assertThat(expensesRepository.addedLabels).containsExactly("Gift" to null)
        composeTestRule.waitForIdle()
        assertThat(events).containsExactly(LabelsUiEvent.ShowSnackBar(FinanceCode.LABEL_ADD_SUCCESS.messageRes))
    }

    @Test
    fun deleteLabel_asksForConfirmation_thenDeletes_andEmitsTheUndoEvent() {
        setScreen(startEditing = true)

        composeTestRule.onAllNodesWithContentDescription(string(R.string.delete))[1].performClick()
        assertThat(expensesRepository.deletedLabels).isEmpty()
        composeTestRule.onNodeWithText(string(R.string.delete_permanently)).performClickAction()

        assertThat(expensesRepository.deletedLabels).containsExactly("travel")
        composeTestRule.waitForIdle()
        assertThat(events).containsExactly(LabelsUiEvent.LabelDeleted("travel", null, emptyList(), FinanceCode.LABEL_DELETE_SUCCESS.messageRes))
    }

    @Test
    fun editLabel_saves() {
        setScreen(startEditing = true)

        composeTestRule.onAllNodesWithContentDescription(string(R.string.edit))[0].performClick()
        val field = composeTestRule.onAllNodes(hasSetTextAction())[1]
        field.performTextClearance()
        field.performTextInput("meals")
        confirm().performClick()

        assertThat(expensesRepository.editedLabels).containsExactly("food" to "meals")
    }
}
