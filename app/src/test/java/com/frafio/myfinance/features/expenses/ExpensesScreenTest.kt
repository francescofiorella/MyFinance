package com.frafio.myfinance.features.expenses

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import com.frafio.myfinance.R
import com.frafio.myfinance.core.components.SCROLL_TARGET_TIMEOUT_MS
import com.frafio.myfinance.core.components.ScrollRequest
import com.frafio.myfinance.core.data.enums.db.FirestoreEnums.CATEGORIES
import com.frafio.myfinance.core.data.model.Expense
import com.frafio.myfinance.core.data.model.ExpenseCategories
import com.frafio.myfinance.core.data.repository.LoadingRepository
import com.frafio.myfinance.core.data.repository.PendingExpensesFilter
import com.frafio.myfinance.core.utils.activeCurrencyCode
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
class ExpensesScreenTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val composeTestRule = createComposeRule()

    private val expensesRepository = TestExpensesRepository()
    private val expensesLocalRepository = TestExpensesLocalRepository()
    private val userPreferencesRepository = TestUserPreferencesRepository()
    private val loadingRepository = LoadingRepository()
    private lateinit var viewModel: ExpensesViewModel

    private val events = mutableListOf<ExpensesUiEvent>()
    private val edited = mutableListOf<Pair<Expense, Int>>()
    private val duplicated = mutableListOf<Expense>()
    private val navigation = mutableListOf<String>()

    // Totals are computed against the real today; the fixtures stay relative to it.
    private val today: LocalDate = LocalDate.now()
    private val pizza = testExpense(name = "Pizza", price = 8.5, date = today, category = CATEGORIES.DINING.value, id = "pizza")
    private val bus = testExpense(name = "Bus", price = 1.5, date = today.minusDays(1), category = CATEGORIES.TRANSPORTATION.value, id = "bus")

    @Before
    fun setup() {
        activeCurrencyCode = "EUR"
        userPreferencesRepository.setLabels(listOf("Dinner"))
        viewModel = ExpensesViewModel(expensesRepository, expensesLocalRepository, userPreferencesRepository, loadingRepository, PendingExpensesFilter(), UnconfinedTestDispatcher())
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
                    ExpensesScreen(
                        viewModel = viewModel,
                        onEditExpense = { expense, index -> edited += expense to index },
                        onDuplicateExpense = { duplicated += it },
                        onCategoriesClick = { navigation += "categories" },
                        onLabelsClick = { navigation += "labels" },
                        getDateLabel = { _, _ -> "range" },
                    )
                }
            }
        }
    }

    private fun populated() {
        loadingRepository.stopFirstSync()
        expensesLocalRepository.sendExpenses(pizza, bus)
        setScreen()
    }

    private fun longPress(name: String) = composeTestRule.onNodeWithText(name).performTouchInput { longClick() }

    @Test
    fun firstSync_showsLoading() {
        setScreen()

        composeTestRule.onNodeWithTag("expenses_list").assertDoesNotExist()
        composeTestRule.onNodeWithText(string(R.string.warning_home)).assertDoesNotExist()
    }

    @Test
    fun noExpenses_showsTheEmptyView() {
        loadingRepository.stopFirstSync()
        expensesLocalRepository.sendExpenses(emptyList())
        setScreen()

        composeTestRule.onNodeWithText(string(R.string.warning_home)).assertIsDisplayed()
        composeTestRule.onNodeWithTag("search_field").assertDoesNotExist()
    }

    @Test
    fun withExpenses_showsSearchAndTheList() {
        populated()

        composeTestRule.onNodeWithTag("search_field").assertIsDisplayed()
        composeTestRule.onNodeWithTag("expenses_list").assertIsDisplayed()
        composeTestRule.onNodeWithText("Pizza").assertIsDisplayed()
        composeTestRule.onNodeWithText("Bus").assertIsDisplayed()
        composeTestRule.onAllNodesWithTag("expense_item").assertCountEquals(2)
    }

    @Test
    fun deletingTheOnlyExpenseOfADay_removesTheDay_andRestoringItBringsItBack() {
        populated()
        val busTotal = "€ 1.50"
        composeTestRule.onAllNodesWithText(busTotal).assertCountEquals(2)

        expensesLocalRepository.sendExpenses(pizza)
        composeTestRule.onNodeWithText("Bus").assertDoesNotExist()
        composeTestRule.onAllNodesWithText(busTotal).assertCountEquals(0)
        composeTestRule.onNodeWithText("Pizza").assertIsDisplayed()

        expensesLocalRepository.sendExpenses(pizza, bus)
        composeTestRule.onNodeWithText("Bus").assertIsDisplayed()
        composeTestRule.onAllNodesWithText(busTotal).assertCountEquals(2)
    }

    @Test
    fun clearingASearch_thatReplacedTheList_bringsEveryRowBack() {
        loadingRepository.stopFirstSync()
        val others = (1..4).map { testExpense(name = "Other $it", price = it.toDouble(), date = today, id = "other$it") }
        expensesLocalRepository.sendExpenses(listOf(pizza, bus) + others)
        setScreen()

        composeTestRule.onNodeWithTag("search_field").performTextInput("Piz")
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithTag("expense_item").assertCountEquals(1)
        composeTestRule.onNodeWithTag("search_field").performTextClearance()
        composeTestRule.waitForIdle()

        composeTestRule.onAllNodesWithTag("expense_item").assertCountEquals(6)
    }

    @Test
    fun search_filtersTheList() {
        populated()

        composeTestRule.onNodeWithTag("search_field").performTextInput("Piz")
        // The query reaches the ViewModel through snapshotFlow, after the snapshot apply runs.
        composeTestRule.waitForIdle()

        assertThat(expensesLocalRepository.filterCalls.last().name).isEqualTo("Piz")
        composeTestRule.onNodeWithText("Pizza").assertIsDisplayed()
        composeTestRule.onNodeWithText("Bus").assertDoesNotExist()
    }

    @Test
    fun scrollToADay_thatArrivesAfterTheRequest_endsOnIt() {
        val rows = manyExpenses()
        composeTestRule.onNodeWithText("Row 1").assertIsDisplayed()

        val added = testExpense(name = "Added", price = 5.0, date = today.minusDays(100), id = "added")
        viewModel.scrollTo(ScrollRequest("total_${added.getTotalId()}"))
        composeTestRule.waitForIdle()
        expensesLocalRepository.sendExpenses(rows + added)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Added").assertIsDisplayed()
    }

    @Test
    fun scrollToADay_thatNeverArrives_endsAtTheTop() {
        manyExpenses()
        composeTestRule.onNodeWithTag("expenses_list").performScrollToNode(hasText("Row 30"))

        viewModel.scrollTo(ScrollRequest("total_1_1_1990"))
        composeTestRule.mainClock.advanceTimeBy(SCROLL_TARGET_TIMEOUT_MS + 100)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Row 1").assertIsDisplayed()
    }

    @Test
    fun scrollToAnExpense_movedToALongDay_waitsForIt_andPutsItOnTop() {
        val rows = (1..40).map { testExpense(name = "Row $it", price = 100.0 - it, date = today, id = "row$it") }
        val old = testExpense(name = "Moved", price = 70.5, date = today.minusDays(1), id = "moved")
        loadingRepository.stopFirstSync()
        expensesLocalRepository.sendExpenses(rows + old)
        setScreen()

        val moved = old.copy(year = today.year, month = today.monthValue, day = today.dayOfMonth)
        viewModel.scrollTo(ScrollRequest("total_${moved.getTotalId()}", moved.id))
        composeTestRule.waitForIdle()
        expensesLocalRepository.sendExpenses(rows.take(29) + moved + rows.drop(29))
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Moved").assertIsDisplayed()
        composeTestRule.onNodeWithText("Row 29").assertIsNotDisplayed()
    }

    @Test
    fun comingBack_afterAScroll_keepsThePosition() {
        val rows = manyExpenses()
        viewModel.scrollTo(ScrollRequest("total_${rows[9].getTotalId()}"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Row 10").assertIsDisplayed()
        composeTestRule.onNodeWithTag("expenses_list").performScrollToNode(hasText("Row 30"))

        isShown = false
        composeTestRule.waitForIdle()
        isShown = true
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Row 30").assertIsDisplayed()
    }

    @Test
    fun withFutureExpenses_opensOnToday_onlyTheFirstTime() {
        val future = (20 downTo 1).map { testExpense(name = "Future $it", price = 1.0, date = today.plusDays(it.toLong()), id = "future$it") }
        val past = (1..20).map { testExpense(name = "Past $it", price = 1.0, date = today.minusDays(it.toLong()), id = "past$it") }
        loadingRepository.stopFirstSync()
        expensesLocalRepository.sendExpenses(future + pizza + past)
        setScreen()

        composeTestRule.onNodeWithText("Pizza").assertIsDisplayed()
        composeTestRule.onNodeWithText("Future 1").assertIsNotDisplayed()
        composeTestRule.onNodeWithTag("expenses_list").performScrollToNode(hasText("Future 20"))

        isShown = false
        composeTestRule.waitForIdle()
        isShown = true
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Future 20").assertIsDisplayed()
    }

    private fun manyExpenses(): List<Expense> {
        val rows = (1..40).map { testExpense(name = "Row $it", price = 1.0, date = today.minusDays(it.toLong()), id = "row$it") }
        loadingRepository.stopFirstSync()
        expensesLocalRepository.sendExpenses(rows)
        setScreen()
        return rows
    }

    @Test
    fun manageButtons_invokeTheirCallbacks() {
        populated()

        composeTestRule.onNodeWithTag("expenses_categories").performClick()
        composeTestRule.onNodeWithTag("expenses_labels").performClick()

        assertThat(navigation).containsExactly("categories", "labels").inOrder()
    }

    @Test
    fun focusingSearch_hidesTheManageButtons_andBackArrowRestoresThem() {
        populated()

        composeTestRule.onNodeWithTag("search_field").performClick()

        composeTestRule.onNodeWithTag("expenses_categories").assertDoesNotExist()
        composeTestRule.onNodeWithTag("expenses_labels").assertDoesNotExist()

        composeTestRule.onNodeWithTag("search_back_button").performClick()

        composeTestRule.onNodeWithTag("expenses_categories").assertIsDisplayed()
        composeTestRule.onNodeWithTag("expenses_labels").assertIsDisplayed()
    }

    @Test
    fun filterByCategory_showsTheChip_andRemovingItClears() {
        populated()

        composeTestRule.onNodeWithTag("search_filter_button").performClick()
        composeTestRule.onNodeWithTag("filter_category").performClickAction()
        // Groceries: no row carries that category name, so the grid item is the only match.
        composeTestRule.onNodeWithText(string(R.string.groceries)).performClickAction()

        assertThat(viewModel.selectedCategories.value).containsExactly(CATEGORIES.GROCERIES.value)
        assertThat(expensesLocalRepository.filterCalls.last().categories).containsExactly(CATEGORIES.GROCERIES.value)
        composeTestRule.onNodeWithText("Bus").assertDoesNotExist()
        composeTestRule.onNodeWithText("Pizza").assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription(string(R.string.remove_item, string(R.string.groceries))).performClick()

        assertThat(viewModel.selectedCategories.value).isEmpty()
        composeTestRule.onNodeWithText("Bus").assertIsDisplayed()
    }

    @Test
    fun longPress_edit_forwardsTheExpenseAndItsListIndex() {
        populated()

        longPress("Pizza")
        composeTestRule.onNodeWithTag("transaction_edit").performClickAction()

        // The index is the position in the list with its total rows, which the ViewModel exposes.
        assertThat(edited).containsExactly(pizza to viewModel.expenses.value.indexOf(pizza))
    }

    @Test
    fun longPress_duplicate_forwardsTheExpense() {
        populated()

        longPress("Bus")
        composeTestRule.onNodeWithTag("transaction_duplicate").performClickAction()

        assertThat(duplicated).containsExactly(bus)
    }

    @Test
    fun longPress_delete_asksForConfirmation_thenDeletes() {
        populated()

        longPress("Pizza")
        composeTestRule.onNodeWithTag("transaction_delete").performClickAction()
        assertThat(expensesRepository.deletedExpenses).isEmpty()
        composeTestRule.onNodeWithText(string(R.string.delete_permanently)).performClickAction()

        assertThat(expensesRepository.deletedExpenses).containsExactly(pizza)
        composeTestRule.waitForIdle()
        assertThat(events).containsExactly(ExpensesUiEvent.ExpenseDeleted(pizza))
    }

    @Test
    fun categoryIcon_opensTheCategorySheet_andUpdatesTheExpense() {
        populated()

        // The category icon is the clickable nested inside the row.
        composeTestRule.onAllNodes(hasClickAction() and hasAnyAncestor(hasTestTag("expense_item")))[0].performClick()
        composeTestRule.onNodeWithText(string(ExpenseCategories.get(CATEGORIES.GROCERIES.value).nameRes)).performClickAction()

        assertThat(expensesRepository.editedExpenses.single().category).isEqualTo(CATEGORIES.GROCERIES.value)
    }
}
