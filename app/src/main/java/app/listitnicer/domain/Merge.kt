package app.listitnicer.domain

/**
 * Outcome of merging a Share Link into a List (FR-17 counts, FR-19).
 * [addedIds] are the Items the merge created, in link order, for Undo (FR-20).
 */
data class MergeResult(
    val items: List<Item>,
    val addedIds: List<Long>,
    val newCount: Int,
    val alreadyPresent: Int,
    val wontFit: Int,
)

object Merge {
    /**
     * Adds every [incoming] Item whose Item Key is absent, unchecked, in link order, up to the cap.
     * Existing Items are never changed or removed. Blank link entries are ignored and repeated keys
     * inside the link collapse to the first. [nextId] supplies ids for the added Items.
     */
    fun apply(
        items: List<Item>,
        incoming: List<SharedItem>,
        nextId: () -> Long,
    ): MergeResult {
        val existingKeys = items.mapTo(mutableSetOf()) { ItemKey.of(it.text) }
        val seenInLink = mutableSetOf<String>()
        val added = mutableListOf<Item>()
        var alreadyPresent = 0
        var wontFit = 0
        for (entry in incoming) {
            val text = entry.text.trim()
            if (text.isEmpty()) continue
            val key = ItemKey.of(text)
            if (!seenInLink.add(key)) continue
            when {
                key in existingKeys -> alreadyPresent++
                items.size + added.size >= ItemFolding.MAX_ITEMS -> wontFit++
                else -> added += Item(nextId(), text, ItemFolding.cleanComment(entry.comment), checked = false)
            }
        }
        return MergeResult(items + added, added.map { it.id }, added.size, alreadyPresent, wontFit)
    }

    /** Removes exactly the Items a merge added; every other change is kept. */
    fun undo(
        items: List<Item>,
        addedIds: List<Long>,
    ): List<Item> = items.filter { it.id !in addedIds }
}
