package app.listitnicer.domain

/** Result of adding or editing an Item (FR-7, FR-10). */
sealed interface FoldOutcome {
    /** [items] is the new list in Item Order; [itemChecked] is the state of the Item the entry ended up on. */
    data class Saved(
        val items: List<Item>,
        val folded: Boolean,
        val itemChecked: Boolean,
    ) : FoldOutcome

    data object BlankText : FoldOutcome

    data object ListFull : FoldOutcome
}

/** Add and edit rules, including folding an entry into the Item that has the same Item Key. */
object ItemFolding {
    const val MAX_ITEMS = 100

    fun add(
        items: List<Item>,
        text: String,
        comment: String?,
        newId: Long,
    ): FoldOutcome {
        val cleanText = text.trim()
        if (cleanText.isEmpty()) return FoldOutcome.BlankText
        val cleanComment = cleanComment(comment)
        val key = ItemKey.of(cleanText)
        val existing = items.firstOrNull { ItemKey.of(it.text) == key }
        if (existing != null) {
            val merged = existing.copy(comment = mergeComments(existing.comment, cleanComment))
            return FoldOutcome.Saved(items.map { if (it.id == existing.id) merged else it }, true, merged.checked)
        }
        if (items.size >= MAX_ITEMS) return FoldOutcome.ListFull
        val added = Item(newId, cleanText, cleanComment, checked = false)
        return FoldOutcome.Saved(items + added, folded = false, itemChecked = false)
    }

    fun edit(
        items: List<Item>,
        id: Long,
        text: String,
        comment: String?,
    ): FoldOutcome {
        val edited = requireNotNull(items.firstOrNull { it.id == id }) { "no Item with id $id" }
        val cleanText = text.trim()
        if (cleanText.isEmpty()) return FoldOutcome.BlankText
        val cleanComment = cleanComment(comment)
        val key = ItemKey.of(cleanText)
        val target = items.firstOrNull { it.id != id && ItemKey.of(it.text) == key }
        if (target == null) {
            val updated = edited.copy(text = cleanText, comment = cleanComment)
            return FoldOutcome.Saved(items.map { if (it.id == id) updated else it }, false, updated.checked)
        }
        val merged = target.copy(comment = mergeComments(target.comment, cleanComment))
        val result = items.filter { it.id != id }.map { if (it.id == target.id) merged else it }
        return FoldOutcome.Saved(result, true, merged.checked)
    }

    internal fun cleanComment(comment: String?): String? = comment?.trim()?.takeIf { it.isNotEmpty() }

    private fun mergeComments(
        existing: String?,
        incoming: String?,
    ): String? =
        when {
            existing == null -> incoming
            incoming == null -> existing
            ItemKey.of(existing) == ItemKey.of(incoming) -> existing
            else -> "$existing / $incoming"
        }
}
