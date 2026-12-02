package app.listitnicer.ui.main

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.listitnicer.data.AppDatabase
import app.listitnicer.data.ImportRepository
import app.listitnicer.data.ItemRepository
import app.listitnicer.data.ListRepository
import app.listitnicer.ui.importer.ImportViewModel
import app.listitnicer.ui.item.ItemFormViewModel
import app.listitnicer.ui.panel.PanelViewModel
import app.listitnicer.ui.theme.ListItNicerTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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

/** FR-16: the clipboard is read only when the button is tapped. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class ClipboardImportTest {
    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var db: AppDatabase
    private lateinit var lists: ListRepository
    private var clipboard: String? = null
    private var reads = 0

    @Before
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Unconfined)
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        lists = ListRepository(db)
        val items = ItemRepository(db)
        composeRule.setContent {
            ListItNicerTheme {
                MainScreen(
                    MainViewModel(lists, items),
                    ItemFormViewModel(items),
                    PanelViewModel(lists),
                    ImportViewModel(lists, items, ImportRepository(db, lists, items)),
                    readClipboard = {
                        reads++
                        clipboard
                    },
                )
            }
        }
    }

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    private fun tapImport() = composeRule.onNodeWithText("Import from clipboard").performClick()

    @Test
    fun `the clipboard is not read until the button is tapped`() {
        clipboard = "listitnicer://import?v=1&d=abc"
        composeRule.waitForIdle()

        assertEquals(0, reads)
        composeRule.onNodeWithText("Import list").assertDoesNotExist()

        tapImport()

        assertEquals(1, reads)
        composeRule.onNodeWithText("Import list").assertIsDisplayed()
    }

    @Test
    fun `a link is found inside surrounding text`() {
        clipboard = "Look at this:\nlistitnicer://import?v=1&d=abc\nSee you"

        tapImport()

        composeRule.onNodeWithText("Import list").assertIsDisplayed()
    }

    @Test
    fun `text without a link says there is nothing to import and changes nothing`() {
        clipboard = "just some words"

        tapImport()

        composeRule.onNodeWithText("Nothing to import").assertIsDisplayed()
        composeRule.onNodeWithText("Import list").assertDoesNotExist()
        assertNull(runBlocking { lists.panel() }.active)
    }

    @Test
    fun `an empty clipboard says there is nothing to import`() {
        tapImport()

        composeRule.onNodeWithText("Nothing to import").assertIsDisplayed()
    }
}
