package com.frafio.myfinance.features.labels

import com.frafio.myfinance.core.data.enums.db.FinanceCode
import com.frafio.myfinance.core.data.model.CustomIcon
import com.frafio.myfinance.core.data.model.DeleteLabelResult
import com.frafio.myfinance.core.data.model.FinanceResult
import com.frafio.myfinance.core.data.repository.LoadingRepository
import com.frafio.myfinance.testing.data.testExpense
import com.frafio.myfinance.testing.repository.TestExpensesLocalRepository
import com.frafio.myfinance.testing.repository.TestExpensesRepository
import com.frafio.myfinance.testing.repository.TestUserPreferencesRepository
import com.frafio.myfinance.testing.util.MainDispatcherRule
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

/**
 * To learn more about how this test handles Flows created with stateIn, see
 * https://developer.android.com/kotlin/flow/test#statein
 */
class LabelsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val expensesRepository = TestExpensesRepository()
    private val expensesLocalRepository = TestExpensesLocalRepository()
    private val userPreferencesRepository = TestUserPreferencesRepository()
    private val loadingRepository = LoadingRepository()
    private lateinit var viewModel: LabelsViewModel

    @Before
    fun setup() {
        userPreferencesRepository.setLabels(listOf("food", "travel"))
        viewModel = LabelsViewModel(
            expensesRepository,
            loadingRepository,
            userPreferencesRepository,
            expensesLocalRepository,
            UnconfinedTestDispatcher()
        )
    }

    @Test
    fun groups_areNullUntilTheExpensesLoad() = runTest {
        collectGroups()

        assertThat(viewModel.groups.value).isNull()
    }

    @Test
    fun groups_putTheUnusedLabelsFirst() = runTest {
        collectGroups()
        val day = LocalDate.of(2025, 8, 12)

        expensesLocalRepository.sendExpenses(testExpense(price = 300.0, date = day, labels = listOf("food")))

        assertThat(viewModel.groups.value).containsExactly(
            LabelGroup(null, listOf(LabelSummary("travel", 0.0, 0, null, null))),
            LabelGroup(2025, listOf(LabelSummary("food", 300.0, 1, day, day)))
        ).inOrder()
    }

    @Test
    fun groups_summariseTheLabelledExpenses() = runTest {
        collectGroups()
        userPreferencesRepository.setLabels(listOf("Japan"))

        expensesLocalRepository.sendExpenses(
            testExpense(name = "Flight", price = 900.0, date = LocalDate.of(2025, 2, 3), labels = listOf("Japan")),
            testExpense(name = "Hotel", price = 300.0, date = LocalDate.of(2025, 8, 12), labels = listOf("Japan")),
            testExpense(name = "Coffee", price = 2.0, date = LocalDate.of(2025, 8, 12))
        )

        assertThat(viewModel.groups.value).containsExactly(
            LabelGroup(2025, listOf(LabelSummary("Japan", 1200.0, 2, LocalDate.of(2025, 2, 3), LocalDate.of(2025, 8, 12))))
        )
    }

    @Test
    fun groups_areEmptyWithoutLabels() = runTest {
        collectGroups()
        expensesLocalRepository.sendExpenses(emptyList())

        userPreferencesRepository.setLabels(emptyList())

        assertThat(viewModel.groups.value).isEmpty()
    }

    @Test
    fun groups_followLabelChanges() = runTest {
        collectGroups()
        expensesLocalRepository.sendExpenses(emptyList())

        userPreferencesRepository.setLabels(listOf("new"))

        assertThat(labels()).containsExactly("new")
    }

    @Test
    fun editingLabel_isSetAndCleared() {
        viewModel.setEditingLabel("food")
        assertThat(viewModel.editingLabel.value).isEqualTo("food")

        viewModel.setEditingLabel(null)
        assertThat(viewModel.editingLabel.value).isNull()
    }

    @Test
    fun addLabel_alwaysEmitsSnackBar() = runTest {
        val events = collectEvents()

        viewModel.addLabel("gift", CustomIcon.Emoji("🎁"))
        expensesRepository.addLabelResult = FinanceResult(FinanceCode.LABELS_UPDATE_FAILURE)
        viewModel.addLabel("again", null)

        assertThat(expensesRepository.addedLabels).containsExactly("gift" to CustomIcon.Emoji("🎁"), "again" to null).inOrder()
        assertThat(events).containsExactly(
            LabelsUiEvent.ShowSnackBar(FinanceCode.LABEL_ADD_SUCCESS.messageRes),
            LabelsUiEvent.ShowSnackBar(FinanceCode.LABELS_UPDATE_FAILURE.messageRes),
        ).inOrder()
    }

    @Test
    fun deleteLabel_success_emitsLabelDeletedWithIconAndAffectedExpenses() = runTest {
        val affected = listOf(testExpense(name = "A", labels = listOf("food")))
        expensesRepository.deleteLabelResult =
            DeleteLabelResult(FinanceResult(FinanceCode.LABEL_DELETE_SUCCESS), affected, CustomIcon.Emoji("🍝"))
        val events = collectEvents()

        viewModel.deleteLabel("food")

        assertThat(expensesRepository.deletedLabels).containsExactly("food")
        assertThat(events).containsExactly(
            LabelsUiEvent.LabelDeleted("food", CustomIcon.Emoji("🍝"), affected, FinanceCode.LABEL_DELETE_SUCCESS.messageRes)
        )
    }

    @Test
    fun setLabelIcon_savesIt_andEmitsTheResult() = runTest {
        val events = collectEvents()

        viewModel.setLabelIcon("food", CustomIcon.Emoji("🍝"))

        assertThat(expensesRepository.labelIconCalls).containsExactly("food" to CustomIcon.Emoji("🍝"))
        assertThat(events).containsExactly(LabelsUiEvent.ShowSnackBar(FinanceCode.LABEL_UPDATE_SUCCESS.messageRes))
    }

    @Test
    fun deleteLabel_failure_emitsSnackBar() = runTest {
        expensesRepository.deleteLabelResult =
            DeleteLabelResult(FinanceResult(FinanceCode.LABELS_UPDATE_FAILURE))
        val events = collectEvents()

        viewModel.deleteLabel("food")

        assertThat(events).containsExactly(
            LabelsUiEvent.ShowSnackBar(FinanceCode.LABELS_UPDATE_FAILURE.messageRes)
        )
    }

    @Test
    fun undoDeleteLabel_runsOnTheCallerScopeAndStaysSilentOnSuccess() = runTest {
        val affected = listOf(testExpense(name = "A"))
        val events = collectEvents()

        viewModel.undoDeleteLabel(backgroundScope, "food", CustomIcon.Emoji("🍝"), affected)
        advanceUntilIdle()

        assertThat(expensesRepository.undoneLabels).containsExactly(Triple("food", CustomIcon.Emoji("🍝"), affected))
        assertThat(events).isEmpty()
    }

    @Test
    fun undoDeleteLabel_failure_emitsSnackBar() = runTest {
        expensesRepository.undoDeleteLabelResult = FinanceResult(FinanceCode.LABELS_UPDATE_FAILURE)
        val events = collectEvents()

        viewModel.undoDeleteLabel(backgroundScope, "food", null, emptyList())
        advanceUntilIdle()

        assertThat(events).containsExactly(
            LabelsUiEvent.ShowSnackBar(FinanceCode.LABELS_UPDATE_FAILURE.messageRes)
        )
    }

    @Test
    fun editLabel_alwaysEmitsSnackBar() = runTest {
        val events = collectEvents()

        viewModel.editLabel("food", "groceries")
        expensesRepository.editLabelResult = FinanceResult(FinanceCode.LABELS_UPDATE_FAILURE)
        viewModel.editLabel("travel", "trips")

        assertThat(expensesRepository.editedLabels)
            .containsExactly("food" to "groceries", "travel" to "trips").inOrder()
        assertThat(events).containsExactly(
            LabelsUiEvent.ShowSnackBar(FinanceCode.LABEL_UPDATE_SUCCESS.messageRes),
            LabelsUiEvent.ShowSnackBar(FinanceCode.LABELS_UPDATE_FAILURE.messageRes),
        ).inOrder()
    }

    @Test
    fun everyOperation_startsAndStopsLoading() = runTest {
        val loading = collectLoading()
        collectEvents()

        viewModel.addLabel("a", null)
        viewModel.deleteLabel("a")
        viewModel.editLabel("a", "b")
        viewModel.undoDeleteLabel(backgroundScope, "a", null, emptyList())
        advanceUntilIdle()

        assertThat(loading).containsExactly(false, true, false, true, false, true, false, true, false).inOrder()
    }

    private fun TestScope.collectEvents(): List<LabelsUiEvent> {
        val events = mutableListOf<LabelsUiEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiEvents.toList(events) }
        return events
    }

    private fun TestScope.collectLoading(): List<Boolean> {
        val states = mutableListOf<Boolean>()
        backgroundScope.launch(UnconfinedTestDispatcher()) { loadingRepository.isLoading.toList(states) }
        return states
    }

    @Test
    fun editLabel_keepsTheGroupsUntilItsExpensesAreUpdated() = runTest {
        collectGroups()
        val expense = testExpense(date = LocalDate.of(2025, 8, 12), labels = listOf("food"))
        expensesLocalRepository.sendExpenses(expense)
        val before = viewModel.groups.value
        val gate = CompletableDeferred<Unit>()
        expensesRepository.onRelabel = {
            userPreferencesRepository.setLabels(listOf("meals", "travel"))
            gate.await()
            expensesLocalRepository.sendExpenses(expense.copy(labels = listOf("meals")))
        }

        viewModel.editLabel("food", "meals")
        assertThat(viewModel.groups.value).isEqualTo(before)
        gate.complete(Unit)
        advanceUntilIdle()

        assertThat(yearsToLabels()).containsExactly(null to listOf("travel"), 2025 to listOf("meals")).inOrder()
    }

    @Test
    fun undoDeleteLabel_keepsTheGroupsUntilItsExpensesAreRestored() = runTest {
        collectGroups()
        val expense = testExpense(date = LocalDate.of(2025, 8, 12), labels = listOf("food"))
        userPreferencesRepository.setLabels(listOf("travel"))
        expensesLocalRepository.sendExpenses(emptyList())
        val before = viewModel.groups.value
        val gate = CompletableDeferred<Unit>()
        expensesRepository.onRelabel = {
            userPreferencesRepository.setLabels(listOf("food", "travel"))
            gate.await()
            expensesLocalRepository.sendExpenses(expense)
        }

        viewModel.undoDeleteLabel(backgroundScope, "food", null, listOf(expense))
        runCurrent()
        assertThat(expensesRepository.undoneLabels).hasSize(1)
        assertThat(viewModel.groups.value).isEqualTo(before)
        gate.complete(Unit)
        runCurrent()

        assertThat(yearsToLabels()).containsExactly(null to listOf("travel"), 2025 to listOf("food")).inOrder()
    }

    @Test
    fun editLabel_failing_letsTheGroupsFollowAgain() = runTest {
        collectGroups()
        expensesLocalRepository.sendExpenses(emptyList())
        expensesRepository.editLabelResult = FinanceResult(FinanceCode.LABELS_UPDATE_FAILURE)

        viewModel.editLabel("food", "meals")
        advanceUntilIdle()
        userPreferencesRepository.setLabels(listOf("new"))

        assertThat(labels()).containsExactly("new")
    }

    private fun yearsToLabels(): List<Pair<Int?, List<String>>> =
        viewModel.groups.value.orEmpty().map { group -> group.year to group.summaries.map { it.label } }

    private fun TestScope.collectGroups() {
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.groups.collect() }
    }

    private fun labels(): List<String> = viewModel.groups.value.orEmpty().flatMap { group -> group.summaries.map { it.label } }
}
