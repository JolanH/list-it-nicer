package app.listitnicer.ui.main

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.listitnicer.data.AppDatabase
import app.listitnicer.data.ItemRepository
import app.listitnicer.data.ListRepository
import app.listitnicer.domain.DecodeResult
import app.listitnicer.domain.ShareLink
import app.listitnicer.domain.SharedItem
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

    private fun seed(vararg texts: String): Long =
        runBlocking { lists.createList("L")!!.also { id -> texts.forEach { items.add(id, it, null) } } }

    @Test
    fun `delete removes the item and undo puts it back at its position`() {
        seed("A", "B", "C")
        val b = awaitState { it.items.size == 3 }.items.first { it.text == "B" }

        val deleted = runBlocking { viewModel.delete(b) }
        assertEquals(listOf("A", "C"), awaitState { it.items.size == 2 }.items.map { it.text })

        runBlocking { viewModel.undoDelete(deleted!!) }
        assertEquals(listOf("A", "B", "C"), awaitState { it.items.size == 3 }.items.map { it.text })
    }

    @Test
    fun `delete with no active list does nothing`() {
        awaitState { true }

        assertNull(runBlocking { viewModel.delete(app.listitnicer.domain.Item(1, "x", null, false)) })
    }

    @Test
    fun `check all and uncheck all keep the item order`() {
        seed("A", "B", "C")
        awaitState { it.items.size == 3 }

        viewModel.setAllChecked(true)
        val checked = awaitState { s -> s.items.size == 3 && s.items.all { it.checked } }
        assertEquals(listOf("A", "B", "C"), checked.items.map { it.text })

        viewModel.setAllChecked(false)
        val unchecked = awaitState { s -> s.items.none { it.checked } }
        assertEquals(listOf("A", "B", "C"), unchecked.items.map { it.text })
    }

    @Test
    fun `moveUnchecked persists the new order`() {
        seed("A", "B", "C")
        awaitState { it.items.size == 3 }

        viewModel.moveUnchecked(from = 0, to = 2)

        assertEquals(
            listOf("B", "C", "A"),
            awaitState { s -> s.items.firstOrNull()?.text == "B" }.items.map { it.text },
        )
    }

    @Test
    fun `undo delete puts the item back in its own list after switching lists`() {
        val groceries = runBlocking { lists.createList("Groceries")!!.also { items.add(it, "Milk", null) } }
        val milk = awaitState { it.items.size == 1 }.items.single()
        val deleted = runBlocking { viewModel.delete(milk)!! }
        val hardware = runBlocking { lists.createList("Hardware")!! }
        awaitState { it.listId == hardware }

        runBlocking { viewModel.undoDelete(deleted) }

        assertEquals(listOf("Milk"), runBlocking { items.observeItems(groceries).first() }.map { it.text })
        assertEquals(emptyList<Any>(), runBlocking { items.observeItems(hardware).first() })
    }

    @Test
    fun `the share link carries the items in item order without checked state`() {
        val id = runBlocking { lists.createList("Groceries")!! }
        runBlocking {
            items.add(id, "A", null)
            items.add(id, "B", "c")
        }
        val a = awaitState { it.items.size == 2 }.items[0]
        runBlocking { items.setChecked(id, a.id, true) }
        awaitState { s -> s.items.map { it.text } == listOf("B", "A") }

        val link = runBlocking { viewModel.shareLink()!! }

        assertEquals(
            DecodeResult.Success(listOf(SharedItem("A", null), SharedItem("B", "c"))),
            ShareLink.decode(link),
        )
    }

    @Test
    fun `there is no share link without items`() {
        assertNull(runBlocking { viewModel.shareLink() })

        runBlocking { lists.createList("Empty") }
        awaitState { it.listId != null }

        assertNull(runBlocking { viewModel.shareLink() })
    }
}
