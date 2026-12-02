package app.listitnicer.ui.main

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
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
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
// No screen size qualifier: under Robolectric a dialog holding a text field never goes idle at w411dp-h891dp.
@Config(qualifiers = "xxhdpi")
class MainScreenEmptyTest {
    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var db: AppDatabase

    @Before
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Unconfined)
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        val lists = ListRepository(db)
        val items = ItemRepository(db)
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
    }

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    @Test
    fun `the empty state button creates the first list and shows it`() {
        composeRule.onNodeWithText("Create a list").performClick()
        composeRule.onNodeWithTag("list_name").performTextInput("Groceries")
        composeRule.onNodeWithText("Create").performClick()

        composeRule.waitUntil(15_000) {
            composeRule.onAllNodesWithTag("list_name").fetchSemanticsNodes().isEmpty()
        }
        composeRule.waitUntil(15_000) {
            composeRule.onAllNodesWithContentDescriptionCount("Add item") > 0
        }
        composeRule.onNodeWithText("Groceries").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Add item").assertIsDisplayed()
    }

    private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.onAllNodesWithContentDescriptionCount(
        description: String,
    ) = onAllNodes(androidx.compose.ui.test.hasContentDescription(description)).fetchSemanticsNodes().size
}
