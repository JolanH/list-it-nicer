package app.listitnicer.ui.main

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import app.listitnicer.domain.Item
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
class MainContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val milk = Item(1, "Milk", "2 L", checked = false)
    private val eggs = Item(2, "Eggs", null, checked = true)

    private fun show(
        state: MainUiState = MainUiState(listId = 1, listName = "Groceries", items = listOf(milk, eggs)),
        onToggle: (Item) -> Unit = {},
        onAdd: () -> Unit = {},
        onEdit: (Item) -> Unit = {},
        onDelete: (Item) -> Unit = {},
        onCheckAll: () -> Unit = {},
        onUncheckAll: () -> Unit = {},
        onCreateList: () -> Unit = {},
        onMove: (Int, Int) -> Unit = { _, _ -> },
        onImport: () -> Unit = {},
        onOpenPanel: () -> Unit = {},
    ) = composeRule.setContent {
        ListItNicerTheme {
            MainContent(
                state = state,
                onToggle = onToggle,
                onAdd = onAdd,
                onEdit = onEdit,
                onDelete = onDelete,
                onCheckAll = onCheckAll,
                onUncheckAll = onUncheckAll,
                onCreateList = onCreateList,
                onMoveUnchecked = onMove,
                onImportFromClipboard = onImport,
                onOpenPanel = onOpenPanel,
            )
        }
    }

    @Test
    fun `items scrolled along stay between the see-through bars`() {
        val items = (1L..30L).map { Item(it, "Item $it", null, checked = false) }
        show(MainUiState(listId = 1, listName = "Groceries", items = items))

        composeRule.onNode(hasScrollToIndexAction()).performScrollToIndex(15)

        val topBar = composeRule.onNodeWithContentDescription("Open lists").fetchSemanticsNode().boundsInRoot
        val bottomBar = composeRule.onNodeWithText("Import from clipboard").fetchSemanticsNode().boundsInRoot
        val itemRow =
            SemanticsMatcher("an item row") {
                it.config.getOrNull(SemanticsProperties.TestTag)?.startsWith("item_") == true
            }
        val shown = composeRule.onAllNodes(itemRow).fetchSemanticsNodes().map { it.boundsInRoot }
        val visible = shown.filter { it.height > 0f }
        assertTrue(visible.isNotEmpty())
        assertTrue(visible.all { it.top >= topBar.bottom && it.bottom <= bottomBar.top })
    }

    @Test
    fun `shows the list name and every item with its comment as secondary text`() {
        show()

        composeRule.onNodeWithText("Groceries").assertIsDisplayed()
        composeRule.onNodeWithText("Milk").assertIsDisplayed()
        composeRule.onNodeWithText("2 L").assertIsDisplayed()
        composeRule.onNodeWithText("Eggs").assertIsDisplayed()
    }

    @Test
    fun `rows are at least 64dp high`() {
        show()

        composeRule.onNodeWithTag("item_1").assertHeightIsAtLeast(64.dp)
        composeRule.onNodeWithTag("item_2").assertHeightIsAtLeast(64.dp)
    }

    @Test
    fun `rows expose their checked state`() {
        show()

        composeRule.onNodeWithTag("item_1").assertIsOff()
        composeRule.onNodeWithTag("item_2").assertIsOn()
    }

    @Test
    fun `tapping the text of a row toggles that item`() {
        val toggled = mutableListOf<Item>()
        show(onToggle = { toggled += it })

        composeRule.onNodeWithText("Milk").performClick()
        composeRule.onNodeWithText("2 L").performClick()
        composeRule.onNodeWithText("Eggs").performClick()

        assertEquals(listOf(milk, milk, eggs), toggled)
    }

    @Test
    fun `the add button and the always visible import button call back`() {
        var added = 0
        var imported = 0
        show(onAdd = { added++ }, onImport = { imported++ })

        composeRule.onNodeWithContentDescription("Add item").performClick()
        composeRule.onNodeWithText("Import from clipboard").assertIsDisplayed().performClick()

        assertEquals(1, added)
        assertEquals(1, imported)
    }

    @Test
    fun `long pressing a row offers Edit for that item`() {
        val edited = mutableListOf<Item>()
        show(onEdit = { edited += it })

        composeRule.onNodeWithTag("item_2").performTouchInput { longClick() }
        composeRule.onNodeWithText("Edit").assertIsDisplayed().performClick()

        assertEquals(listOf(eggs), edited)
    }

    @Test
    fun `long pressing a row offers Delete for that item`() {
        val deleted = mutableListOf<Item>()
        show(onDelete = { deleted += it })

        composeRule.onNodeWithTag("item_1").performTouchInput { longClick() }
        composeRule.onNodeWithText("Delete").assertIsDisplayed().performClick()

        assertEquals(listOf(milk), deleted)
    }

    @Test
    fun `the overflow menu offers check all and uncheck all`() {
        var checkAll = 0
        var uncheckAll = 0
        show(onCheckAll = { checkAll++ }, onUncheckAll = { uncheckAll++ })

        composeRule.onNodeWithContentDescription("More options").performClick()
        composeRule.onNodeWithText("Check all").performClick()
        composeRule.onNodeWithContentDescription("More options").performClick()
        composeRule.onNodeWithText("Uncheck all").performClick()

        assertEquals(1, checkAll)
        assertEquals(1, uncheckAll)
    }

    @Test
    fun `with no lists an empty state invites creating the first list`() {
        var created = 0
        show(MainUiState.NoList, onCreateList = { created++ })

        composeRule.onNodeWithText("No lists yet").assertIsDisplayed()
        composeRule.onNodeWithText("Create a list").assertIsDisplayed().performClick()

        assertEquals(1, created)
    }

    @Test
    fun `with an active list there is no empty state`() {
        show()

        composeRule.onNodeWithText("No lists yet").assertDoesNotExist()
        composeRule.onNodeWithText("Create a list").assertDoesNotExist()
    }

    @Test
    fun `without an active list there is no overflow menu`() {
        show(MainUiState.NoList)

        composeRule.onNodeWithContentDescription("More options").assertDoesNotExist()
    }

    @Test
    fun `a long press does not toggle the item`() {
        val toggled = mutableListOf<Item>()
        show(onToggle = { toggled += it })

        composeRule.onNodeWithTag("item_1").performTouchInput { longClick() }

        assertEquals(emptyList<Item>(), toggled)
    }

    @Test
    fun `the import button is shown even when the list has no items`() {
        show(MainUiState(listId = 1, listName = "Empty", items = emptyList()))

        composeRule.onNodeWithText("Import from clipboard").assertIsDisplayed()
    }

    @Test
    fun `with no active list the import button is still shown and there is no add button`() {
        show(MainUiState(listId = null, listName = null, items = emptyList()))

        composeRule.onNodeWithText("Import from clipboard").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Add item").assertDoesNotExist()
    }

    private fun androidx.compose.ui.test.SemanticsNodeInteraction.assertDoesNotExist() = assertDoesNotExist()

    @Test
    fun `the open lists button calls back`() {
        var opened = 0
        show(onOpenPanel = { opened++ })

        composeRule.onNodeWithContentDescription("Open lists").performClick()

        assertEquals(1, opened)
    }

    // --- drag to reorder (FR-12) ---

    private val a = Item(1, "A", null, checked = false)
    private val b = Item(2, "B", null, checked = false)
    private val c = Item(3, "C", null, checked = false)
    private val d = Item(4, "D", null, checked = true)

    /** The distance from one row to the next: the height of a card and the gap under it. */
    private fun rowPitch(): Float {
        val tops =
            (1L..4L)
                .flatMap { composeRule.onAllNodesWithTag("item_$it").fetchSemanticsNodes() }
                .map { it.positionInRoot.y }
                .sorted()
        return tops[1] - tops[0]
    }

    private fun drag(
        id: Long,
        rows: Float,
    ) {
        val distance = rowPitch() * rows
        composeRule.onNode(hasTestTag("drag_handle_$id"), useUnmergedTree = true).performTouchInput {
            swipe(center, center + Offset(0f, distance), durationMillis = 600)
        }
        composeRule.waitForIdle()
    }

    private fun showList(
        vararg items: Item,
        onMove: (Int, Int) -> Unit,
    ) = show(MainUiState(1, "L", items.toList()), onMove = onMove)

    @Test
    fun `only unchecked items have a drag handle`() {
        showList(a, d, onMove = { _, _ -> })

        composeRule.onNode(hasTestTag("drag_handle_1"), useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNode(hasTestTag("drag_handle_4"), useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `dragging an item down past two others moves it to the third position`() {
        val moves = mutableListOf<Pair<Int, Int>>()
        showList(a, b, c, onMove = { from, to -> moves += from to to })

        drag(id = 1, rows = 2.5f)

        assertEquals(listOf(0 to 2), moves)
    }

    @Test
    fun `dragging an item up past two others moves it to the first position`() {
        val moves = mutableListOf<Pair<Int, Int>>()
        showList(a, b, c, onMove = { from, to -> moves += from to to })

        drag(id = 3, rows = -2.5f)

        assertEquals(listOf(2 to 0), moves)
    }

    @Test
    fun `a drag shorter than half a row does not move anything`() {
        val moves = mutableListOf<Pair<Int, Int>>()
        showList(a, b, c, onMove = { from, to -> moves += from to to })

        drag(id = 2, rows = 0.3f)

        assertEquals(emptyList<Pair<Int, Int>>(), moves)
    }

    @Test
    fun `an item cannot be dragged into the checked items`() {
        val moves = mutableListOf<Pair<Int, Int>>()
        showList(a, b, d, onMove = { from, to -> moves += from to to })

        drag(id = 1, rows = 5f)

        assertEquals(listOf(0 to 1), moves)
    }

    @Test
    fun `holding the handle before moving still drags the item and opens no menu`() {
        val moves = mutableListOf<Pair<Int, Int>>()
        showList(a, b, c, onMove = { from, to -> moves += from to to })
        val distance = rowPitch() * 1.5f

        composeRule.onNode(hasTestTag("drag_handle_2"), useUnmergedTree = true).performTouchInput {
            down(center)
            // Longer than a long press: a finger often rests on the handle before it moves.
            advanceEventTime(1_000)
            repeat(20) { moveBy(Offset(0f, distance / 20)) }
            up()
        }
        composeRule.waitForIdle()

        assertEquals(listOf(1 to 2), moves)
        composeRule.onNodeWithText("Edit").assertDoesNotExist()
    }

    @Test
    fun `a drag that starts beside the handle icon still moves the item`() {
        val moves = mutableListOf<Pair<Int, Int>>()
        showList(a, b, c, onMove = { from, to -> moves += from to to })
        val distance = rowPitch() * 1.5f

        composeRule.onNode(hasTestTag("drag_handle_1"), useUnmergedTree = true).performTouchInput {
            val start = Offset(-20.dp.toPx(), height + 8.dp.toPx())
            swipe(start, start + Offset(0f, distance), durationMillis = 600)
        }
        composeRule.waitForIdle()

        assertEquals(listOf(0 to 1), moves)
    }

    @Test
    fun `tapping the left part of a row with a handle still toggles it`() {
        val toggled = mutableListOf<Item>()
        show(state = MainUiState(1, "L", listOf(a, b)), onToggle = { toggled += it })

        composeRule.onNodeWithTag("item_1").performTouchInput { click(Offset(width * 0.6f, centerY)) }

        assertEquals(listOf(a), toggled)
    }

    @Test
    fun `a drag after the items have changed moves from the current position`() {
        val moves = mutableListOf<Pair<Int, Int>>()
        var state by mutableStateOf(MainUiState(1, "L", listOf(a, b, c)))
        composeRule.setContent {
            ListItNicerTheme {
                MainContent(state, {}, {}, {}, {}, {}, {}, {}, { from, to -> moves += from to to }, {})
            }
        }
        // The handle has been touched once before the items change.
        drag(id = 1, rows = 0.3f)
        state = state.copy(items = listOf(b, c, a))
        composeRule.waitForIdle()

        drag(id = 1, rows = -2.5f)

        assertEquals(listOf(2 to 0), moves)
    }

    @Test
    fun `share list is offered in the overflow menu`() {
        var shared = 0
        composeRule.setContent {
            ListItNicerTheme {
                MainContent(
                    MainUiState(1, "L", listOf(milk)),
                    {},
                    {},
                    {},
                    {},
                    {},
                    {},
                    {},
                    { _, _ -> },
                    {},
                    onShare = { shared++ },
                )
            }
        }

        composeRule.onNodeWithContentDescription("More options").performClick()
        composeRule.onNodeWithText("Share list").performClick()

        assertEquals(1, shared)
    }

    @Test
    fun `an empty list cannot be shared`() {
        show(MainUiState(1, "L", emptyList()))

        composeRule.onNodeWithContentDescription("More options").performClick()

        composeRule.onNodeWithText("Share list").assertIsNotEnabled()
    }
}
