package com.frafio.myfinance.features.budget

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import com.frafio.myfinance.R
import com.frafio.myfinance.core.components.SCROLL_TARGET_TIMEOUT_MS
import com.frafio.myfinance.core.components.ScrollRequest
import com.frafio.myfinance.core.data.model.Income
import com.frafio.myfinance.core.data.repository.LoadingRepository
import com.frafio.myfinance.core.utils.activeCurrencyCode
import com.frafio.myfinance.testing.data.testIncome
import com.frafio.myfinance.testing.repository.TestExpensesRepository
import com.frafio.myfinance.testing.repository.TestIncomeRepository
import com.frafio.myfinance.testing.repository.TestIncomesLocalRepository
import com.frafio.myfinance.testing.repository.TestUserPreferencesRepository
import com.frafio.myfinance.testing.util.MainDispatcherRule
import com.frafio.myfinance.testing.util.performClickAction
import com.frafio.myfinance.testing.util.setThemedContent
import com.frafio.myfinance.testing.util.string
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp")
class BudgetScreenTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val composeTestRule = createComposeRule()

    private val expensesRepository = TestExpensesRepository()
    private val incomeRepository = TestIncomeRepository()
    private val incomesLocalRepository = TestIncomesLocalRepository()
    private val userPreferencesRepository = TestUserPreferencesRepository()
    private val loadingRepository = LoadingRepository()
    private lateinit var viewModel: BudgetViewModel

    private val events = mutableListOf<BudgetUiEvent>()

    // Totals are computed against the real year, so the fixture stays in it.
    private val salary = testIncome(name = "Salary", price = 2500.0, date = LocalDate.now().withDayOfMonth(1), id = "salary")

    @Before
    fun setup() {
        activeCurrencyCode = "EUR"
        userPreferencesRepository.setMonthlyBudget(100.0)
        viewModel = BudgetViewModel(expensesRepository, incomeRepository, incomesLocalRepository, userPreferencesRepository, loadingRepository, UnconfinedTestDispatcher())
    }

    @After
    fun teardown() {
        activeCurrencyCode = "EUR"
    }

    private var isShown by mutableStateOf(true)

    private fun setScreen() {
        composeTestRule.setThemedContent(inline = true) {
            LaunchedEffect(Unit) { viewModel.uiEvents.collect { events += it } }
            // Like the navigation, which saves the state of the screens left behind.
            val stateHolder = rememberSaveableStateHolder()
            if (isShown) {
                stateHolder.SaveableStateProvider("screen") {
                    BudgetScreen(viewModel = viewModel, onEditIncome = { _, _ -> }, onDuplicateIncome = {})
                }
            }
        }
    }

    private fun populated() {
        loadingRepository.stopFirstSync()
        incomesLocalRepository.sendIncomes(salary)
        setScreen()
    }

    @Test
    fun firstSync_showsLoading() {
        setScreen()

        composeTestRule.onNodeWithTag("budget_list").assertDoesNotExist()
    }

    @Test
    fun noIncomes_showsTheEmptyView_insideTheList() {
        loadingRepository.stopFirstSync()
        incomesLocalRepository.sendIncomes(emptyList())
        setScreen()

        composeTestRule.onNodeWithTag("budget_list").assertIsDisplayed()
        composeTestRule.onNodeWithText(string(R.string.warning_budget)).assertIsDisplayed()
    }

    @Test
    fun withIncomes_showsBudgetAndRows() {
        populated()

        composeTestRule.onNodeWithText("€ 100.00").assertIsDisplayed()
        composeTestRule.onNodeWithText(string(R.string.annual_budget), substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Salary").assertIsDisplayed()
        composeTestRule.onNodeWithText(string(R.string.warning_budget)).assertDoesNotExist()
    }

    @Test
    fun theFirstIncome_replacesTheEmptyView_andDeletingItBringsItBack() {
        loadingRepository.stopFirstSync()
        incomesLocalRepository.sendIncomes(emptyList())
        setScreen()

        incomesLocalRepository.sendIncomes(salary)
        composeTestRule.onNodeWithText("Salary").assertIsDisplayed()
        composeTestRule.onNodeWithText(string(R.string.warning_budget)).assertDoesNotExist()

        incomesLocalRepository.sendIncomes(emptyList())
        composeTestRule.onNodeWithText("Salary").assertDoesNotExist()
        composeTestRule.onNodeWithText(string(R.string.warning_budget)).assertIsDisplayed()
    }

    @Test
    fun deletingAnIncome_keepsTheOthers_andRestoringItBringsItBack() {
        val bonus = testIncome(name = "Bonus", price = 300.0, date = LocalDate.now().withDayOfMonth(1), id = "bonus")
        loadingRepository.stopFirstSync()
        incomesLocalRepository.sendIncomes(salary, bonus)
        setScreen()

        incomesLocalRepository.sendIncomes(salary)
        composeTestRule.onNodeWithText("Bonus").assertDoesNotExist()
        composeTestRule.onNodeWithText("Salary").assertIsDisplayed()

        incomesLocalRepository.sendIncomes(salary, bonus)
        composeTestRule.onNodeWithText("Bonus").assertIsDisplayed()
        composeTestRule.onNodeWithText("Salary").assertIsDisplayed()
    }

    @Test
    fun scrollToAYear_thatArrivesAfterTheRequest_endsOnIt() {
        val rows = manyIncomes()
        composeTestRule.onNodeWithText("Row 1").assertIsDisplayed()

        val added = testIncome(name = "Added", price = 5.0, date = LocalDate.now().minusYears(100), id = "added")
        viewModel.scrollTo(ScrollRequest("total_${added.year}"))
        composeTestRule.waitForIdle()
        incomesLocalRepository.sendIncomes(rows + added)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Added").assertIsDisplayed()
    }

    @Test
    fun scrollToAYear_thatNeverArrives_endsAtTheTop() {
        manyIncomes()
        composeTestRule.onNodeWithTag("budget_list").performScrollToNode(hasText("Row 30"))

        viewModel.scrollTo(ScrollRequest("total_1900"))
        composeTestRule.mainClock.advanceTimeBy(SCROLL_TARGET_TIMEOUT_MS + 100)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("€ 100.00").assertIsDisplayed()
    }

    @Test
    fun scrollToAnIncome_inALongYear_putsItOnTop() {
        val date = LocalDate.now()
        val rows = (1..40).map { testIncome(name = "Row $it", price = 100.0 - it, date = date, id = "row$it") }
        loadingRepository.stopFirstSync()
        incomesLocalRepository.sendIncomes(rows)
        setScreen()

        viewModel.scrollTo(ScrollRequest("total_${date.year}", "row30"))
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Row 30").assertIsDisplayed()
        composeTestRule.onNodeWithText("Row 29").assertIsNotDisplayed()
    }

    @Test
    fun comingBack_afterAScroll_keepsThePosition() {
        val rows = manyIncomes()
        viewModel.scrollTo(ScrollRequest("total_${rows[9].year}"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Row 10").assertIsDisplayed()
        composeTestRule.onNodeWithTag("budget_list").performScrollToNode(hasText("Row 30"))

        isShown = false
        composeTestRule.waitForIdle()
        isShown = true
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Row 30").assertIsDisplayed()
    }

    private fun manyIncomes(): List<Income> {
        val rows = (1..40).map { testIncome(name = "Row $it", price = 1.0, date = LocalDate.now().minusYears(it.toLong()), id = "row$it") }
        loadingRepository.stopFirstSync()
        incomesLocalRepository.sendIncomes(rows)
        setScreen()
        return rows
    }

    @Test
    fun editBudget_opensTheSheet_andSavesTheNewValue() {
        populated()

        // The edit button is the first plain clickable in the overview; delete is the second.
        composeTestRule.onAllNodes(hasClickAction() and !isToggleable())[0].performClick()
        val field = composeTestRule.onNodeWithText(string(R.string.enter_your_budget))
        field.performTextClearance()
        field.performTextInput("250")
        composeTestRule.onNodeWithContentDescription(string(R.string.confirm)).performClickAction()

        assertThat(expensesRepository.budgetCalls).containsExactly(250.0)
        composeTestRule.waitForIdle()
        assertThat(events).containsExactly(BudgetUiEvent.BudgetUpdated(100.0))
    }

    @Test
    fun longPressIncome_hasNoLabelsItem_andDeleteAsksForConfirmation() {
        populated()

        composeTestRule.onNodeWithText("Salary").performTouchInput { longClick() }
        composeTestRule.onNodeWithTag("transaction_labels").assertDoesNotExist()
        composeTestRule.onNodeWithTag("transaction_delete").performClickAction()
        assertThat(incomeRepository.deletedIncomes).isEmpty()
        composeTestRule.onNodeWithText(string(R.string.delete_permanently)).performClickAction()

        assertThat(incomeRepository.deletedIncomes).containsExactly(salary)
        composeTestRule.waitForIdle()
        assertThat(events).containsExactly(BudgetUiEvent.IncomeDeleted(salary))
    }
}
