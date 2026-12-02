package app.listitnicer.ui.panel

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.listitnicer.data.AppDatabase
import app.listitnicer.data.ListRepository
import app.listitnicer.data.PanelState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class PanelViewModelTest {
    private lateinit var db: AppDatabase
    private lateinit var viewModel: PanelViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Unconfined)
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        viewModel = PanelViewModel(ListRepository(db))
    }

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    private fun awaitPanel(predicate: (PanelState) -> Boolean): PanelState =
        runBlocking { withTimeout(5_000) { viewModel.panel.first(predicate) } }

    @Test
    fun `with no lists the panel is empty`() {
        val panel = awaitPanel { true }

        assertNull(panel.active)
        assertEquals(emptyList<Any>(), panel.others)
    }

    @Test
    fun `create makes the new list active and the previous one goes first in the panel`() {
        assertTrue(runBlocking { viewModel.create("Groceries") })
        assertTrue(runBlocking { viewModel.create("Hardware") })

        val panel = awaitPanel { it.active?.name == "Hardware" }

        assertEquals(listOf("Groceries"), panel.others.map { it.name })
    }

    @Test
    fun `create rejects an empty name`() {
        assertFalse(runBlocking { viewModel.create("  ") })
        assertNull(awaitPanel { true }.active)
    }

    @Test
    fun `duplicate names are allowed`() {
        assertTrue(runBlocking { viewModel.create("Same") })
        assertTrue(runBlocking { viewModel.create("Same") })

        assertEquals(1, awaitPanel { it.active != null && it.others.isNotEmpty() }.others.size)
    }

    @Test
    fun `activate switches the active list`() {
        runBlocking {
            viewModel.create("Groceries")
            viewModel.create("Hardware")
        }
        val groceries = awaitPanel { it.others.isNotEmpty() }.others.single()

        viewModel.activate(groceries.id)

        val panel = awaitPanel { it.active?.name == "Groceries" }
        assertEquals(listOf("Hardware"), panel.others.map { it.name })
    }

    @Test
    fun `rename changes the name and rejects an empty one`() {
        runBlocking { viewModel.create("Groceries") }
        val id = awaitPanel { it.active != null }.active!!.id

        assertFalse(runBlocking { viewModel.rename(id, "  ") })
        assertTrue(runBlocking { viewModel.rename(id, "Market") })

        awaitPanel { it.active?.name == "Market" }
    }

    @Test
    fun `clone adds a copy first in panel order without activating it`() {
        runBlocking {
            viewModel.create("Groceries")
            viewModel.create("Hardware")
        }
        val groceries = awaitPanel { it.others.isNotEmpty() }.others.single()

        viewModel.clone(groceries.id) { "$it (copie)" }

        val panel = awaitPanel { it.others.size == 2 }
        assertEquals("Hardware", panel.active?.name)
        assertEquals(listOf("Groceries (copie)", "Groceries"), panel.others.map { it.name })
    }

    @Test
    fun `delete removes the list and undo restores it as active`() {
        runBlocking {
            viewModel.create("Groceries")
            viewModel.create("Hardware")
        }
        val hardware = awaitPanel { it.others.isNotEmpty() }.active!!

        val deleted = runBlocking { viewModel.delete(hardware.id)!! }
        awaitPanel { it.active?.name == "Groceries" && it.others.isEmpty() }
        runBlocking { viewModel.undoDelete(deleted) }

        awaitPanel { it.active?.name == "Hardware" && it.others.size == 1 }
    }

    @Test
    fun `move stores a manual panel order`() {
        runBlocking { listOf("A", "B", "C", "Active").forEach { viewModel.create(it) } }
        assertEquals(listOf("C", "B", "A"), awaitPanel { it.others.size == 3 }.others.map { it.name })

        viewModel.move(from = 0, to = 2)

        awaitPanel { panel -> panel.others.map { it.name } == listOf("B", "A", "C") }
    }

    @Test
    fun `move ignores positions outside the panel`() {
        runBlocking { listOf("A", "Active").forEach { viewModel.create(it) } }

        viewModel.move(from = 0, to = 5)

        assertEquals(listOf("A"), awaitPanel { it.others.isNotEmpty() }.others.map { it.name })
    }
}
