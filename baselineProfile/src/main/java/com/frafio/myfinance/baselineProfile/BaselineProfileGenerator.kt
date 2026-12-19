package com.frafio.myfinance.baselineProfile

import android.content.Intent
import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.UiDevice
import org.junit.FixMethodOrder
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.MethodSorters
import java.time.YearMonth
import java.time.temporal.ChronoUnit

// The test account's data: in this month the category below, Entertainment, has an expense repeated twice, so its
// detail lists a most frequent one. The Categories screen steps back to the month and opens that category.
private val TEST_DATA_MONTH: YearMonth = YearMonth.of(2026, 9)
private const val TEST_DATA_CATEGORY_ID = 3
private const val STEP_MS = 10_000L

/**
 * Generates the Baseline Profile. See README.md for the command, what to expect on screen, and
 * the benchmark numbers behind the choices here.
 *
 * Test order is load-bearing: [journeysSignedIn] is the only test that signs in, and the two
 * `startup*` tests depend on the session it leaves behind. `NAME_ASCENDING` gives that order;
 * keep the names sorting that way.
 *
 * Every journey is read-only. Nothing is ever saved, and the transaction sheet's delete,
 * duplicate and label entries are never tapped - those write to Firestore.
 */
@RunWith(AndroidJUnit4::class)
@LargeTest
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class BaselineProfileGenerator {

    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun journeysSignedIn() {
        rule.collect(
            packageName = PACKAGE_NAME,
            includeInStartupProfile = false,
            maxIterations = if (RunOptions.isQuick) 1 else 6,
            stableIterations = if (RunOptions.isQuick) 1 else 3
        ) {
            pressHome()
            startActivityAndWait()
            device.waitForAny(20_000, "email_field", "tab_dashboard")

            signUpFormToggle()
            signIn()

            if (RunOptions.runs("expenses")) expensesJourney()
            if (RunOptions.runs("labels")) labelsJourney()
            if (RunOptions.runs("budget")) budgetJourney()
            if (RunOptions.runs("profile")) profileJourney()
            if (RunOptions.runs("add")) addTransactionJourney()
        }
    }

    @Test
    fun startupCold() {
        rule.collect(
            packageName = PACKAGE_NAME,
            includeInStartupProfile = true
        ) {
            pressHome()
            startActivityAndWait()
            device.waitForAny(20_000, "tab_dashboard", "email_field")
        }
    }

    @Test
    fun startupFromShortcut() {
        rule.collect(
            packageName = PACKAGE_NAME,
            includeInStartupProfile = true
        ) {
            pressHome()
            launchShortcut("com.frafio.myfinance.ADD_EXPENSE")

            killProcess()
            pressHome()
            launchShortcut("com.frafio.myfinance.ADD_INCOME")
        }
    }

    private fun MacrobenchmarkScope.signUpFormToggle() {
        if (device.hasObject(res("tab_dashboard"))) return
        if (!device.tap("auth_toggle_mode")) {
            log("Auth screen not shown, skipping the sign-up form.")
            return
        }
        log("Toggling the sign-up form.")
        device.tap("auth_toggle_mode")
    }

    private fun MacrobenchmarkScope.expensesJourney() {
        log("Expenses.")
        if (!device.openTab("tab_expenses", "expenses_list")) return

        if (device.withObject("expenses_list", 5_000) {
                it.setGestureMargin(device.displayWidth / 10)
                it.fling(Direction.DOWN)
            }
        ) {
            device.settle()
            device.withObject("expenses_list", 5_000) { it.fling(Direction.UP) }
            device.settle()
        }

        // Before searching: the expanded search bar hides the categories button.
        categoriesJourney()

        // Focusing the field expands the bar over the manage buttons.
        if (device.withObject("search_field", 5_000) { it.click() }) {
            log("Searching.")
            device.settle()
            device.withObject("search_field", 5_000) { it.typeText("a") }
            device.settle()
            device.withObject("search_field", 5_000) { it.typeText("") }
            device.settle()
        }
        if (device.tap("search_back_button")) {
            log("Search collapsed.")
        }

        if (device.tap("search_filter_button")) {
            log("Filter sheet.")
            if (device.tap("filter_category")) {
                device.settle()
                device.pressBack()
                device.settle()
            } else {
                closeSheet("filter_category")
            }
        }

        if (device.tap("search_filter_button")) {
            log("Date range picker.")
            if (device.tap("filter_date_range")) {
                device.settle()
                device.pressBack()
                device.settle()
            } else {
                closeSheet("filter_date_range")
            }
        }

        transactionEditJourney()
    }

    /**
     * The Categories overview, the detail page of the test data's category, then Manage categories. "See all expenses"
     * is left untouched: it would replace the Expenses filters the rest of the journey relies on.
     */
    private fun MacrobenchmarkScope.categoriesJourney() {
        if (!device.scrollToAndTap("expenses_list", "expenses_categories")) {
            log("Entry 'expenses_categories' not found, skipping.")
            return
        }
        log("Categories.")
        if (!device.awaitTag("categories_scroll", 10_000)) {
            log("'categories_scroll' never appeared.")
        }
        device.awaitGone("expenses_list", 5_000)
        device.settle()
        stepBackToTestDataMonth()
        // Each month reloads the rows in place; on the CI emulator their nodes stay stale for a while after.
        if (!device.awaitStable("categories_scroll")) {
            log("'categories_scroll' kept changing.")
        }

        if (device.scrollToAndTap("categories_scroll", "category_item_$TEST_DATA_CATEGORY_ID")) {
            log("Category detail.")
            if (device.awaitTag("category_detail_scroll", 10_000)) {
                device.awaitGone("categories_scroll", 5_000)
                device.settle()
                device.scrollBothWays("category_detail_scroll")
                expensesListJourney("category_detail_scroll", "frequent_expense_item")
            } else {
                log("'category_detail_scroll' never appeared.")
            }
            device.pressBack()
            confirmBack("categories_scroll", "category_detail_scroll")
        } else {
            log("No row 'category_item_$TEST_DATA_CATEGORY_ID', skipping the detail.")
        }

        manageCategoriesJourney()

        device.pressBack()
        confirmBack("expenses_list", "categories_scroll")
    }

    // The Categories screen opens on the current month; the test data stays in TEST_DATA_MONTH.
    private fun MacrobenchmarkScope.stepBackToTestDataMonth() {
        val months = ChronoUnit.MONTHS.between(TEST_DATA_MONTH, YearMonth.now()).toInt()
        if (months <= 0) return
        log("Stepping back $months month(s) to $TEST_DATA_MONTH.")
        repeat(months) {
            if (!device.stepBackOneMonth()) {
                log("The month didn't change, staying $it month(s) back.")
                return
            }
        }
        log("Showing '${device.periodLabel()}'.")
    }

    // The button ignores taps until the month's data has loaded, so each tap is confirmed by the label.
    private fun UiDevice.stepBackOneMonth(): Boolean {
        val before = periodLabel() ?: return false
        if (!pollUntil(STEP_MS) { isPreviousEnabled() }) log("'period_stepper_previous' stayed disabled.")
        if (!tap("period_stepper_previous")) return false
        return pollUntil(STEP_MS) { periodLabel().let { it != null && it != before } }
    }

    private fun UiDevice.periodLabel(): String? =
        retryIfStale("categories_period") { findObject(res("categories_period"))?.text }

    private fun UiDevice.isPreviousEnabled(): Boolean =
        retryIfStale("period_stepper_previous") { findObject(res("period_stepper_previous"))?.isEnabled == true }

    /**
     * The Labels screen, the detail page of its first label with expenses, then the edit mode. "See all expenses" is
     * left untouched like the categories' one, and nothing is added or edited: it writes to Firestore.
     */
    private fun MacrobenchmarkScope.labelsJourney() {
        log("Labels.")
        if (!device.openTab("tab_expenses", "expenses_list")) return
        if (!device.scrollToAndTap("expenses_list", "expenses_labels")) {
            log("Entry 'expenses_labels' not found, skipping.")
            return
        }
        if (!device.awaitTag("labels_list", 10_000)) {
            log("'labels_list' never appeared: the account has no labels.")
            device.pressBack()
            confirmBack("expenses_list", "labels_manage")
            return
        }
        device.awaitGone("expenses_list", 5_000)
        device.settle()
        device.scrollBothWays("labels_list")

        labelDetailJourney()
        labelsEditJourney()

        device.pressBack()
        confirmBack("expenses_list", "labels_list")
    }

    // Back ends the edit mode and leaves the list open.
    private fun MacrobenchmarkScope.labelsEditJourney() {
        if (!device.tap("labels_manage")) {
            log("'labels_manage' not found, skipping the edit mode.")
            return
        }
        log("Labels, edit mode.")
        if (!device.awaitTag("label_edit", 10_000)) {
            log("'label_edit' never appeared.")
            return
        }
        device.scrollBothWays("labels_list")
        device.pressBack()
        device.awaitGone("label_edit", 5_000)
        device.settle()
    }

    // 'label_item' marks only the labels with expenses: the others, listed first, have no detail.
    private fun MacrobenchmarkScope.labelDetailJourney() {
        if (!device.scrollToAndTap("labels_list", "label_item")) {
            log("No label with expenses ('label_item'), skipping the detail.")
            return
        }
        if (!device.awaitTag("label_detail_scroll", 10_000)) {
            log("'label_detail_scroll' never appeared.")
            return
        }
        log("Label detail.")
        device.awaitGone("labels_list", 5_000)
        device.settle()
        device.scrollBothWays("label_detail_scroll")
        expensesListJourney("label_detail_scroll", "label_category_item")
        expensesListJourney("label_detail_scroll", "frequent_expense_item")
        device.pressBack()
        confirmBack("labels_list", "label_detail_scroll")
    }

    // A sheet left open would cover every later step: close it when its entry is missing.
    private fun MacrobenchmarkScope.closeSheet(missingTag: String) {
        log("'$missingTag' not found, closing the sheet.")
        device.pressBack()
        device.settle()
    }

    /**
     * The expenses list opened by a detail row: a most frequent expense, which needs the same name at least twice
     * (in the category's month, or among all the label's expenses), or a label's category.
     */
    private fun MacrobenchmarkScope.expensesListJourney(detailScroll: String, rowTag: String) {
        // Right after a scroll the detail is still settling, and on the CI emulator a row found then goes stale.
        if (!device.awaitStable(detailScroll)) {
            log("'$detailScroll' kept changing.")
        }
        if (!device.scrollToAndTap(detailScroll, rowTag)) {
            log("No row '$rowTag', skipping.")
            return
        }
        log("Expenses list from '$rowTag'.")
        if (device.awaitTag("frequent_expenses_list", 10_000)) {
            device.awaitGone(detailScroll, 5_000)
            device.settle()
            device.scrollBothWays("frequent_expenses_list")
        } else {
            log("'frequent_expenses_list' never appeared.")
        }
        device.pressBack()
        confirmBack(detailScroll, "frequent_expenses_list")
    }

    private fun MacrobenchmarkScope.transactionEditJourney() {
        // Long-press the row body, not the category icon: the icon's picker writes to Firestore.
        if (!device.longTap("expense_item", 10_000)) {
            log("No transaction to open, skipping the edit journey.")
            return
        }
        log("Transaction sheet.")

        if (!device.tap("transaction_edit")) {
            log("Edit entry not found, dismissing the sheet.")
            device.pressBack()
            device.settle()
            return
        }

        if (device.awaitTag("add_name_field", 10_000)) {
            log("Add screen in edit mode.")
            device.settle()
        }
        closeAddScreen()
        confirmBack("expenses_list", "add_name_field") { closeAddScreen() }
    }

    private fun MacrobenchmarkScope.budgetJourney() {
        log("Budget.")
        if (!device.openTab("tab_budget", "budget_list")) return
        device.scrollBothWays("budget_list")
    }

    private fun MacrobenchmarkScope.profileJourney() {
        log("Profile.")
        if (!device.openTab("tab_profile", "profile_scroll")) return

        // Change password is inside the edit section: open it while the section is expanded, then collapse it. Delete account, below it, is never tapped.
        if (device.tap("profile_edit_profile")) {
            openAndClose("profile_scroll", "profile_change_password", "change_password_scroll")
            device.tap("profile_edit_profile")
        }

        // Labels, categories and their management are opened from the Expenses tab.
        if (device.scrollToAndTap("profile_scroll", "profile_change_currency")) {
            log("Currency sheet.")
            device.pressBack()
            device.settle()
        }

        creditsJourney()

        device.withObject("profile_scroll", 5_000) {
            it.setGestureMargin(device.displayWidth / 10)
            it.scroll(Direction.UP, 1.0f)
        }
        device.settle()
    }

    /** Credits, then its open source licences, whose list scrolls and whose first licence text opens in its sheet. Link rows leave the app, so none is tapped. */
    private fun MacrobenchmarkScope.creditsJourney() {
        if (!device.scrollToAndTap("profile_scroll", "profile_credits")) {
            log("Entry 'profile_credits' not found, skipping.")
            return
        }
        log("Credits.")
        if (!device.awaitTag("credits_list", 10_000)) {
            log("'credits_list' never appeared.")
        }
        device.awaitGone("profile_scroll", 5_000)
        device.settle()

        if (device.scrollToAndTap("credits_list", "credits_open_source_licenses")) {
            log("Open source licences.")
            if (device.awaitTag("open_source_licenses_list", 10_000)) {
                device.awaitGone("credits_list", 5_000)
                device.settle()
                device.scrollBothWays("open_source_licenses_list")
                licenseSheetJourney()
            } else {
                log("'open_source_licenses_list' never appeared.")
            }
            device.pressBack()
            confirmBack("credits_list", "open_source_licenses_list")
        } else {
            log("Entry 'credits_open_source_licenses' not found, skipping the licences.")
        }

        device.pressBack()
        confirmBack("profile_scroll", "credits_list")
    }

    // Only rows with a licence text: the link-only ones open the browser.
    private fun MacrobenchmarkScope.licenseSheetJourney() {
        if (!device.tap("open_source_license_item")) {
            log("No library row with a licence text ('open_source_license_item'), skipping the sheet.")
            return
        }
        log("Licence sheet.")
        if (device.awaitTag("license_sheet_text", 10_000)) {
            device.settle()
            device.pressBack()
            device.awaitGone("license_sheet_text", 5_000)
        } else {
            log("'license_sheet_text' never appeared.")
        }
        device.settle()
    }

    private fun MacrobenchmarkScope.manageCategoriesJourney() {
        if (!device.tap("categories_manage")) {
            log("Entry 'categories_manage' not found, skipping.")
            return
        }
        log("Manage categories.")
        if (device.awaitTag("manage_categories_list", 10_000)) {
            device.awaitGone("categories_scroll", 5_000)
            device.settle()
            if (device.tap("manage_category_item")) {
                log("Category description expanded.")
                device.settle()
            }
            device.scrollBothWays("manage_categories_list")
        } else {
            log("'manage_categories_list' never appeared.")
        }
        device.pressBack()
        confirmBack("categories_scroll", "manage_categories_list")
    }

    private fun MacrobenchmarkScope.openAndClose(containerTag: String, entryTag: String, screenTag: String) {
        if (!device.scrollToAndTap(containerTag, entryTag)) {
            log("Entry '$entryTag' not found, skipping.")
            return
        }
        log("Opening '$entryTag'.")
        if (!device.awaitTag(screenTag, 10_000)) {
            log("'$screenTag' never appeared after opening '$entryTag'.")
        }
        device.awaitGone(containerTag, 5_000)
        device.settle()
        device.pressBack()
        confirmBack(containerTag, screenTag)
    }

    private fun MacrobenchmarkScope.addTransactionJourney() {
        log("Add transaction.")
        device.openTab("tab_dashboard", "dashboard_scroll")

        if (!device.tap("add_fab", 10_000)) {
            log("FAB ('add_fab') not found, skipping.")
            return
        }

        if (!device.withObject("add_name_field", 10_000) { it.typeText("Baseline profile") }) {
            log("Add screen never appeared.")
            return
        }
        device.settle()
        device.withObject("add_amount_field", 5_000) { it.typeText("12.34") }
        device.settle()

        if (device.tap("add_type_button")) {
            device.pressBack()
            device.settle()
        }

        closeAddScreen()
        confirmBack("tab_dashboard", "add_name_field") { closeAddScreen() }
    }

    private fun MacrobenchmarkScope.launchShortcut(action: String) {
        startActivityAndWait(
            Intent().apply {
                this.action = action
                `package` = PACKAGE_NAME
            }
        )
        if (!device.awaitTag("add_name_field", 15_000)) {
            log("Add screen never appeared for $action - the shortcut needs a signed-in session.")
        }
    }

    /**
     * Waits for [expectedTag] after closing [openTag]. If it does not come back, logs whether [openTag] is
     * still on screen, saves a screenshot, and runs [closeAgain] only when [openTag] really is still there.
     */
    private fun MacrobenchmarkScope.confirmBack(
        expectedTag: String,
        openTag: String,
        closeAgain: () -> Unit = { device.pressBack() }
    ) {
        if (!device.awaitTag(expectedTag, 10_000)) {
            val stillOpen = device.hasObject(res(openTag))
            log("'$expectedTag' not back after closing '$openTag' ('$openTag' still visible: $stillOpen).")
            device.saveScreenshot("not-back-after-$openTag")
            if (stillOpen) {
                log("Closing '$openTag' again.")
                closeAgain()
                device.awaitTag(expectedTag, 10_000)
            }
        }
        device.settle()
    }

    private fun MacrobenchmarkScope.closeAddScreen() {
        if (!device.tap("add_close_button")) {
            device.pressBack()
            device.settle()
        }
    }
}
