package com.frafio.myfinance.features.labels

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import com.frafio.myfinance.R
import com.frafio.myfinance.core.data.model.CustomIcon
import com.frafio.myfinance.core.utils.dateRangeToString
import com.frafio.myfinance.core.utils.doubleToPrice
import com.frafio.myfinance.testing.util.FakeKeyboard
import com.frafio.myfinance.testing.util.setThemedContent
import com.frafio.myfinance.testing.util.string
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp")
class LabelsContentTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val events = mutableListOf<String>()
    private var isEditing by mutableStateOf(false)

    /** The screen in edit mode, where labels can be renamed and deleted. */
    private fun setLabels(labels: List<String>) = setGroups(unusedGroup(labels), editing = true)

    private fun unusedGroup(labels: List<String>): List<LabelGroup> =
        if (labels.isEmpty()) emptyList() else listOf(LabelGroup(null, labels.map { LabelSummary(it, 0.0, 0, null, null) }))

    private fun setGroups(groups: List<LabelGroup>? = sampleLabelGroups(), editing: Boolean = false) {
        isEditing = editing
        composeTestRule.setThemedContent {
            LabelsContent(
                groups = groups,
                isEditing = isEditing,
                onStartEditing = { isEditing = true },
                onBackClick = { events += "back" },
                onLabelClick = { events += "label:$it" },
                onAddLabel = { label, icon -> events += "add:$label" + icon?.let { ">${it.encoded}" }.orEmpty() },
                onDeleteLabel = { events += "delete:$it" },
                onEditLabel = { old, new -> events += "edit:$old>$new" },
                onSetIcon = { label, icon -> events += "icon:$label>${icon?.encoded}" },
                snackbarHost = {},
            )
        }
    }

    /** The "create label" field is the first text field; while editing, the row's field comes after it. */
    private fun newLabelField() = composeTestRule.onAllNodes(hasSetTextAction())[0]
    private fun editField() = composeTestRule.onAllNodes(hasSetTextAction())[1]
    private fun confirm() = composeTestRule.onNodeWithContentDescription(string(R.string.confirm))
    private fun pencil() = composeTestRule.onNodeWithContentDescription(string(R.string.manage_labels))
    private fun addEntry() = composeTestRule.onNodeWithText(string(R.string.create_label))
    private fun editButtons() = composeTestRule.onAllNodesWithContentDescription(string(R.string.edit))

    @Test
    fun withLabels_showsTheList_andBack() {
        setGroups(unusedGroup(listOf("Food", "Rent")))

        composeTestRule.onNodeWithTag("labels_list").assertIsDisplayed()
        composeTestRule.onNodeWithText("Food").assertIsDisplayed()
        composeTestRule.onNodeWithText("Rent").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription(string(R.string.navigate_up)).performClick()

        assertThat(events).containsExactly("back")
    }

    @Test
    fun rows_showTotal_andDateRange_withoutTheExpenseCount() {
        setGroups()

        composeTestRule.onNodeWithText("Japan 2025").assertIsDisplayed()
        composeTestRule.onNodeWithText("3 Feb – 19 Aug 2025").assertIsDisplayed()
        composeTestRule.onNodeWithText(doubleToPrice(3240.5)).assertIsDisplayed()
        composeTestRule.onNodeWithText("10 May 2025").assertIsDisplayed()
        composeTestRule.onNodeWithText("18 expenses", substring = true).assertDoesNotExist()
    }

    @Test
    fun rows_keepTheOrderOfTheGroup() {
        setGroups()

        val tops = listOf("Japan 2025", "Wedding", "Home renovation")
            .map { composeTestRule.onNodeWithText(it).getUnclippedBoundsInRoot().top }
        assertThat(tops).isInStrictOrder()
    }

    @Test
    fun aLabelWithoutExpenses_showsNoAmount_andCannotBeOpened() {
        setGroups()

        composeTestRule.onNodeWithText(doubleToPrice(0.0)).assertDoesNotExist()
        composeTestRule.onNodeWithTag("label_item_unused", useUnmergedTree = true).assertHasNoClickAction()
        composeTestRule.onNodeWithText("Paris 2026").performClick()

        assertThat(events).isEmpty()
    }

    @Test
    fun tappingALabelWithExpenses_opensIt() {
        setGroups()

        composeTestRule.onNodeWithText("Japan 2025").performClick()

        assertThat(events).containsExactly("label:Japan 2025")
    }

    @Test
    fun tappingALabel_whileEditing_doesNotOpenIt() {
        setGroups(editing = true)

        composeTestRule.onNodeWithText("Japan 2025").performClick()

        assertThat(events).isEmpty()
    }

    @Test
    fun editMode_replacesTheTotals_withTheButtons_andTheAddEntry() {
        setGroups()
        assertStats()

        pencil().performClick()
        composeTestRule.onNodeWithText(doubleToPrice(3240.5)).assertDoesNotExist()
        editButtons().assertCountEquals(6)
        addEntry().assertIsDisplayed()
        pencil().assertDoesNotExist()

        isEditing = false
        assertStats()
        assertThat(events).isEmpty()
    }

    private fun assertStats() {
        composeTestRule.onNodeWithText(doubleToPrice(3240.5)).assertIsDisplayed()
        editButtons().assertCountEquals(0)
        addEntry().assertDoesNotExist()
        pencil().assertIsDisplayed()
    }

    @Test
    fun rows_keepTheirHeight_whenEditingStarts() {
        setGroups()
        val tags = listOf("label_item_unused", "label_item")
        fun heights() = tags.map { tag ->
            composeTestRule.onAllNodesWithTag(tag, useUnmergedTree = true)[0].getUnclippedBoundsInRoot().height
        }
        val before = heights()

        pencil().performClick()

        assertThat(heights()).isEqualTo(before)
    }

    @Test
    fun leavingEditMode_discardsTheRename() {
        setLabels(listOf("Food", "Rent"))
        editButtons()[0].performClick()
        editField().performTextInput("ies")

        isEditing = false
        pencil().performClick()

        composeTestRule.onNodeWithText("Food").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription(string(R.string.close)).assertDoesNotExist()
        editButtons().assertCountEquals(2)
        assertThat(events).isEmpty()
    }

    @Test
    fun leavingEditMode_discardsAHalfTypedLabel() {
        setLabels(listOf("Food"))
        newLabelField().performTextInput("Gif")

        isEditing = false
        pencil().performClick()

        addEntry().assertIsDisplayed()
        assertThat(events).isEmpty()
    }

    @Test
    fun withoutLabels_thePencilShowsTheAddEntry() {
        setGroups(emptyList())
        addEntry().assertDoesNotExist()

        pencil().performClick()

        addEntry().assertIsDisplayed()
    }

    @Test
    fun withoutLabels_showsTheEmptyView() {
        setLabels(emptyList())

        composeTestRule.onNodeWithText(string(R.string.warning_labels)).assertIsDisplayed()
        composeTestRule.onNodeWithTag("labels_list").assertDoesNotExist()
    }

    @Test
    fun whileLoading_showsNeitherTheListNorTheEmptyView_andCannotAdd() {
        setGroups(null, editing = true)

        composeTestRule.onNodeWithText(string(R.string.warning_labels)).assertDoesNotExist()
        composeTestRule.onNodeWithTag("labels_list").assertDoesNotExist()
        newLabelField().performTextInput("Gift")
        confirm().assertIsNotEnabled()
    }

    @Test
    fun groups_showTheUnusedAboveTheYears_withTheDateRanges() {
        setGroups(sampleLabelGroups())

        val tops = listOf(string(R.string.no_expenses), "Paris 2026", "2025", "Japan 2025", "2024", "Christmas 2024")
            .map { composeTestRule.onNodeWithText(it).getUnclippedBoundsInRoot().top }
        assertThat(tops).isInStrictOrder()
        composeTestRule.onNodeWithText(dateRangeToString(LocalDate.of(2025, 2, 3), LocalDate.of(2025, 8, 19))).assertIsDisplayed()
    }

    @Test
    fun addLabel_duplicateInAnotherGroup_isRejected() {
        setGroups(editing = true)

        newLabelField().performTextInput("lisbon 2024")

        confirm().assertIsNotEnabled()
    }

    @Test
    fun editLabel_toANameInAnotherGroup_isRejected() {
        setGroups(editing = true)
        composeTestRule.onAllNodesWithContentDescription(string(R.string.edit))[0].performClick()

        editField().performTextClearance()
        editField().performTextInput("lisbon 2024")

        confirm().assertIsNotEnabled()
    }

    @Test
    fun addLabel_confirmAppearsWhenTyping_andReportsTheTrimmedName() {
        setLabels(listOf("Food"))
        composeTestRule.onNodeWithText(string(R.string.create_label)).assertIsDisplayed()
        confirm().assertDoesNotExist()

        newLabelField().performTextInput("  Gift ")
        confirm().assertIsEnabled().performClick()

        assertThat(events).containsExactly("add:Gift")
        composeTestRule.onNodeWithText(string(R.string.create_label)).assertIsDisplayed()
    }

    @Test
    fun addLabel_fromTheBottomOfTheList_scrollsToIt() {
        assertAddedLabelIsDisplayed(unusedGroup((1..20).map { "Label $it" }) + usedGroup())
    }

    @Test
    fun addLabel_theFirstUnused_isDisplayed() {
        assertAddedLabelIsDisplayed(listOf(usedGroup()), scrollToBottom = false)
    }

    @Test
    fun addLabel_thatDoesNotFitBelowTheTitle_endsOnTop() {
        setGrowingLabels(unusedGroup((10..40).map { "Beach $it" }) + usedGroup())

        addGift()

        assertThat(topOf("Gift")).isLessThan(topOfTheList() + 32.dp)
    }

    private fun topOf(text: String) = composeTestRule.onNodeWithText(text).getUnclippedBoundsInRoot().top
    private fun topOfTheList() = composeTestRule.onNodeWithTag("labels_list").getUnclippedBoundsInRoot().top

    private fun addGift() {
        newLabelField().performTextInput("Gift")
        confirm().performClick()
        composeTestRule.waitForIdle()
    }

    private fun usedGroup(): LabelGroup {
        val day = LocalDate.of(2025, 5, 10)
        return LabelGroup(2025, (1..20).map { LabelSummary("Used $it", 10.0, 1, day, day) })
    }

    /** The screen in edit mode, with a list that receives the added labels. */
    private fun setGrowingLabels(initial: List<LabelGroup>) {
        var groups by mutableStateOf(initial)
        composeTestRule.setThemedContent {
            LabelsContent(
                groups = groups,
                isEditing = true,
                onStartEditing = {},
                onBackClick = {},
                onLabelClick = {},
                onAddLabel = { added, _ ->
                    val [unused, used] = groups.partition { it.year == null }
                    groups = unusedGroup((unused.flatMap { group -> group.summaries.map { it.label } } + added).sorted()) + used
                },
                onDeleteLabel = {},
                onEditLabel = { _, _ -> },
                onSetIcon = { label, icon -> events += "icon:$label>${icon?.encoded}" },
                snackbarHost = {},
            )
        }
    }

    private fun assertAddedLabelIsDisplayed(initial: List<LabelGroup>, scrollToBottom: Boolean = true) {
        setGrowingLabels(initial)
        if (scrollToBottom) {
            composeTestRule.onNodeWithTag("labels_list").performScrollToNode(hasText("Used 20"))
        }

        addGift()

        composeTestRule.onNodeWithText("Gift").assertIsDisplayed()
        composeTestRule.onNodeWithText(string(R.string.no_expenses)).assertIsDisplayed()
    }

    @Test
    fun addLabel_duplicateIgnoringCase_isRejected() {
        setLabels(listOf("Food"))

        newLabelField().performTextInput("food")

        confirm().assertIsNotEnabled()
        composeTestRule.onNodeWithContentDescription(string(R.string.clear)).performClick()
        confirm().assertDoesNotExist()
    }

    @Test
    fun editLabel_unchangedName_keepsConfirmDisabled() {
        setLabels(listOf("Food", "Rent"))

        composeTestRule.onAllNodesWithContentDescription(string(R.string.edit))[0].performClick()

        confirm().assertIsNotEnabled()
        composeTestRule.onNodeWithContentDescription(string(R.string.close)).assertIsDisplayed()
    }

    @Test
    fun editLabel_newName_isReported() {
        setLabels(listOf("Food", "Rent"))
        composeTestRule.onAllNodesWithContentDescription(string(R.string.edit))[0].performClick()

        editField().performTextClearance()
        editField().performTextInput("Meals")
        confirm().assertIsEnabled().performClick()

        assertThat(events).containsExactly("edit:Food>Meals")
        composeTestRule.onNodeWithContentDescription(string(R.string.close)).assertDoesNotExist()
    }

    @Test
    fun editLabel_close_restoresTheRow() {
        setLabels(listOf("Food"))
        composeTestRule.onAllNodesWithContentDescription(string(R.string.edit))[0].performClick()

        composeTestRule.onNodeWithContentDescription(string(R.string.close)).performClick()

        composeTestRule.onNodeWithText("Food").assertIsDisplayed()
        composeTestRule.onAllNodesWithContentDescription(string(R.string.edit))[0].assertIsDisplayed()
        assertThat(events).isEmpty()
    }

    @Test
    fun theFirstLabel_replacesTheEmptyView_andDeletingItBringsItBack() {
        var groups by mutableStateOf(emptyList<LabelGroup>())
        composeTestRule.setThemedContent {
            LabelsContent(
                groups = groups,
                isEditing = true,
                onStartEditing = {},
                onBackClick = {},
                onLabelClick = {},
                onAddLabel = { label, _ -> groups = unusedGroup(listOf(label)) },
                onDeleteLabel = { groups = emptyList() },
                onEditLabel = { _, _ -> },
                onSetIcon = { label, icon -> events += "icon:$label>${icon?.encoded}" },
                snackbarHost = {},
            )
        }

        newLabelField().performTextInput("Gift")
        confirm().performClick()
        composeTestRule.onNodeWithText("Gift").assertIsDisplayed()
        composeTestRule.onNodeWithText(string(R.string.warning_labels)).assertDoesNotExist()

        composeTestRule.onNodeWithContentDescription(string(R.string.delete)).performClick()
        composeTestRule.onNodeWithText("Gift").assertDoesNotExist()
        composeTestRule.onNodeWithText(string(R.string.warning_labels)).assertIsDisplayed()
    }

    @Test
    fun deleteLabel_isReported() {
        setLabels(listOf("Food", "Rent"))

        composeTestRule.onAllNodesWithContentDescription(string(R.string.delete))[1].performClick()

        assertThat(events).containsExactly("delete:Rent")
    }

    @Test
    fun editingTheLastLabel_keepsTheFieldAboveTheKeyboard() {
        val keyboard = FakeKeyboard()
        composeTestRule.setThemedContent {
            keyboard.Content {
                LabelsContent(
                    groups = unusedGroup((1..20).map { "Label $it" }),
                    isEditing = true,
                    onStartEditing = {},
                    onBackClick = {},
                    onLabelClick = {},
                    onAddLabel = { _, _ -> },
                    onDeleteLabel = {},
                    onEditLabel = { _, _ -> },
                    onSetIcon = { label, icon -> events += "icon:$label>${icon?.encoded}" },
                    snackbarHost = {},
                )
            }
        }
        composeTestRule.onNodeWithTag("labels_list").performScrollToNode(hasText("Label 20"))
        // A lazy list's semantics order is not its visual order: take the Edit button in Label 20's row.
        val row = composeTestRule.onNodeWithText("Label 20").fetchSemanticsNode().boundsInRoot
        val editButtons = composeTestRule.onAllNodesWithContentDescription(string(R.string.edit))
        val inRow = editButtons.fetchSemanticsNodes().indexOfFirst { it.boundsInRoot.center.y in row.top..row.bottom }
        editButtons[inRow].performClick()
        editField().assert(hasText("Label 20"))

        // The keyboard opens once the field has focus, as on a phone.
        keyboard.open()

        keyboard.assertAbove(composeTestRule, editField())
    }

    // region icons

    private fun rowIcon(label: String) = composeTestRule.onNodeWithContentDescription(string(R.string.change_icon_of, label))
    private fun iconPicker() = composeTestRule.onNodeWithTag("icon_picker_grid")

    @OptIn(ExperimentalTestApi::class)
    private fun awaitIcon(name: String) = composeTestRule.waitUntilAtLeastOneExists(hasContentDescription(name), 10_000)

    @Test
    fun pickingAnIcon_onlyWhileEditing_setsItForThatLabel_andClosesThePicker() {
        setGroups()
        rowIcon("Paris 2026").assertDoesNotExist()

        pencil().performClick()
        rowIcon("Paris 2026").performClick()
        // Without an icon there is nothing to reset.
        composeTestRule.onNodeWithTag("icon_picker_default").assertDoesNotExist()
        awaitIcon("luggage")

        composeTestRule.onNodeWithContentDescription("luggage").performClick()

        val luggage = events.single().substringAfter("icon:Paris 2026>").let(CustomIcon::decode) as CustomIcon.Symbol
        assertThat(luggage.name).isEqualTo("luggage")
        iconPicker().assertDoesNotExist()
    }

    private fun pickIconOfTheNewLabel() {
        composeTestRule.onNodeWithContentDescription(string(R.string.choose_icon)).performClick()
        awaitIcon("luggage")
        composeTestRule.onNodeWithContentDescription("luggage").performClick()
    }

    @Test
    fun theNewLabel_isCreatedWithTheChosenIcon_andTheNextOneWithout() {
        setGroups(editing = true)
        newLabelField().performTextInput("Gift")
        pickIconOfTheNewLabel()
        confirm().performClick()

        newLabelField().performTextInput("Work")
        confirm().performClick()

        assertThat(events).hasSize(2)
        assertThat(events[0]).startsWith("add:Gift>symbol:luggage:")
        assertThat(events[1]).isEqualTo("add:Work")
    }

    @Test
    fun theIconOfTheNewLabel_isDiscarded_byTheClearButton_andWhenLeavingTheEditMode() {
        setGroups(editing = true)
        pickIconOfTheNewLabel()
        composeTestRule.onNodeWithContentDescription(string(R.string.clear)).performClick()
        newLabelField().performTextInput("Gift")
        confirm().performClick()

        pickIconOfTheNewLabel()
        isEditing = false
        composeTestRule.waitForIdle()
        isEditing = true
        newLabelField().performTextInput("Work")
        confirm().performClick()

        assertThat(events).containsExactly("add:Gift", "add:Work").inOrder()
    }

    @Test
    fun useDefault_removesTheIcon() {
        setGroups(editing = true)
        rowIcon("Japan 2025").performClick()

        composeTestRule.onNodeWithTag("icon_picker_default").performClick()

        assertThat(events).containsExactly("icon:Japan 2025>null")
    }

    @Test
    fun theIcon_ofTheRowBeingRenamed_cannotBeChanged_andAnotherOneCancelsTheRename() {
        setGroups(editing = true)
        editButtons()[0].performClick()
        rowIcon("Paris 2026").assertDoesNotExist()

        rowIcon("Japan 2025").performClick()

        rowIcon("Paris 2026").assertExists()
    }

    // endregion
}
