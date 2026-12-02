package app.listitnicer.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.listitnicer.domain.SharedItem
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ImportRepositoryTest {
    private lateinit var db: AppDatabase
    private lateinit var lists: ListRepository
    private lateinit var items: ItemRepository
    private lateinit var repo: ImportRepository

    private val incoming = listOf(SharedItem("Milk", null), SharedItem("Eggs", "bio"))

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        lists = ListRepository(db)
        items = ItemRepository(db)
        repo = ImportRepository(db, lists, items)
    }

    @After
    fun tearDown() = db.close()

    private fun texts(listId: Long) = runBlocking { items.observeItems(listId).first() }.map { it.text }

    private fun panel() = runBlocking { lists.panel() }

    private fun listWith(
        name: String,
        vararg texts: String,
    ) = runBlocking { lists.createList(name)!!.also { id -> texts.forEach { items.add(id, it, null) } } }

    @Test
    fun `merging into another list adds the missing items and makes it active`() {
        val target = listWith("Groceries", "milk")
        listWith("Hardware")

        val applied = runBlocking { repo.merge(MergeTarget.Existing(target), incoming)!! }

        assertEquals(listOf("milk", "Eggs"), texts(target))
        assertEquals(1, applied.addedIds.size)
        assertEquals(target, panel().active?.id)
    }

    @Test
    fun `merging into a new list creates it and makes it active`() {
        listWith("Groceries")

        val applied = runBlocking { repo.merge(MergeTarget.New(" Party "), incoming)!! }

        assertEquals("Party", panel().active?.name)
        assertEquals(listOf("Milk", "Eggs"), texts(applied.listId))
    }

    @Test
    fun `a blank new name or a missing list changes nothing`() {
        val id = listWith("Groceries", "A")

        assertNull(runBlocking { repo.merge(MergeTarget.New("  "), incoming) })
        assertNull(runBlocking { repo.merge(MergeTarget.Existing(999), incoming) })

        assertEquals(listOf("A"), texts(id))
        assertEquals(emptyList<Any>(), panel().others)
    }

    @Test
    fun `undo removes exactly the added items and keeps other changes`() {
        val id = listWith("Groceries", "milk")
        val applied = runBlocking { repo.merge(MergeTarget.Existing(id), incoming)!! }
        runBlocking { items.add(id, "Bread", null) }

        runBlocking { repo.undo(applied) }

        assertEquals(listOf("milk", "Bread"), texts(id))
    }

    @Test
    fun `undo removes a list the merge created and the previous list is active again`() {
        val previous = listWith("Groceries")
        val applied = runBlocking { repo.merge(MergeTarget.New("Party"), incoming)!! }

        runBlocking { repo.undo(applied) }

        assertEquals(previous, panel().active?.id)
        assertEquals(emptyList<Any>(), panel().others)
    }

    @Test
    fun `merging the same items twice adds nothing the second time`() {
        val id = listWith("Groceries")
        runBlocking { repo.merge(MergeTarget.Existing(id), incoming) }

        val second = runBlocking { repo.merge(MergeTarget.Existing(id), incoming)!! }

        assertEquals(emptyList<Long>(), second.addedIds)
        assertEquals(listOf("Milk", "Eggs"), texts(id))
    }
}
