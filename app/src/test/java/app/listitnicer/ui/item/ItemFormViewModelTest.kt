package app.listitnicer.ui.item

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.listitnicer.data.AppDatabase
import app.listitnicer.data.ItemRepository
import app.listitnicer.data.ListRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ItemFormViewModelTest {
    private lateinit var db: AppDatabase
    private lateinit var items: ItemRepository
    private lateinit var viewModel: ItemFormViewModel
    private var listId = 0L

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        items = ItemRepository(db)
        viewModel = ItemFormViewModel(items)
        listId = runBlocking { ListRepository(db).createList("L")!! }
    }

    @After
    fun tearDown() = db.close()

    private fun texts() = runBlocking { items.observeItems(listId).first() }.map { it.text }

    @Test
    fun `add saves a new item`() {
        assertEquals(ItemFeedback.Saved, runBlocking { viewModel.add(listId, "Milk", "2 L") })
        assertEquals(listOf("Milk"), texts())
    }

    @Test
    fun `add of an existing key reports the fold and the checked state`() {
        runBlocking { viewModel.add(listId, "Milk", null) }
        val id = runBlocking { items.observeItems(listId).first() }.single().id
        runBlocking { items.setChecked(listId, id, true) }

        assertEquals(ItemFeedback.Folded(true), runBlocking { viewModel.add(listId, "MILK", null) })
        assertEquals(listOf("Milk"), texts())
    }

    @Test
    fun `add rejects blank text`() {
        assertEquals(ItemFeedback.BlankText, runBlocking { viewModel.add(listId, " ", null) })
    }

    @Test
    fun `add reports a full list`() {
        repeat(100) { runBlocking { viewModel.add(listId, "item $it", null) } }

        assertEquals(ItemFeedback.ListFull, runBlocking { viewModel.add(listId, "one more", null) })
    }

    @Test
    fun `edit changes the item and a collision folds`() {
        runBlocking {
            viewModel.add(listId, "Milk", null)
            viewModel.add(listId, "Eggs", null)
        }
        val milk = runBlocking { items.observeItems(listId).first() }.first { it.text == "Milk" }

        assertEquals(ItemFeedback.Saved, runBlocking { viewModel.edit(listId, milk.id, "Oat milk", null) })
        assertEquals(listOf("Oat milk", "Eggs"), texts())
        assertEquals(ItemFeedback.Folded(false), runBlocking { viewModel.edit(listId, milk.id, "eggs", null) })
        assertEquals(listOf("Eggs"), texts())
    }
}
