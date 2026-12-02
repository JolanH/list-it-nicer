package app.listitnicer.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

data class ListSummary(
    val id: Long,
    val name: String,
)

/** What the Lists Panel shows: the Active List apart, then the others in Panel Order (FR-2). */
data class PanelState(
    val active: ListSummary?,
    val others: List<ListSummary>,
)

/** Everything needed to undo a delete (FR-6). */
data class DeletedList(
    val list: ListEntity,
    val items: List<ItemEntity>,
    val wasActive: Boolean,
)

/** Lists, Panel Order and the Active List pointer (FR-1 to FR-6). Each operation is one transaction. */
@Singleton
class ListRepository
    @Inject
    constructor(private val db: AppDatabase) {
        private val lists get() = db.listDao()
        private val items get() = db.itemDao()
        private val state get() = db.appStateDao()

        fun observePanel(): Flow<PanelState> =
            combine(lists.observeAll(), state.observeActiveListId()) { all, activeId ->
                val active = all.firstOrNull { it.id == activeId }
                PanelState(
                    active = active?.toSummary(),
                    others = all.filter { it.id != active?.id }.map { it.toSummary() },
                )
            }

        suspend fun panel(): PanelState = observePanel().first()

        /** Creates a List and makes it active; the previous Active List goes to the first Panel Order slot. */
        suspend fun createList(name: String): Long? {
            val clean = name.trim()
            if (clean.isEmpty()) return null
            return db.withTransaction {
                val previous = state.activeListId()
                val id = lists.insert(ListEntity(name = clean, panelOrder = nextFirstSlot()))
                previous?.let { moveToFirstSlot(it) }
                state.set(AppStateEntity(activeListId = id))
                id
            }
        }

        suspend fun renameList(
            id: Long,
            name: String,
        ): Boolean {
            val clean = name.trim()
            return clean.isNotEmpty() && lists.rename(id, clean) > 0
        }

        suspend fun setActive(id: Long) =
            db.withTransaction {
                val previous = state.activeListId()
                if (previous != id && lists.byId(id) != null) {
                    previous?.let { moveToFirstSlot(it) }
                    state.set(AppStateEntity(activeListId = id))
                }
            }

        /** Copies the List, named by [copyName], into the first Panel Order slot, without activating it (FR-5). */
        suspend fun cloneList(
            id: Long,
            copyName: (String) -> String = { "$it (copy)" },
        ): Long? =
            db.withTransaction {
                val source = lists.byId(id) ?: return@withTransaction null
                val cloneId = lists.insert(ListEntity(name = copyName(source.name), panelOrder = nextFirstSlot()))
                items.insertAll(items.forList(id).map { it.copy(id = 0, listId = cloneId) })
                cloneId
            }

        /** Deletes the List; if it was active, the first List in Panel Order becomes active (FR-6). */
        suspend fun deleteList(id: Long): DeletedList? =
            db.withTransaction {
                val list = lists.byId(id) ?: return@withTransaction null
                val deleted = DeletedList(list, items.forList(id), wasActive = state.activeListId() == id)
                lists.delete(id)
                if (deleted.wasActive) state.set(AppStateEntity(activeListId = lists.firstInPanelOrder()?.id))
                deleted
            }

        suspend fun undoDelete(deleted: DeletedList) =
            db.withTransaction {
                lists.insert(deleted.list)
                items.insertAll(deleted.items)
                if (deleted.wasActive) state.set(AppStateEntity(activeListId = deleted.list.id))
            }

        /** Stores a manual Panel Order for [orderedIds] (the non-active Lists, first to last). */
        suspend fun reorderPanel(orderedIds: List<Long>) =
            db.withTransaction { orderedIds.forEachIndexed { index, id -> lists.setPanelOrder(id, index) } }

        private suspend fun nextFirstSlot(): Int = (lists.minPanelOrder() ?: 0) - 1

        private suspend fun moveToFirstSlot(id: Long) = lists.setPanelOrder(id, nextFirstSlot())

        private fun ListEntity.toSummary() = ListSummary(id, name)
    }
