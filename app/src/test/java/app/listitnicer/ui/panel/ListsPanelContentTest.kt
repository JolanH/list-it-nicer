package app.listitnicer.ui.panel

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import app.listitnicer.data.ListSummary
import app.listitnicer.data.PanelState
import app.listitnicer.ui.theme.ListItNicerTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class ListsPanelContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val panel =
        PanelState(
            active = ListSummary(1, "Groceries"),
            others = listOf(ListSummary(2, "Hardware"), ListSummary(3, "Party")),
        )

    private fun show(
        state: PanelState = panel,
        onSelect: (Long) -> Unit = {},
        onNewList: () -> Unit = {},
    ) = composeRule.setContent {
        ListItNicerTheme { ListsPanelContent(state, onSelect, onNewList) }
    }

    @Test
    fun `shows every list`() {
        show()

        composeRule.onNodeWithText("Groceries").assertIsDisplayed()
        composeRule.onNodeWithText("Hardware").assertIsDisplayed()
        composeRule.onNodeWithText("Party").assertIsDisplayed()
    }

    @Test
    fun `the active list is highlighted and the others are not`() {
        show()

        composeRule.onNodeWithText("Groceries").assertIsSelected()
        composeRule.onNodeWithText("Hardware").assertIsNotSelected()
    }

    @Test
    fun `the active list is pinned on top and the others follow in panel order`() {
        show()

        fun top(text: String) = composeRule.onNodeWithText(text).fetchSemanticsNode().boundsInRoot.top
        assertTrue(top("Groceries") < top("Hardware"))
        assertTrue(top("Hardware") < top("Party"))
    }

    @Test
    fun `tapping a list selects it`() {
        val selected = mutableListOf<Long>()
        show(onSelect = { selected += it })

        composeRule.onNodeWithText("Party").performClick()

        assertEquals(listOf(3L), selected)
    }

    @Test
    fun `the new list button calls back`() {
        var created = 0
        show(onNewList = { created++ })

        composeRule.onNodeWithText("New list").performClick()

        assertEquals(1, created)
    }

    @Test
    fun `with no lists only the new list button is shown`() {
        show(PanelState(active = null, others = emptyList()))

        composeRule.onNodeWithText("New list").assertIsDisplayed()
        composeRule.onNodeWithText("Groceries").assertDoesNotExist()
    }

    @Test
    fun `the options menu of a list offers rename clone and delete`() {
        val calls = mutableListOf<String>()
        composeRule.setContent {
            ListItNicerTheme {
                ListsPanelContent(
                    panel,
                    onSelect = { calls += "select $it" },
                    onNewList = {},
                    onRename = { calls += "rename ${it.name}" },
                    onClone = { calls += "clone ${it.name}" },
                    onDelete = { calls += "delete ${it.name}" },
                )
            }
        }

        listOf("Rename", "Clone", "Delete").forEach { action ->
            composeRule.onNodeWithContentDescription("Options for Hardware").performClick()
            composeRule.onNodeWithText(action).performClick()
        }
        composeRule.onNodeWithContentDescription("Options for Groceries").performClick()
        composeRule.onNodeWithText("Rename").performClick()

        assertEquals(listOf("rename Hardware", "clone Hardware", "delete Hardware", "rename Groceries"), calls)
    }

    // --- manual Panel Order (FR-2) ---

    private val moves = mutableListOf<Pair<Int, Int>>()

    private fun showReorderable() =
        composeRule.setContent {
            ListItNicerTheme {
                ListsPanelContent(panel, onSelect = {}, onNewList = {}, onMove = { from, to -> moves += from to to })
            }
        }

    private fun drag(
        id: Long,
        rows: Float,
    ) {
        val handle = composeRule.onNode(hasTestTag("list_drag_handle_$id"), useUnmergedTree = true)
        val rowHeight = composeRule.onNodeWithText("Hardware").fetchSemanticsNode().size.height
        handle.performTouchInput { swipe(center, center + Offset(0f, rowHeight * rows), durationMillis = 600) }
        composeRule.waitForIdle()
    }

    @Test
    fun `only the lists that are not active have a drag handle`() {
        showReorderable()

        composeRule.onNode(hasTestTag("list_drag_handle_2"), useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNode(hasTestTag("list_drag_handle_1"), useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `dragging a list down moves it in panel order`() {
        showReorderable()

        drag(id = 2, rows = 1.5f)

        assertEquals(listOf(0 to 1), moves)
    }

    @Test
    fun `a list cannot be dragged above the active list`() {
        showReorderable()

        drag(id = 3, rows = -5f)

        assertEquals(listOf(1 to 0), moves)
    }
}
