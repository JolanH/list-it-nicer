package app.listitnicer.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.listitnicer.domain.FoldOutcome
import app.listitnicer.domain.Item
import app.listitnicer.domain.SharedItem
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ItemRepositoryTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val dbName = "items-test-${System.nanoTime()}.db"
    private lateinit var db: AppDatabase
    private lateinit var lists: ListRepository
    private lateinit var repo: ItemRepository
    private var listId = 0L

    private fun open() {
        db = Room.databaseBuilder(context, AppDatabase::class.java, dbName).allowMainThreadQueries().build()
        lists = ListRepository(db)
        repo = ItemRepository(db)
    }

    @Before
    fun setUp() {
        open()
        listId = runBlocking { lists.createList("Groceries") }!!
    }

    @After
    fun tearDown() {
        db.close()
        context.deleteDatabase(dbName)
    }

    private fun items(id: Long = listId): List<Item> = runBlocking { repo.observeItems(id).first() }

    private fun texts(id: Long = listId) = items(id).map { it.text }

    private fun add(
        text: String,
        comment: String? = null,
    ) = runBlocking { repo.add(listId, text, comment) }

    private fun idOf(text: String) = items().first { it.text == text }.id

    // --- add / edit ---

    @Test
    fun `add appends unchecked items in order and they survive reopening`() {
        add("Milk", "2 L")
        add("Eggs")

        db.close()
        open()

        assertEquals(listOf("Milk", "Eggs"), texts())
        assertEquals(listOf("2 L", null), items().map { it.comment })
        assertEquals(listOf(false, false), items().map { it.checked })
    }

    @Test
    fun `add reports a fold into an existing checked item and changes nothing else`() {
        add("Milk")
        runBlocking { repo.setChecked(listId, idOf("Milk"), true) }

        val outcome = add("MILK", "bio") as FoldOutcome.Saved

        assertTrue(outcome.folded)
        assertTrue(outcome.itemChecked)
        assertEquals(listOf("Milk"), texts())
        assertEquals("bio", items().single().comment)
        assertTrue(items().single().checked)
    }

    @Test
    fun `add rejects blank text and a full list without writing`() {
        assertEquals(FoldOutcome.BlankText, add("  "))
        repeat(100) { add("item $it") }

        assertEquals(FoldOutcome.ListFull, add("one more"))
        assertEquals(100, items().size)
    }

    @Test
    fun `edit changes text and comment in place`() {
        add("Milk")
        add("Eggs")

        runBlocking { repo.edit(listId, idOf("Milk"), "Oat milk", "bio") }

        assertEquals(listOf("Oat milk", "Eggs"), texts())
        assertEquals("bio", items().first().comment)
    }

    @Test
    fun `edit colliding with another item folds into it and removes the edited item`() {
        add("Milk")
        add("Eggs", "x")

        val outcome = runBlocking { repo.edit(listId, idOf("Milk"), "eggs", "y") } as FoldOutcome.Saved

        assertTrue(outcome.folded)
        assertEquals(listOf("Eggs"), texts())
        assertEquals("x / y", items().single().comment)
    }

    @Test
    fun `items of different lists stay separate`() {
        add("Milk")
        val other = runBlocking { lists.createList("Other") }!!

        runBlocking { repo.add(other, "Bread", null) }

        assertEquals(listOf("Milk"), texts(listId))
        assertEquals(listOf("Bread"), texts(other))
    }

    // --- check, bulk, reorder ---

    @Test
    fun `check and uncheck keep the item order`() {
        add("A")
        add("B")
        add("C")

        runBlocking { repo.setChecked(listId, idOf("B"), true) }
        assertEquals(listOf("A", "B", "C"), texts())
        assertEquals(listOf(false, true, false), items().map { it.checked })

        runBlocking { repo.setChecked(listId, idOf("B"), false) }
        assertEquals(listOf(false, false, false), items().map { it.checked })
    }

    @Test
    fun `check all and uncheck all keep the item order`() {
        add("A")
        add("B")

        runBlocking { repo.setAllChecked(listId, true) }
        assertEquals(listOf(true, true), items().map { it.checked })

        runBlocking { repo.setAllChecked(listId, false) }
        assertEquals(listOf("A", "B"), texts())
        assertEquals(listOf(false, false), items().map { it.checked })
    }

    @Test
    fun `moving an unchecked item persists the new item order`() {
        add("A")
        add("B")
        add("C")
        runBlocking { repo.setChecked(listId, idOf("B"), true) }

        runBlocking { repo.moveUnchecked(listId, from = 0, to = 1) }

        assertEquals(listOf("C", "B", "A"), texts())
        assertEquals(listOf(false, true, false), items().map { it.checked })
    }

    // --- delete / undo ---

    @Test
    fun `delete removes the item and undo puts it back at its position`() {
        add("A")
        add("B")
        add("C")
        runBlocking { repo.setChecked(listId, idOf("B"), true) }
        val deleted = runBlocking { repo.delete(listId, idOf("B")) }

        assertEquals(listOf("A", "C"), texts())

        assertTrue(runBlocking { repo.undoDelete(listId, deleted!!) })

        assertEquals(listOf("A", "B", "C"), texts())
        assertTrue(items()[1].checked)
    }

    @Test
    fun `undo delete never overwrites an item added after the delete`() {
        add("A")
        add("B")
        val deleted = runBlocking { repo.delete(listId, idOf("B")) }
        add("C")

        assertTrue(runBlocking { repo.undoDelete(listId, deleted!!) })

        assertEquals(listOf("A", "B", "C"), texts())
        assertEquals(3, items().map { it.id }.distinct().size)
    }

    @Test
    fun `an id is never reused after its item was deleted`() {
        add("A")
        val first = idOf("A")
        runBlocking { repo.delete(listId, first) }

        add("B")

        assertNotEquals(first, idOf("B"))
    }

    @Test
    fun `undo delete is refused when the list has become full`() {
        add("A")
        val deleted = runBlocking { repo.delete(listId, idOf("A")) }
        repeat(100) { add("item $it") }

        assertFalse(runBlocking { repo.undoDelete(listId, deleted!!) })
        assertEquals(100, items().size)
    }

    @Test
    fun `delete of an unknown item returns null`() {
        assertNull(runBlocking { repo.delete(listId, 999) })
    }

    // --- merge ---

    @Test
    fun `merge adds absent items unchecked and leaves checked items alone`() {
        add("Milk")
        runBlocking { repo.setChecked(listId, idOf("Milk"), true) }

        val result = runBlocking { repo.merge(listId, listOf(SharedItem("milk", null), SharedItem("Eggs", "x"))) }

        assertEquals(1, result.newCount)
        assertEquals(1, result.alreadyPresent)
        assertEquals(listOf("Milk", "Eggs"), texts())
        assertEquals(listOf(true, false), items().map { it.checked })
        assertEquals(result.addedIds, listOf(idOf("Eggs")))
    }

    @Test
    fun `merging the same link twice adds nothing the second time`() {
        val link = listOf(SharedItem("Milk", null), SharedItem("Eggs", null))

        runBlocking { repo.merge(listId, link) }
        val second = runBlocking { repo.merge(listId, link) }

        assertEquals(0, second.newCount)
        assertEquals(listOf("Milk", "Eggs"), texts())
    }

    @Test
    fun `undo merge removes exactly the added items and keeps later changes`() {
        add("Milk")
        val result = runBlocking { repo.merge(listId, listOf(SharedItem("Eggs", null), SharedItem("Bread", null))) }
        runBlocking { repo.setChecked(listId, idOf("Milk"), true) }
        add("Later")

        runBlocking { repo.undoMerge(listId, result.addedIds) }

        assertEquals(listOf("Milk", "Later"), texts())
        assertTrue(items().first().checked)
    }

    @Test
    fun `merge respects the cap and reports what does not fit`() {
        repeat(99) { add("item $it") }

        val result = runBlocking { repo.merge(listId, listOf(SharedItem("a", null), SharedItem("b", null))) }

        assertEquals(100, items().size)
        assertEquals(1, result.newCount)
        assertEquals(1, result.wontFit)
        assertNotNull(items().firstOrNull { it.text == "a" })
    }
}
