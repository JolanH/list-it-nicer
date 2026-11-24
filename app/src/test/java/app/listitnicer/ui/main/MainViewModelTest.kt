package app.listitnicer.ui.main

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.listitnicer.data.AppDatabase
import app.listitnicer.data.ItemRepository
import app.listitnicer.data.ListRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class MainViewModelTest {
    private lateinit var db: AppDatabase
    private lateinit var lists: ListRepository
    private lateinit var items: ItemRepository
    private lateinit var viewModel: MainViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Unconfined)
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        lists = ListRepository(db)
        items = ItemRepository(db)
        viewModel = MainViewModel(lists, items)
    }

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    private fun awaitState(predicate: (MainUiState) -> Boolean): MainUiState =
        runBlocking { withTimeout(5_000) { viewModel.uiState.first(predicate) } }

    @Test
    fun `with no lists there is no active list`() {
        val state = awaitState { true }

        assertNull(state.listId)
        assertNull(state.listName)
        assertEquals(emptyList<Any>(), state.items)
    }

    @Test
    fun `shows the active list with unchecked items first then checked items`() {
        val id =
            runBlocking {
                lists.createList("Groceries")!!.also {
                    items.add(it, "A", null)
                    items.add(it, "B", "c")
                    items.add(it, "C", null)
                }
            }
        runBlocking { items.setChecked(id, awaitState { it.items.size == 3 }.items[0].id, true) }

        val state = awaitState { s -> s.items.any { it.checked } }

        assertEquals("Groceries", state.listName)
        assertEquals(id, state.listId)
        assertEquals(listOf("B", "C", "A"), state.items.map { it.text })
    }

    @Test
    fun `toggle checks an unchecked item and unchecks a checked one`() {
        val id = runBlocking { lists.createList("L")!!.also { items.add(it, "A", null) } }
        val item = awaitState { it.items.size == 1 }.items.single()

        viewModel.toggle(item)
        assertEquals(true, awaitState { s -> s.items.singleOrNull()?.checked == true }.items.single().checked)

        viewModel.toggle(awaitState { it.items.singleOrNull()?.checked == true }.items.single())
        assertEquals(false, awaitState { s -> s.items.singleOrNull()?.checked == false }.items.single().checked)
        assertEquals(id, viewModel.uiState.value.listId)
    }

    @Test
    fun `follows the active list when it changes`() {
        runBlocking { lists.createList("First")!!.also { items.add(it, "A", null) } }
        runBlocking { lists.createList("Second") }

        val state = awaitState { it.listName == "Second" }

        assertEquals(emptyList<Any>(), state.items)
    }
}
