package app.listitnicer.ui.importer

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.listitnicer.data.AppDatabase
import app.listitnicer.data.ImportRepository
import app.listitnicer.data.ItemRepository
import app.listitnicer.data.ListRepository
import app.listitnicer.domain.ShareLink
import app.listitnicer.domain.SharedItem
import app.listitnicer.ui.item.ItemFormViewModel
import app.listitnicer.ui.main.MainScreen
import app.listitnicer.ui.main.MainViewModel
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
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** UJ-3 and UJ-4 through the real screens and database. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class ImportFlowTest {
    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var db: AppDatabase
    private lateinit var lists: ListRepository
    private lateinit var items: ItemRepository
    private var clipboard = ShareLink.encode(listOf(SharedItem("Milk", null), SharedItem("Eggs", null)))

    @Before
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Unconfined)
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        lists = ListRepository(db)
        items = ItemRepository(db)
        composeRule.setContent {
            ListItNicerTheme {
                MainScreen(
                    MainViewModel(lists, items),
                    ItemFormViewModel(items),
                    PanelViewModel(lists),
                    ImportViewModel(lists, items, ImportRepository(db, lists, items)),
                    readClipboard = { clipboard },
                )
            }
        }
    }

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    private fun waitForText(text: String) =
        composeRule.waitUntil(15_000) { composeRule.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty() }

    private fun panel() = runBlocking { lists.panel() }

    private fun texts(listId: Long) = runBlocking { items.observeItems(listId).first() }.map { it.text }

    private fun openImport() = composeRule.onNodeWithText("Import from clipboard").performClick()

    @Test
    fun `merge adds the missing items and Undo removes them again`() {
        val id = runBlocking { lists.createList("Groceries")!!.also { items.add(it, "milk", null) } }
        waitForText("milk")
        openImport()
        waitForText("1 new item, 1 already in the list")

        composeRule.onNodeWithText("Merge").performClick()

        waitForText("Eggs")
        assertEquals(listOf("milk", "Eggs"), texts(id))
        waitForText("1 item added")
        composeRule.onNodeWithText("Undo").performClick()

        composeRule.waitUntil(15_000) { texts(id) == listOf("milk") }
    }

    @Test
    fun `with no lists a new list is prefilled and Undo removes it`() {
        openImport()
        waitForText("2 new items, 0 already in the list")
        composeRule.onNodeWithTag("import_new_name").assertTextContains("Imported list – ", substring = true)

        composeRule.onNodeWithText("Merge").performClick()

        waitForText("Eggs")
        composeRule.onNodeWithText("Milk").assertIsDisplayed()
        composeRule.onNodeWithText("Undo").performClick()

        waitForText("No lists yet")
        assertNull(panel().active)
    }

    @Test
    fun `cancel changes nothing`() {
        openImport()
        waitForText("2 new items, 0 already in the list")

        composeRule.onNodeWithText("Cancel").performClick()

        waitForText("No lists yet")
        assertNull(panel().active)
    }

    @Test
    fun `a corrupt link shows an error and changes nothing`() {
        clipboard = "listitnicer://import?v=1&d=abc"

        openImport()

        waitForText("This link is damaged or incomplete. Nothing was changed.")
        composeRule.onNodeWithText("Cancel").performClick()
        waitForText("No lists yet")
        assertNull(panel().active)
    }
}
