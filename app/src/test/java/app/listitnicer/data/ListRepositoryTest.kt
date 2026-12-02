package app.listitnicer.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ListRepositoryTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val dbName = "repo-test-${System.nanoTime()}.db"
    private lateinit var db: AppDatabase
    private lateinit var repo: ListRepository

    private fun open() {
        db = Room.databaseBuilder(context, AppDatabase::class.java, dbName).allowMainThreadQueries().build()
        repo = ListRepository(db)
    }

    @Before
    fun setUp() = open()

    @After
    fun tearDown() {
        db.close()
        context.deleteDatabase(dbName)
    }

    private fun reopen() {
        db.close()
        open()
    }

    private fun panel() = runBlocking { repo.panel() }

    private fun names(summaries: List<ListSummary>) = summaries.map { it.name }

    private fun create(name: String) = runBlocking { repo.createList(name) }!!

    // --- persistence ---

    @Test
    fun `lists and items survive reopening the database`() =
        runBlocking {
            val id = create("Groceries")
            db.itemDao().insertAll(
                listOf(
                    ItemEntity(listId = id, position = 0, text = "Milk", comment = "2 L", checked = false),
                    ItemEntity(listId = id, position = 1, text = "Eggs", comment = null, checked = true),
                ),
            )

            reopen()

            val items = db.itemDao().forList(id)
            assertEquals(listOf("Milk", "Eggs"), items.map { it.text })
            assertEquals(listOf(0, 1), items.map { it.position })
            assertEquals(listOf("2 L", null), items.map { it.comment })
            assertEquals(listOf(false, true), items.map { it.checked })
            assertEquals("Groceries", panel().active?.name)
        }

    @Test
    fun `the active list pointer survives reopening`() {
        val first = create("A")
        create("B")
        runBlocking { repo.setActive(first) }

        reopen()

        assertEquals(first, panel().active?.id)
    }

    @Test
    fun `panel order survives reopening`() {
        create("A")
        create("B")
        create("C")
        val others = panel().others
        runBlocking { repo.reorderPanel(others.reversed().map { it.id }) }

        reopen()

        assertEquals(names(others.reversed()), names(panel().others))
    }

    // --- create and panel order ---

    @Test
    fun `a new list becomes active`() {
        val id = create("Groceries")

        assertEquals(ListSummary(id, "Groceries"), panel().active)
        assertEquals(emptyList<ListSummary>(), panel().others)
    }

    @Test
    fun `create trims the name and rejects an empty one`() {
        assertNull(runBlocking { repo.createList("   ") })
        assertNull(panel().active)

        create("  Trim me ")

        assertEquals("Trim me", panel().active?.name)
    }

    @Test
    fun `duplicate names are allowed`() {
        create("Same")
        create("Same")

        assertEquals(listOf("Same"), names(panel().others))
        assertEquals("Same", panel().active?.name)
    }

    @Test
    fun `panel order is newest first and excludes the active list`() {
        create("A")
        create("B")
        create("C")

        assertEquals("C", panel().active?.name)
        assertEquals(listOf("B", "A"), names(panel().others))
    }

    @Test
    fun `activating a list sends the previous active list to the first slot`() {
        val a = create("A")
        create("B")
        create("C")

        runBlocking { repo.setActive(a) }

        assertEquals("A", panel().active?.name)
        assertEquals(listOf("C", "B"), names(panel().others))
    }

    @Test
    fun `activating the active list changes nothing`() {
        val a = create("A")
        create("B")
        val b = panel().active!!.id
        val before = panel()

        runBlocking { repo.setActive(b) }

        assertEquals(before, panel())
        assertNotEquals(a, b)
    }

    @Test
    fun `manual reorder is kept and new lists still go first`() {
        create("A")
        create("B")
        create("C")
        val byName = panel().others.associateBy { it.name }
        runBlocking { repo.reorderPanel(listOf(byName.getValue("A").id, byName.getValue("B").id)) }

        assertEquals(listOf("A", "B"), names(panel().others))

        create("D")

        assertEquals("D", panel().active?.name)
        assertEquals(listOf("C", "A", "B"), names(panel().others))
    }

    // --- rename ---

    @Test
    fun `rename changes the name of any list and rejects an empty name`() {
        val a = create("A")
        val b = create("B")

        assertEquals(true, runBlocking { repo.renameList(a, " Renamed ") })
        assertFalse(runBlocking { repo.renameList(b, "  ") })

        assertEquals(listOf("Renamed"), names(panel().others))
        assertEquals("B", panel().active?.name)
    }

    @Test
    fun `rename of an unknown list is refused`() {
        assertFalse(runBlocking { repo.renameList(999, "x") })
    }

    // --- clone ---

    @Test
    fun `clone copies the items with order checked state and comment and is not activated`() {
        val source = create("Groceries")
        runBlocking {
            db.itemDao().insertAll(
                listOf(
                    ItemEntity(listId = source, position = 0, text = "Milk", comment = "2 L", checked = true),
                    ItemEntity(listId = source, position = 1, text = "Eggs", comment = null, checked = false),
                ),
            )
        }
        create("Other")

        val cloneId = runBlocking { repo.cloneList(source) { "$it (copy)" } }!!

        assertEquals("Other", panel().active?.name)
        assertEquals(listOf("Groceries (copy)", "Groceries"), names(panel().others))
        assertEquals(cloneId, panel().others.first().id)
        val copied = runBlocking { db.itemDao().forList(cloneId) }
        assertEquals(listOf("Milk", "Eggs"), copied.map { it.text })
        assertEquals(listOf(true, false), copied.map { it.checked })
        assertEquals(listOf("2 L", null), copied.map { it.comment })
        assertEquals(2, runBlocking { db.itemDao().forList(source) }.size)
    }

    @Test
    fun `clone of an unknown list returns null`() {
        assertNull(runBlocking { repo.cloneList(999) { it } })
    }

    // --- delete and undo ---

    @Test
    fun `deleting a non active list removes it and its items`() {
        val a = create("A")
        create("B")
        runBlocking {
            db.itemDao().insertAll(
                listOf(ItemEntity(listId = a, position = 0, text = "x", comment = null, checked = false)),
            )
        }

        runBlocking { repo.deleteList(a) }

        assertEquals("B", panel().active?.name)
        assertEquals(emptyList<ListSummary>(), panel().others)
        assertEquals(emptyList<ItemEntity>(), runBlocking { db.itemDao().forList(a) })
    }

    @Test
    fun `deleting the active list activates the first list in panel order`() {
        create("A")
        create("B")
        val c = create("C")

        runBlocking { repo.deleteList(c) }

        assertEquals("B", panel().active?.name)
        assertEquals(listOf("A"), names(panel().others))
    }

    @Test
    fun `deleting the last list leaves no active list`() {
        val a = create("A")

        runBlocking { repo.deleteList(a) }

        assertNull(panel().active)
        assertEquals(emptyList<ListSummary>(), panel().others)
    }

    @Test
    fun `deleting an unknown list returns null`() {
        assertNull(runBlocking { repo.deleteList(999) })
    }

    @Test
    fun `undo restores a deleted active list with its items and makes it active again`() {
        create("A")
        val b = create("B")
        runBlocking {
            db.itemDao().insertAll(
                listOf(
                    ItemEntity(listId = b, position = 0, text = "Milk", comment = "c", checked = true),
                    ItemEntity(listId = b, position = 1, text = "Eggs", comment = null, checked = false),
                ),
            )
        }
        val before = panel()
        val deleted = runBlocking { repo.deleteList(b) }
        assertNotNull(deleted)

        runBlocking { repo.undoDelete(deleted!!) }

        assertEquals(before, panel())
        val items = runBlocking { db.itemDao().forList(b) }
        assertEquals(listOf("Milk", "Eggs"), items.map { it.text })
        assertEquals(listOf(true, false), items.map { it.checked })
    }

    @Test
    fun `undo restores a deleted non active list in its panel slot`() {
        val a = create("A")
        create("B")
        create("C")
        val before = panel()

        val deleted = runBlocking { repo.deleteList(a) }
        runBlocking { repo.undoDelete(deleted!!) }

        assertEquals(before, panel())
    }

    @Test
    fun `undo after deleting the only list brings it back as the active list`() {
        val a = create("A")

        val deleted = runBlocking { repo.deleteList(a) }
        runBlocking { repo.undoDelete(deleted!!) }

        assertEquals(a, panel().active?.id)
    }

    @Test
    fun `observe emits the current panel`() =
        runBlocking {
            create("A")

            assertEquals("A", repo.observePanel().first().active?.name)
        }
}
