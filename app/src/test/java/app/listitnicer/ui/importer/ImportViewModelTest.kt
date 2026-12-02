package app.listitnicer.ui.importer

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.listitnicer.data.AppDatabase
import app.listitnicer.data.ImportRepository
import app.listitnicer.data.ItemRepository
import app.listitnicer.data.ListRepository
import app.listitnicer.domain.ShareLink
import app.listitnicer.domain.ShareLinkError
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class ImportViewModelTest {
    private lateinit var db: AppDatabase
    private lateinit var lists: ListRepository
    private lateinit var items: ItemRepository
    private lateinit var viewModel: ImportViewModel

    private val link = ShareLink.encode(listOf(SharedItem("Milk", null), SharedItem("Eggs", null)))

    @Before
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Unconfined)
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        lists = ListRepository(db)
        items = ItemRepository(db)
        viewModel = ImportViewModel(lists, items, ImportRepository(db, lists, items))
    }

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    private fun awaitReady(predicate: (ImportUiState.Ready) -> Boolean = { true }): ImportUiState.Ready =
        runBlocking {
            withTimeout(5_000) {
                viewModel.uiState.first { it is ImportUiState.Ready && predicate(it) } as ImportUiState.Ready
            }
        }

    private fun listWith(
        name: String,
        vararg texts: String,
    ) = runBlocking { lists.createList(name)!!.also { id -> texts.forEach { items.add(id, it, null) } } }

    @Test
    fun `the active list is the default target with its counts`() {
        val active = listWith("Groceries", "milk")

        viewModel.open(link)

        val state = awaitReady()
        assertEquals(active, state.targetId)
        assertEquals(1, state.newCount)
        assertEquals(1, state.alreadyPresent)
        assertEquals(0, state.wontFit)
    }

    @Test
    fun `with no lists the default target is a new list`() {
        viewModel.open(link)

        val state = awaitReady()
        assertNull(state.targetId)
        assertEquals(2, state.newCount)
    }

    @Test
    fun `switching the target updates the counts`() {
        val other = listWith("Other", "Milk", "Eggs")
        listWith("Groceries")
        viewModel.open(link)
        awaitReady { it.newCount == 2 }

        viewModel.select(other)
        assertEquals(2, awaitReady { it.targetId == other }.alreadyPresent)

        viewModel.select(null)
        assertEquals(2, awaitReady { it.targetId == null }.newCount)
    }

    @Test
    fun `the items that will not fit are counted`() {
        val id = listWith("Full")
        runBlocking { items.merge(id, List(99) { SharedItem("item $it", null) }) }

        viewModel.open(link)

        val state = awaitReady()
        assertEquals(1, state.newCount)
        assertEquals(1, state.wontFit)
    }

    @Test
    fun `a broken or unsupported link is reported`() {
        viewModel.open("listitnicer://import?v=1&d=abc")
        runBlocking {
            withTimeout(
                5_000,
            ) { viewModel.uiState.first { it == ImportUiState.Invalid(ShareLinkError.Corrupt) } }
        }

        viewModel.open("listitnicer://import?v=9&d=abc")
        runBlocking {
            withTimeout(5_000) {
                viewModel.uiState.first { it == ImportUiState.Invalid(ShareLinkError.UnsupportedVersion) }
            }
        }
    }

    @Test
    fun `opening the same link again keeps the chosen target until the screen is closed`() {
        listWith("Groceries")
        viewModel.open(link)
        awaitReady()
        viewModel.select(null)
        awaitReady { it.targetId == null }

        viewModel.open(link)
        assertNull(awaitReady().targetId)

        viewModel.close()
        viewModel.open(link)
        assertNotNull(awaitReady { it.targetId != null }.targetId)
    }

    @Test
    fun `merge applies to the chosen target only once`() {
        viewModel.open(link)
        awaitReady()

        assertNotNull(runBlocking { viewModel.merge("Party") })
        assertNull(runBlocking { viewModel.merge("Party") })

        assertEquals(emptyList<Any>(), runBlocking { lists.panel() }.others)
    }
}
