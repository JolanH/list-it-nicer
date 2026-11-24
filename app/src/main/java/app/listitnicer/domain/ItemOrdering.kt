package app.listitnicer.domain

/** Display order and check/reorder rules (FR-8, FR-12, FR-13). Functions take and return lists in Item Order. */
object ItemOrdering {
    /** Unchecked Items in Item Order, then Checked Items in Item Order. */
    fun display(items: List<Item>): List<Item> = items.filterNot { it.checked } + items.filter { it.checked }

    fun setChecked(
        items: List<Item>,
        id: Long,
        checked: Boolean,
    ): List<Item> = items.map { if (it.id == id) it.copy(checked = checked) else it }

    fun setAllChecked(
        items: List<Item>,
        checked: Boolean,
    ): List<Item> = items.map { it.copy(checked = checked) }

    /**
     * Moves the Unchecked Item at position [from] of the Unchecked sublist to position [to].
     * Checked Items keep their slots, so only Unchecked Items change Item Order index.
     */
    fun moveUnchecked(
        items: List<Item>,
        from: Int,
        to: Int,
    ): List<Item> {
        val unchecked = items.filterNot { it.checked }.toMutableList()
        require(from in unchecked.indices) { "from $from is not an Unchecked position" }
        require(to in unchecked.indices) { "to $to is not an Unchecked position" }
        unchecked.add(to, unchecked.removeAt(from))
        val remaining = unchecked.iterator()
        return items.map { if (it.checked) it else remaining.next() }
    }
}
