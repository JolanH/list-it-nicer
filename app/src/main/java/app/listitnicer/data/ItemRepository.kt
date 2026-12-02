package app.listitnicer.data

import androidx.room.withTransaction
import app.listitnicer.domain.FoldOutcome
import app.listitnicer.domain.Item
import app.listitnicer.domain.ItemFolding
import app.listitnicer.domain.ItemOrdering
import app.listitnicer.domain.Merge
import app.listitnicer.domain.MergeResult
import app.listitnicer.domain.SharedItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/** An Item removed by [ItemRepository.delete], with where it was, so Undo can put it back (FR-11). */
data class DeletedItem(
    val item: Item,
    val index: Int,
    val listId: Long,
)

/**
 * Item operations (FR-7 to FR-13, FR-19, FR-20). Each one reads the List, applies the pure domain function
 * and writes the difference back inside one transaction.
 */
@Singleton
class ItemRepository
    @Inject
    constructor(private val db: AppDatabase) {
        private val items get() = db.itemDao()

        /** The List's Items in Item Order. */
        fun observeItems(listId: Long): Flow<List<Item>> =
            items.observeForList(listId).map { rows -> rows.map { it.toItem() } }

        suspend fun add(
            listId: Long,
            text: String,
            comment: String?,
        ): FoldOutcome =
            update(listId) { current, nextId ->
                ItemFolding.add(current, text, comment, nextId()).let { outcome -> outcome to outcome.itemsOrNull() }
            }

        suspend fun edit(
            listId: Long,
            id: Long,
            text: String,
            comment: String?,
        ): FoldOutcome =
            update(listId) { current, _ ->
                ItemFolding.edit(current, id, text, comment).let { outcome -> outcome to outcome.itemsOrNull() }
            }

        suspend fun setChecked(
            listId: Long,
            id: Long,
            checked: Boolean,
        ) = update(listId) { current, _ -> Unit to ItemOrdering.setChecked(current, id, checked) }

        suspend fun setAllChecked(
            listId: Long,
            checked: Boolean,
        ) = update(listId) { current, _ -> Unit to ItemOrdering.setAllChecked(current, checked) }

        /** [from] and [to] are positions in the Unchecked sublist (FR-12). */
        suspend fun moveUnchecked(
            listId: Long,
            from: Int,
            to: Int,
        ) = update(listId) { current, _ -> Unit to ItemOrdering.moveUnchecked(current, from, to) }

        suspend fun delete(
            listId: Long,
            id: Long,
        ): DeletedItem? =
            update(listId) { current, _ ->
                val index = current.indexOfFirst { it.id == id }
                if (index < 0) {
                    null to null
                } else {
                    DeletedItem(current[index], index, listId) to current.filterNot { it.id == id }
                }
            }

        /** Puts a deleted Item back where it was in its own List; false when that List is full again. */
        suspend fun undoDelete(deleted: DeletedItem): Boolean =
            update(deleted.listId) { current, _ ->
                if (current.size >= ItemFolding.MAX_ITEMS) {
                    false to null
                } else {
                    true to current.toMutableList().apply { add(deleted.index.coerceIn(0, size), deleted.item) }
                }
            }

        suspend fun merge(
            listId: Long,
            incoming: List<SharedItem>,
        ): MergeResult =
            update(listId) { current, nextId ->
                Merge.apply(current, incoming, nextId).let { result -> result to result.items }
            }

        suspend fun undoMerge(
            listId: Long,
            addedIds: List<Long>,
        ) = update(listId) { current, _ -> Unit to Merge.undo(current, addedIds) }

        /**
         * Runs [change] on the List's Items. It returns the value to give back and the new Items, or null
         * when nothing changes. [change] gets a generator of fresh Item ids.
         */
        private suspend fun <T> update(
            listId: Long,
            change: (List<Item>, () -> Long) -> Pair<T, List<Item>?>,
        ): T =
            db.withTransaction {
                val before = items.forList(listId).map { it.toItem() }
                var lastId = items.highestId()
                val (result, after) = change(before) { ++lastId }
                if (after != null && after != before) {
                    val keptIds = after.mapTo(mutableSetOf()) { it.id }
                    items.deleteByIds(before.map { it.id }.filter { it !in keptIds })
                    items.upsertAll(after.mapIndexed { index, item -> item.toEntity(listId, index) })
                }
                result
            }

        private fun FoldOutcome.itemsOrNull(): List<Item>? = (this as? FoldOutcome.Saved)?.items

        private fun ItemEntity.toItem() = Item(id, text, comment, checked)

        private fun Item.toEntity(
            listId: Long,
            position: Int,
        ) = ItemEntity(id, listId, position, text, comment, checked)
    }
