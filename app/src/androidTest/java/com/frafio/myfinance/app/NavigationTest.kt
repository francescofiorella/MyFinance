package com.frafio.myfinance.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.espresso.Espresso
import androidx.test.espresso.NoActivityResumedException
import com.frafio.myfinance.R
import com.frafio.myfinance.core.data.dao.ExpenseDao
import com.frafio.myfinance.core.data.repository.UserPreferencesRepository
import com.frafio.myfinance.testing.data.testExpense
import com.frafio.myfinance.testing.repository.TestUserRepository
import com.frafio.myfinance.testing.util.stringResource
import com.google.common.truth.Truth.assertThat
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import javax.inject.Inject

/**
 * Drives the real [MainActivity] over the Hilt test graph: fake remote repositories (the user is
 * logged in, sync completes at once), in-memory Room and DataStore.
 */
@HiltAndroidTest
class NavigationTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Inject
    lateinit var userRepository: TestUserRepository

    @Inject
    lateinit var expenseDao: ExpenseDao

    @Inject
    lateinit var userPreferencesRepository: UserPreferencesRepository

    private val appName by composeTestRule.stringResource(R.string.app_name)
    private val income by composeTestRule.stringResource(R.string.income)

    @Before
    fun setup() {
        hiltRule.inject()
        // The screens show an empty state without data; seed the in-memory database and preferences.
        runBlocking {
            expenseDao.upsert(testExpense())
            userPreferencesRepository.updateLabels(listOf("Dinner"), emptyMap())
        }
        // The splash screen holds the first frame until checkUser() completes.
        composeTestRule.waitUntilExactlyOneExists(hasTestTag("tab_dashboard"), timeoutMillis = 10_000)
    }

    @Test
    fun firstScreen_isDashboard() {
        composeTestRule.onNodeWithTag("tab_dashboard").assertIsSelected()
        composeTestRule.onNodeWithTag("dashboard_scroll").assertExists()
    }

    @Test
    fun expensesTab_showsTheList() {
        composeTestRule.onNodeWithTag("tab_expenses").performClick()

        composeTestRule.onNodeWithTag("tab_expenses").assertIsSelected()
        composeTestRule.onNodeWithTag("expenses_list").assertExists()
    }

    @Test
    fun budgetTab_showsTheList() {
        composeTestRule.onNodeWithTag("tab_budget").performClick()

        composeTestRule.onNodeWithTag("tab_budget").assertIsSelected()
        composeTestRule.onNodeWithTag("budget_list").assertExists()
    }

    @Test
    fun profileTab_showsTheProfile() {
        composeTestRule.onNodeWithTag("tab_profile").performClick()

        composeTestRule.onNodeWithTag("tab_profile").assertIsSelected()
        composeTestRule.onNodeWithTag("profile_scroll").assertExists()
    }

    @Test
    fun topLevelDestinations_showTheAppName() {
        listOf("tab_dashboard", "tab_expenses", "tab_budget", "tab_profile").forEach { tab ->
            composeTestRule.onNodeWithTag(tab).performClick()
            composeTestRule.onAllNodesWithText(appName).onFirst().assertExists()
        }
    }

    @Test
    fun expensesTab_showsSearchAndFilter() {
        composeTestRule.onNodeWithTag("tab_expenses").performClick()

        composeTestRule.onNodeWithTag("search_field").assertIsDisplayed()
        composeTestRule.onNodeWithTag("search_filter_button").performClick()
        composeTestRule.onNodeWithTag("filter_category").assertIsDisplayed()
    }

    @Test
    fun backFromAnyTab_returnsToDashboard() {
        composeTestRule.onNodeWithTag("tab_budget").performClick()
        composeTestRule.onNodeWithTag("tab_budget").assertIsSelected()

        Espresso.pressBack()

        composeTestRule.onNodeWithTag("tab_dashboard").assertIsSelected()
    }

    @Test(expected = NoActivityResumedException::class)
    fun dashboard_back_quitsApp() {
        composeTestRule.onNodeWithTag("tab_expenses").performClick()
        composeTestRule.onNodeWithTag("tab_dashboard").performClick()

        Espresso.pressBack()
    }

    @Test
    fun addFab_opensAddScreen_andCloseReturnsToTheTab() {
        composeTestRule.onNodeWithTag("add_fab").performClick()
        composeTestRule.onNodeWithTag("add_name_field").assertIsDisplayed()

        composeTestRule.onNodeWithTag("add_close_button").performClick()

        composeTestRule.onNodeWithTag("tab_dashboard").assertIsSelected()
        composeTestRule.onNodeWithTag("add_name_field").assertDoesNotExist()
    }

    @Test
    fun addFab_inTheBudget_opensANewIncome_andCloseReturnsToTheBudget() {
        composeTestRule.onNodeWithTag("tab_budget").performClick()
        composeTestRule.onNodeWithTag("add_fab").performClick()
        composeTestRule.onNodeWithTag("add_type_button").assertTextContains(income)

        composeTestRule.onNodeWithTag("add_close_button").performClick()

        composeTestRule.onNodeWithTag("tab_budget").assertIsSelected()
    }

    @Test
    fun profile_manageLabels_opensLabelsInEditMode_andBackReturns() {
        assertProfileSubScreen(entry = "profile_manage_labels", content = "label_edit")
    }

    @Test
    fun profile_manageCategories_opensManageCategories_andBackReturns() {
        assertProfileSubScreen(entry = "profile_manage_categories", content = "manage_categories_list")
    }

    @Test
    fun profile_credits_opensCredits_andBackReturns() {
        assertProfileSubScreen(entry = "profile_credits", content = "credits_list")
    }

    @Test
    fun credits_openSourceLicenses_opensTheLicenses_andBackReturnsToCredits() {
        composeTestRule.onNodeWithTag("tab_profile").performClick()
        composeTestRule.onNodeWithTag("profile_scroll").performScrollToNode(hasTestTag("profile_credits"))
        composeTestRule.onNodeWithTag("profile_credits").performClick()
        composeTestRule.onNodeWithTag("credits_list").performScrollToNode(hasTestTag("credits_open_source_licenses"))
        composeTestRule.onNodeWithTag("credits_open_source_licenses").performClick()
        composeTestRule.onNodeWithTag("open_source_licenses_list").assertExists()

        Espresso.pressBack()

        composeTestRule.onNodeWithTag("open_source_licenses_list").assertDoesNotExist()
        composeTestRule.onNodeWithTag("credits_list").assertExists()
    }

    @Test
    fun expenses_labels_opensLabels_andBackReturns() {
        assertExpensesSubScreen(entry = "expenses_labels", content = "labels_list")
    }

    @Test
    fun labels_manage_startsEditing_andBackStopsIt_thenReturns() {
        composeTestRule.onNodeWithTag("tab_expenses").performClick()
        composeTestRule.onNodeWithTag("expenses_labels").performClick()
        composeTestRule.onNodeWithTag("labels_manage").performClick()
        composeTestRule.onNodeWithTag("label_edit").assertExists()

        Espresso.pressBack()

        composeTestRule.onNodeWithTag("label_edit").assertDoesNotExist()
        composeTestRule.onNodeWithTag("labels_list").assertExists()

        Espresso.pressBack()

        composeTestRule.onNodeWithTag("labels_list").assertDoesNotExist()
        composeTestRule.onNodeWithTag("expenses_list").assertExists()
    }

    @Test
    fun categories_manage_opensManageCategories_andBackReturnsToCategories() {
        composeTestRule.onNodeWithTag("tab_expenses").performClick()
        composeTestRule.onNodeWithTag("expenses_categories").performClick()
        composeTestRule.onNodeWithTag("categories_manage").performClick()
        composeTestRule.onNodeWithTag("manage_categories_list").assertExists()

        Espresso.pressBack()

        composeTestRule.onNodeWithTag("manage_categories_list").assertDoesNotExist()
        composeTestRule.onNodeWithTag("categories_scroll").assertExists()
    }

    @Test
    fun labels_row_opensItsDetail_andBackReturnsToLabels() {
        runBlocking { expenseDao.upsert(testExpense(name = "Pasta", labels = listOf("Dinner"))) }
        composeTestRule.onNodeWithTag("tab_expenses").performClick()
        composeTestRule.onNodeWithTag("expenses_labels").performClick()
        composeTestRule.onNodeWithTag("label_item").performClick()
        composeTestRule.onNodeWithTag("label_detail_scroll").assertExists()

        Espresso.pressBack()

        composeTestRule.onNodeWithTag("label_detail_scroll").assertDoesNotExist()
        composeTestRule.onNodeWithTag("labels_list").assertExists()
    }

    @Test
    fun categoryDetail_labelRow_opensTheLabelDetail_andBackReturns() {
        // Today, so the Categories screen's current month shows it.
        runBlocking { expenseDao.upsert(testExpense(name = "Pasta", date = LocalDate.now(), labels = listOf("Dinner"))) }
        composeTestRule.onNodeWithTag("tab_expenses").performClick()
        composeTestRule.onNodeWithTag("expenses_categories").performClick()
        composeTestRule.onAllNodesWithTag("category_item").onFirst().performClick()
        composeTestRule.onNodeWithTag("category_detail_scroll").performScrollToNode(hasTestTag("category_label_item"))
        composeTestRule.onNodeWithTag("category_label_item").performClick()
        composeTestRule.onNodeWithTag("label_detail_scroll").assertExists()

        Espresso.pressBack()

        composeTestRule.onNodeWithTag("label_detail_scroll").assertDoesNotExist()
        composeTestRule.onNodeWithTag("category_detail_scroll").assertExists()
    }

    @Test
    fun labelDetail_seeAllExpenses_closesLabels_andOpensTheExpensesTab() {
        runBlocking { expenseDao.upsert(testExpense(name = "Pasta", labels = listOf("Dinner"))) }
        composeTestRule.onNodeWithTag("tab_expenses").performClick()
        composeTestRule.onNodeWithTag("expenses_labels").performClick()
        composeTestRule.onNodeWithTag("label_item").performClick()
        composeTestRule.onNodeWithTag("label_detail_scroll").performScrollToNode(hasTestTag("label_see_all"))
        composeTestRule.onNodeWithTag("label_see_all").performClick()

        composeTestRule.onNodeWithTag("label_detail_scroll").assertDoesNotExist()
        composeTestRule.onNodeWithTag("labels_list").assertDoesNotExist()
        composeTestRule.onNodeWithTag("tab_expenses").assertIsSelected()
        composeTestRule.onNodeWithTag("expenses_list").assertExists()
    }

    @Test
    fun expenses_categories_opensCategories_andBackReturns() {
        assertExpensesSubScreen(entry = "expenses_categories", content = "categories_scroll")
    }

    @Test
    fun profile_changePassword_opensChangePassword_andBackReturns() {
        composeTestRule.onNodeWithTag("tab_profile").performClick()
        composeTestRule.onNodeWithTag("profile_edit_profile").performClick()
        composeTestRule.onNodeWithTag("profile_scroll").performScrollToNode(hasTestTag("profile_change_password"))
        composeTestRule.onNodeWithTag("profile_change_password").performClick()
        composeTestRule.onNodeWithTag("change_password_scroll").assertExists()

        Espresso.pressBack()

        composeTestRule.onNodeWithTag("change_password_scroll").assertDoesNotExist()
        composeTestRule.onNodeWithTag("tab_profile").assertIsSelected()
    }

    @Test
    fun profile_logout_returnsToAuth() {
        composeTestRule.onNodeWithTag("tab_profile").performClick()

        composeTestRule.onNodeWithTag("home_top_bar_action").performClick()

        composeTestRule.onNodeWithTag("login_button").assertExists()
        composeTestRule.onNodeWithTag("tab_dashboard").assertDoesNotExist()
        assertThat(userRepository.logoutCount).isEqualTo(1)
    }

    private fun assertProfileSubScreen(entry: String, content: String) {
        composeTestRule.onNodeWithTag("tab_profile").performClick()
        composeTestRule.onNodeWithTag("profile_scroll").performScrollToNode(hasTestTag(entry))
        composeTestRule.onNodeWithTag(entry).performClick()
        composeTestRule.onNodeWithTag(content).assertExists()

        Espresso.pressBack()

        composeTestRule.onNodeWithTag(content).assertDoesNotExist()
        composeTestRule.onNodeWithTag("profile_scroll").assertExists()
        composeTestRule.onNodeWithTag("tab_profile").assertIsSelected()
    }

    private fun assertExpensesSubScreen(entry: String, content: String) {
        composeTestRule.onNodeWithTag("tab_expenses").performClick()
        composeTestRule.onNodeWithTag(entry).performClick()
        composeTestRule.onNodeWithTag(content).assertExists()

        Espresso.pressBack()

        composeTestRule.onNodeWithTag(content).assertDoesNotExist()
        composeTestRule.onNodeWithTag("expenses_list").assertExists()
        composeTestRule.onNodeWithTag("tab_expenses").assertIsSelected()
    }
}
