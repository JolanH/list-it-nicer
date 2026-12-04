package app.listitnicer.ui.main

import android.content.Context
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.core.content.IntentCompat
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.listitnicer.data.AppDatabase
import app.listitnicer.data.ImportRepository
import app.listitnicer.data.ItemRepository
import app.listitnicer.data.ListRepository
import app.listitnicer.domain.DecodeResult
import app.listitnicer.domain.ShareLink
import app.listitnicer.domain.SharedItem
import app.listitnicer.ui.importer.ImportViewModel
import app.listitnicer.ui.item.ItemFormViewModel
import app.listitnicer.ui.panel.PanelViewModel
import app.listitnicer.ui.theme.ListItNicerTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.random.Random

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
// Native graphics: in legacy mode taps on the open Lists Panel land on the scrim behind it.
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// No screen size qualifier: under Robolectric a dialog holding a text field never goes idle at w411dp-h891dp.
@Config(qualifiers = "xxhdpi")
class MainScreenTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var db: AppDatabase
    private lateinit var lists: ListRepository
    private lateinit var items: ItemRepository
    private var listId = 0L

    @Before
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Unconfined)
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        lists = ListRepository(db)
        items = ItemRepository(db)
        listId = runBlocking { lists.createList("Groceries")!! }
        composeRule.setContent {
            ListItNicerTheme {
                MainScreen(
                    MainViewModel(lists, items),
                    ItemFormViewModel(items),
                    PanelViewModel(lists),
                    ImportViewModel(lists, items, ImportRepository(db, lists, items)),
                )
            }
        }
        composeRule.waitUntil(15_000) {
            composeRule.onAllNodesWithContentDescription("Add item").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    private fun waitForText(text: String) =
        composeRule.waitUntil(15_000) { composeRule.onAllNodesWithTextCount(text) > 0 }

    private fun waitForFormClosed() =
        composeRule.waitUntil(15_000) {
            composeRule.onAllNodesWithTag("item_text").fetchSemanticsNodes().isEmpty()
        }

    private fun waitForEmptyTextField() =
        composeRule.waitUntil(15_000) {
            val node = composeRule.onNodeWithTag("item_text").fetchSemanticsNode()
            node.config[SemanticsProperties.EditableText].text.isEmpty()
        }

    private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.onAllNodesWithTextCount(text: String) =
        onAllNodes(androidx.compose.ui.test.hasText(text)).fetchSemanticsNodes().size

    @Test
    fun `add opens the form and save adds the item to the list`() {
        composeRule.onNodeWithContentDescription("Add item").performClick()
        composeRule.onNodeWithTag("item_text").performTextInput("Milk")
        composeRule.onNodeWithText("Save").performClick()

        waitForFormClosed()
        waitForText("Milk")
        composeRule.onNodeWithText("Milk").assertIsDisplayed()
    }

    @Test
    fun `save and add another keeps the form open with empty fields`() {
        composeRule.onNodeWithContentDescription("Add item").performClick()
        composeRule.onNodeWithTag("item_text").performTextInput("Milk")
        composeRule.onNodeWithText("Save and add another").performClick()
        waitForEmptyTextField()
        composeRule.onNodeWithTag("item_text").performTextInput("Eggs")
        composeRule.onNodeWithText("Save").performClick()

        waitForFormClosed()
        waitForText("Eggs")
        composeRule.onNodeWithText("Milk").assertIsDisplayed()
        composeRule.onNodeWithText("Eggs").assertIsDisplayed()
    }

    @Test
    fun `saving blank text keeps the form open with an error`() {
        composeRule.onNodeWithContentDescription("Add item").performClick()
        composeRule.onNodeWithText("Save").performClick()

        waitForText("Enter an item name")
        composeRule.onNodeWithText("Enter an item name").assertIsDisplayed()
        composeRule.onNodeWithTag("item_text").assertIsDisplayed()
    }

    @Test
    fun `adding an existing item closes the form and tells whether it is checked`() {
        runBlocking { items.add(listId, "Milk", null) }
        waitForText("Milk")
        composeRule.onNodeWithTag("item_${runBlocking { firstId() }}").performClick()
        composeRule.onNodeWithContentDescription("Add item").performClick()
        composeRule.onNodeWithTag("item_text").performTextInput("milk")
        composeRule.onNodeWithText("Save").performClick()

        waitForText("Already in the list (checked)")
        composeRule.onNodeWithText("Already in the list (checked)").assertIsDisplayed()
    }

    @Test
    fun `cancel returns to the list without adding`() {
        composeRule.onNodeWithContentDescription("Add item").performClick()
        composeRule.onNodeWithTag("item_text").performTextInput("Milk")
        composeRule.onNodeWithText("Cancel").performClick()

        composeRule.onNodeWithTag("item_text").assertDoesNotExist()
        composeRule.onNodeWithText("Milk").assertDoesNotExist()
    }

    @Test
    fun `long press then Edit changes the item`() {
        runBlocking { items.add(listId, "Milk", null) }
        waitForText("Milk")
        val id = runBlocking { firstId() }

        composeRule.onNodeWithTag("item_$id").performTouchInput { longClick() }
        composeRule.onNodeWithText("Edit").performClick()
        composeRule.onNodeWithTag("item_text").performTextReplacement("Oat milk")
        composeRule.onNodeWithText("Save").performClick()

        waitForFormClosed()
        waitForText("Oat milk")
        composeRule.onNodeWithText("Oat milk").assertIsDisplayed()
        composeRule.onNodeWithText("Milk").assertDoesNotExist()
    }

    private suspend fun firstId() = items.observeItems(listId).first().first().id

    @Test
    fun `delete removes the item and the Undo action brings it back`() {
        runBlocking {
            items.add(listId, "A", null)
            items.add(listId, "B", null)
        }
        waitForText("B")
        val b = runBlocking { items.observeItems(listId).first().first { it.text == "B" }.id }

        composeRule.onNodeWithTag("item_$b").performTouchInput { longClick() }
        composeRule.onNodeWithText("Delete").performClick()

        waitForText("Item deleted")
        composeRule.onNodeWithText("B").assertDoesNotExist()

        composeRule.onNodeWithText("Undo").performClick()

        waitForText("B")
        composeRule.onNodeWithText("B").assertIsDisplayed()
        assertEquals(listOf("A", "B"), runBlocking { items.observeItems(listId).first() }.map { it.text })
    }

    @Test
    fun `check all from the overflow menu checks every item`() {
        runBlocking {
            items.add(listId, "A", null)
            items.add(listId, "B", null)
        }
        waitForText("B")

        composeRule.onNodeWithContentDescription("More options").performClick()
        composeRule.onNodeWithText("Check all").performClick()

        composeRule.waitUntil(15_000) {
            runBlocking { items.observeItems(listId).first() }.all { it.checked }
        }
        assertEquals(listOf("A", "B"), runBlocking { items.observeItems(listId).first() }.map { it.text })
    }

    @Test
    fun `the panel lists the lists and creating one makes it active and closes the panel`() {
        composeRule.onNodeWithContentDescription("Open lists").performClick()
        composeRule.onNodeWithText("New list").performClick()
        composeRule.onNodeWithTag("list_name").performTextInput("Hardware")
        composeRule.onNodeWithText("Create").performClick()

        waitForText("Hardware")
        composeRule.waitUntil(15_000) {
            composeRule.onAllNodesWithTag("list_name").fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithText("Hardware").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Add item").assertIsDisplayed()
    }

    @Test
    fun `tapping another list in the panel switches to it`() {
        runBlocking { lists.createList("Hardware") }
        composeRule.waitUntil(15_000) {
            composeRule.onAllNodesWithTextCount("Hardware") > 0
        }
        composeRule.onNodeWithContentDescription("Open lists").performClick()
        composeRule.onNodeWithText("Groceries").assertIsDisplayed()
        composeRule.onNodeWithText("Groceries").performClick()

        composeRule.waitUntil(15_000) { composeRule.onAllNodesWithTextCount("New list") == 0 }
        // The switch is written off the main thread, so the panel can close before the title changes.
        composeRule.waitUntil(15_000) { composeRule.onAllNodesWithTextCount("Hardware") == 0 }
        composeRule.onNodeWithText("Hardware").assertDoesNotExist()
        composeRule.onNodeWithText("Groceries").assertIsDisplayed()
    }

    @Test
    fun `back closes the open panel`() {
        composeRule.onNodeWithContentDescription("Open lists").performClick()
        composeRule.onNodeWithText("New list").assertIsDisplayed()

        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }

        composeRule.waitUntil(15_000) { composeRule.onAllNodesWithTextCount("New list") == 0 }
        assertFalse(composeRule.activity.isFinishing)
    }

    private fun openOptions(
        list: String,
        action: String,
    ) {
        composeRule.onNodeWithContentDescription("Open lists").performClick()
        composeRule.onNodeWithContentDescription("Options for $list").performClick()
        composeRule.onNodeWithText(action).performClick()
    }

    private fun panelNames() =
        runBlocking { lists.panel() }.let { listOfNotNull(it.active) + it.others }.map { it.name }

    @Test
    fun `rename from the panel changes the list name`() {
        openOptions("Groceries", "Rename")
        composeRule.onNodeWithTag("list_name").performTextReplacement("Market")
        composeRule.onNodeWithText("Save").performClick()

        composeRule.waitUntil(15_000) { panelNames() == listOf("Market") }
        composeRule.waitUntil(15_000) {
            composeRule.onAllNodesWithTag("list_name").fetchSemanticsNodes().isEmpty()
        }
    }

    @Test
    fun `clone from the panel adds a copy and keeps the active list`() {
        openOptions("Groceries", "Clone")

        waitForText("Groceries (copy)")
        assertEquals(listOf("Groceries", "Groceries (copy)"), panelNames())
    }

    @Test
    fun `cancelling the delete confirmation keeps the list`() {
        openOptions("Groceries", "Delete")
        composeRule.onNodeWithText("Cancel").performClick()

        composeRule.onNodeWithText("Delete list?").assertDoesNotExist()
        assertEquals(listOf("Groceries"), panelNames())
    }

    @Test
    fun `confirming delete removes the list and Undo brings it back with its items`() {
        runBlocking { items.add(listId, "Milk", null) }
        waitForText("Milk")

        openOptions("Groceries", "Delete")
        assertEquals(listOf("Groceries"), panelNames())
        composeRule.onNodeWithText("Delete").performClick()

        waitForText("List deleted")
        waitForText("No lists yet")
        composeRule.onNodeWithText("Undo").performClick()

        waitForText("Milk")
        assertEquals(listOf("Groceries"), panelNames())
    }

    @Test
    fun `dragging a list in the panel keeps the new order`() {
        runBlocking { listOf("A", "B", "Current").forEach { lists.createList(it) } }
        waitForText("Current")
        composeRule.onNodeWithContentDescription("Open lists").performClick()
        val first = runBlocking { lists.panel() }.others.first()
        val rowHeight = composeRule.onNodeWithText(first.name).fetchSemanticsNode().size.height

        composeRule.onNode(hasTestTag("list_drag_handle_${first.id}"), useUnmergedTree = true).performTouchInput {
            swipe(center, center + Offset(0f, rowHeight * 1.5f), durationMillis = 600)
        }

        composeRule.waitUntil(15_000) { panelNames() == listOf("Current", "A", "B", "Groceries") }
    }

    private fun chooseShare() {
        composeRule.onNodeWithContentDescription("More options").performClick()
        composeRule.onNodeWithText("Share list").performClick()
    }

    private fun startedShareText(): String? {
        val chooser = shadowOf(composeRule.activity).peekNextStartedActivity() ?: return null
        val send = IntentCompat.getParcelableExtra(chooser, Intent.EXTRA_INTENT, Intent::class.java)
        return send?.getStringExtra(Intent.EXTRA_TEXT)
    }

    @Test
    fun `sharing opens the share sheet with the message and the link`() {
        runBlocking { items.add(listId, "Milk", null) }
        waitForText("Milk")

        chooseShare()

        composeRule.waitUntil(15_000) { startedShareText() != null }
        val lines = startedShareText()!!.lines()
        assertEquals(2, lines.size)
        assertEquals(DecodeResult.Success(listOf(SharedItem("Milk", null))), ShareLink.decode(lines[1]))
    }

    /** Random text does not compress, so 100 such Items give a link well over the limit. */
    private fun addItemsTooBigForOneMessage() {
        val random = Random(7)
        val many = List(100) { SharedItem(List(60) { ('a'..'z').random(random) }.joinToString(""), null) }
        runBlocking { items.merge(listId, many) }
        waitForText(many.first().text)
    }

    @Test
    fun `a long link warns first and cancel shares nothing`() {
        addItemsTooBigForOneMessage()

        chooseShare()
        waitForText("Long link")
        composeRule.onNodeWithText("Cancel").performClick()

        composeRule.onNodeWithText("Long link").assertDoesNotExist()
        assertNull(startedShareText())
    }

    @Test
    fun `a long link can be shared anyway`() {
        addItemsTooBigForOneMessage()

        chooseShare()
        waitForText("Long link")
        composeRule.onNodeWithText("Share anyway").performClick()

        composeRule.waitUntil(15_000) { startedShareText() != null }
        assertTrue(ShareLink.isTooLong(startedShareText()!!.lines()[1]))
    }
}
