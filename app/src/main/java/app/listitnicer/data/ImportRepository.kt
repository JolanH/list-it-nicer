package app.listitnicer.data

import androidx.room.withTransaction
import app.listitnicer.domain.SharedItem
import javax.inject.Inject
import javax.inject.Singleton

/** Where a Merge goes (FR-17). */
sealed interface MergeTarget {
    data class Existing(val listId: Long) : MergeTarget

    data class New(val name: String) : MergeTarget
}

/** Everything needed to undo a Merge (FR-20). */
data class AppliedMerge(
    val listId: Long,
    val addedIds: List<Long>,
    val createdList: Boolean,
)

/** Merging a Share Link into a List, and undoing it. Each operation is one transaction. */
@Singleton
class ImportRepository
    @Inject
    constructor(
        private val db: AppDatabase,
        private val lists: ListRepository,
        private val items: ItemRepository,
    ) {
        /** Adds the missing Items to [target] and makes it active; null, changing nothing, if it cannot be used. */
        suspend fun merge(
            target: MergeTarget,
            incoming: List<SharedItem>,
        ): AppliedMerge? =
            db.withTransaction {
                val listId =
                    when (target) {
                        is MergeTarget.Existing -> target.listId.takeIf { db.listDao().byId(it) != null }
                        is MergeTarget.New -> lists.createList(target.name)
                    } ?: return@withTransaction null
                val result = items.merge(listId, incoming)
                lists.setActive(listId)
                AppliedMerge(listId, result.addedIds, createdList = target is MergeTarget.New)
            }

        /** Removes exactly what the Merge added: its Items, or the whole List if the Merge created it. */
        suspend fun undo(applied: AppliedMerge) {
            if (applied.createdList) {
                lists.deleteList(applied.listId)
            } else {
                items.undoMerge(applied.listId, applied.addedIds)
            }
        }
    }
