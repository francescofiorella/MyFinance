package com.frafio.myfinance.features.add

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.frafio.myfinance.R
import com.frafio.myfinance.core.data.enums.db.FinanceCode
import com.frafio.myfinance.core.data.enums.db.FirestoreEnums
import com.frafio.myfinance.core.data.repository.LoadingRepository
import com.frafio.myfinance.core.navigation.RootKey
import com.frafio.myfinance.core.navigation.rememberMyFinanceAppState
import com.frafio.myfinance.features.add.AddViewModel.Companion.REQUEST_EXPENSE_CODE
import com.frafio.myfinance.features.add.AddViewModel.Companion.REQUEST_INCOME_CODE
import com.frafio.myfinance.testing.data.testExpense
import com.frafio.myfinance.testing.data.testIncome
import com.frafio.myfinance.testing.repository.TestExpensesLocalRepository
import com.frafio.myfinance.testing.repository.TestExpensesRepository
import com.frafio.myfinance.testing.repository.TestIncomeRepository
import com.frafio.myfinance.testing.repository.TestUserPreferencesRepository
import com.frafio.myfinance.testing.util.MainDispatcherRule
import com.frafio.myfinance.testing.util.FakeKeyboard
import com.frafio.myfinance.testing.util.setThemedContent
import com.frafio.myfinance.testing.util.string
import androidx.compose.ui.unit.dp
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** The stateful Add/Edit screen: its own validation, then the ViewModel; navigation stays in the entry. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp")
class AddScreenTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val composeTestRule = createComposeRule()

    private val expensesRepository = TestExpensesRepository()
    private val incomeRepository = TestIncomeRepository()
    private val clock = Clock.fixed(Instant.parse("2024-06-01T12:00:00Z"), ZoneOffset.UTC)
    private val events = mutableListOf<AddUiEvent>()
    private var backClicks = 0

    private val addExpense = RootKey.AddEditTransaction(RootKey.RequestType.Add, REQUEST_EXPENSE_CODE)

    private fun setScreen(navKey: RootKey.AddEditTransaction = addExpense, keyboard: FakeKeyboard = FakeKeyboard()) {
        val viewModel = AddViewModel(
            expensesRepository, incomeRepository, LoadingRepository(), TestUserPreferencesRepository(),
            TestExpensesLocalRepository(), UnconfinedTestDispatcher(), clock, navKey,
        )
        composeTestRule.setThemedContent(inline = true) {
            LaunchedEffect(Unit) { viewModel.uiEvents.collect { events += it } }
            keyboard.Content {
                AddScreen(appState = rememberMyFinanceAppState(), viewModel = viewModel, onBackClick = { backClicks++ })
            }
        }
    }

    private fun typeNameAndAmount(name: String, amount: String) {
        composeTestRule.onNodeWithTag("add_name_field").performTextInput(name)
        composeTestRule.onNodeWithTag("add_amount_field").performTextInput(amount)
    }

    private fun pickCategory(nameRes: Int) {
        composeTestRule.onNodeWithText(string(nameRes)).performScrollTo().performClick()
    }

    private fun save() = composeTestRule.onNodeWithTag("add_save_button").performClick()

    @Test
    fun emptyForm_opensOnTheAmount() {
        setScreen()

        composeTestRule.onNodeWithTag("add_amount_field").assertIsFocused()
    }

    @Test
    fun save_withEmptyForm_showsAllThreeErrors() {
        setScreen()

        save()

        composeTestRule.onNodeWithText(string(FinanceCode.EMPTY_NAME.messageRes)).assertIsDisplayed()
        composeTestRule.onNodeWithText(string(FinanceCode.EMPTY_AMOUNT.messageRes)).assertIsDisplayed()
        composeTestRule.onNodeWithText(string(FinanceCode.EMPTY_CATEGORY.messageRes)).assertIsDisplayed()
        assertThat(expensesRepository.addedExpenses).isEmpty()
    }

    @Test
    fun save_withZeroAmount_showsWrongAmount() {
        setScreen()
        typeNameAndAmount("Pizza", "0")

        save()

        composeTestRule.onNodeWithText(string(FinanceCode.WRONG_AMOUNT.messageRes)).assertIsDisplayed()
    }

    @Test
    fun save_withTotalAsName_isRejected() {
        setScreen()
        typeNameAndAmount(FirestoreEnums.NAMES.TOTAL.value, "5")

        save()

        composeTestRule.onNodeWithText(string(FinanceCode.WRONG_NAME_TOTAL.messageRes)).assertIsDisplayed()
    }

    @Test
    fun save_withTheItalianTotalAsName_isRejectedInEnglishToo() {
        setScreen()
        typeNameAndAmount(FirestoreEnums.NAMES.TOTAL.valueIt, "5")

        save()

        composeTestRule.onNodeWithText(string(FinanceCode.WRONG_NAME_TOTAL.messageRes)).assertIsDisplayed()
    }

    @Test
    fun typing_clearsTheFieldError() {
        setScreen()
        save()
        composeTestRule.onNodeWithText(string(FinanceCode.EMPTY_NAME.messageRes)).assertIsDisplayed()

        composeTestRule.onNodeWithTag("add_name_field").performTextInput("P")

        composeTestRule.onNodeWithText(string(FinanceCode.EMPTY_NAME.messageRes)).assertDoesNotExist()
        composeTestRule.onNodeWithText(string(FinanceCode.EMPTY_AMOUNT.messageRes)).assertIsDisplayed()
    }

    @Test
    fun expense_valid_isAdded_andTheEntryNavigates() {
        setScreen()
        typeNameAndAmount("Pizza", "8.5")
        pickCategory(R.string.housing)
        pickCategory(R.string.dining)
        composeTestRule.onNodeWithText(string(R.string.housing)).assertIsNotSelected()
        composeTestRule.onNodeWithText(string(R.string.dining)).assertIsSelected()

        save()

        val added = expensesRepository.addedExpenses.single()
        assertThat(added.name).isEqualTo("Pizza")
        assertThat(added.price).isEqualTo(8.5)
        assertThat(added.category).isEqualTo(FirestoreEnums.CATEGORIES.DINING.value)
        composeTestRule.waitForIdle()
        assertThat(events.single()).isInstanceOf(AddUiEvent.Success::class.java)
        assertThat(backClicks).isEqualTo(0)
    }

    @Test
    fun amount_showsTheThousandsSeparator_andIsSavedWithoutIt() {
        setScreen()
        typeNameAndAmount("Car", "12500.5")
        pickCategory(R.string.transportation)

        composeTestRule.onNodeWithTag("add_amount_field").assert(hasText("12,500.5"))

        save()
        assertThat(expensesRepository.addedExpenses.single().price).isEqualTo(12500.5)
    }

    @Test
    fun typeToggle_toIncome_hidesTheCategory_andAddsAnIncome() {
        setScreen()
        typeNameAndAmount("Salary", "2500")

        composeTestRule.onNodeWithText(string(R.string.income)).performClick()

        composeTestRule.onNodeWithText(string(R.string.dining)).assertDoesNotExist()
        save()

        val added = incomeRepository.addedIncomes.single()
        assertThat(added.name).isEqualTo("Salary")
        assertThat(added.price).isEqualTo(2500.0)
        assertThat(expensesRepository.addedExpenses).isEmpty()
    }

    @Test
    fun duplicatedIncome_switchedToExpense_asksForTheCategory() {
        setScreen(RootKey.AddEditTransaction(RootKey.RequestType.Add, REQUEST_INCOME_CODE, testIncome()))
        composeTestRule.onNodeWithText(string(R.string.expense)).performClick()

        save()

        composeTestRule.onNodeWithText(string(FinanceCode.EMPTY_CATEGORY.messageRes)).assertIsDisplayed()
        assertThat(expensesRepository.addedExpenses).isEmpty()
    }

    @Test
    fun income_showsTheFirstLetterOfItsName() {
        setScreen(RootKey.AddEditTransaction(RootKey.RequestType.Add, REQUEST_INCOME_CODE))

        composeTestRule.onNodeWithTag("add_name_field").performTextInput("salary")
        composeTestRule.onNodeWithText("S").assertIsDisplayed()

        composeTestRule.onNodeWithTag("add_name_field").performTextClearance()
        composeTestRule.onNodeWithText("S").assertDoesNotExist()
    }

    @Test
    fun yesterday_isSelected_andSavesThatDate() {
        setScreen()
        typeNameAndAmount("Pizza", "8.5")
        pickCategory(R.string.dining)

        composeTestRule.onNodeWithText(string(R.string.yesterday)).performScrollTo().performClick().assertIsOn()
        composeTestRule.onNodeWithText(string(R.string.other_date)).assertIsOff()
        save()

        val added = expensesRepository.addedExpenses.single()
        assertThat(LocalDate.of(added.year, added.month, added.day)).isEqualTo(LocalDate.of(2024, 5, 31))
    }

    @Test
    fun editMode_isPrefilled_andSavesAnEdit() {
        val expense = testExpense(name = "Pizza", price = 8.5, date = LocalDate.of(2024, 5, 29), category = FirestoreEnums.CATEGORIES.DINING.value, id = "abc")
        setScreen(RootKey.AddEditTransaction(RootKey.RequestType.Edit, REQUEST_EXPENSE_CODE, expense, position = 0))

        composeTestRule.onNodeWithTag("add_name_field").assert(hasText("Pizza"))
        composeTestRule.onNodeWithTag("add_amount_field").assert(hasText("8.5")).assertIsNotFocused()
        composeTestRule.onNodeWithText("29 May 2024").assertIsOn()
        composeTestRule.onNodeWithText(string(R.string.today)).assertIsOff()
        composeTestRule.onNodeWithText(string(R.string.yesterday)).assertIsOff()
        composeTestRule.onNodeWithText(string(R.string.dining)).assertIsSelected()
        composeTestRule.onNodeWithText(string(R.string.expense)).assertIsDisplayed()
        composeTestRule.onNodeWithText(string(R.string.income)).assertDoesNotExist()

        composeTestRule.onNodeWithTag("add_amount_field").performTextClearance()
        composeTestRule.onNodeWithTag("add_amount_field").performTextInput("9")
        save()

        val edited = expensesRepository.editedExpenses.single()
        assertThat(edited.id).isEqualTo("abc")
        assertThat(edited.price).isEqualTo(9.0)
        assertThat(expensesRepository.addedExpenses).isEmpty()
    }

    @Test
    fun close_invokesOnBack() {
        setScreen()

        composeTestRule.onNodeWithTag("add_close_button").performClick()

        assertThat(backClicks).isEqualTo(1)
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun amountField_staysAboveTheKeyboard_onASmallPhone() {
        val keyboard = FakeKeyboard()
        setScreen(keyboard = keyboard)
        composeTestRule.onNodeWithTag("add_amount_field").performClick()

        keyboard.open()

        keyboard.assertAbove(composeTestRule, composeTestRule.onNodeWithTag("add_amount_field"))
    }

    @Test
    @Config(qualifiers = "w640dp-h360dp-land")
    fun amountField_staysAboveTheKeyboard_inLandscape() {
        val keyboard = FakeKeyboard(height = 200.dp)
        setScreen(keyboard = keyboard)
        composeTestRule.onNodeWithTag("add_amount_field").performClick()

        keyboard.open()

        keyboard.assertAbove(composeTestRule, composeTestRule.onNodeWithTag("add_amount_field"))
    }
}
