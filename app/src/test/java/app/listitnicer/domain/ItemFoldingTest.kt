package app.listitnicer.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ItemFoldingTest {
    private fun item(
        id: Long,
        text: String = "item$id",
        comment: String? = null,
        checked: Boolean = false,
    ) = Item(id = id, text = text, comment = comment, checked = checked)

    private fun saved(outcome: FoldOutcome) = outcome as FoldOutcome.Saved

    // --- add ---

    @Test
    fun `add appends a new unchecked item at the end`() {
        val result = saved(ItemFolding.add(listOf(item(1)), "Milk", "2 L", newId = 9))

        assertEquals(listOf(item(1), item(9, "Milk", "2 L")), result.items)
        assertEquals(false, result.folded)
        assertEquals(false, result.itemChecked)
    }

    @Test
    fun `add trims the text and the comment and turns a blank comment into none`() {
        val result = saved(ItemFolding.add(emptyList(), "  Milk  ", "   ", newId = 1))

        assertEquals(listOf(item(1, "Milk", null)), result.items)
    }

    @Test
    fun `add rejects empty and whitespace-only text`() {
        assertEquals(FoldOutcome.BlankText, ItemFolding.add(listOf(item(1)), "", null, newId = 2))
        assertEquals(FoldOutcome.BlankText, ItemFolding.add(listOf(item(1)), " \t ", "c", newId = 2))
    }

    @Test
    fun `add is rejected when the list already holds 100 items`() {
        val full = (1L..100L).map { item(it) }

        assertEquals(FoldOutcome.ListFull, ItemFolding.add(full, "new", null, newId = 101))
    }

    @Test
    fun `add is accepted at 99 items`() {
        val items = (1L..99L).map { item(it) }

        assertEquals(100, saved(ItemFolding.add(items, "new", null, newId = 100)).items.size)
    }

    @Test
    fun `add folds into an existing item with the same key even when the list is full`() {
        val full = (1L..99L).map { item(it) } + item(100, "Crème fraîche")

        val result = saved(ItemFolding.add(full, "  creme   FRAICHE ", null, newId = 101))

        assertEquals(full, result.items)
        assertEquals(true, result.folded)
    }

    @Test
    fun `fold keeps the existing text position and checked state and reports checked`() {
        val items = listOf(item(1, "Milk", checked = true), item(2, "Eggs"))

        val result = saved(ItemFolding.add(items, "MILK", null, newId = 3))

        assertEquals(items, result.items)
        assertEquals(true, result.folded)
        assertEquals(true, result.itemChecked)
    }

    @Test
    fun `fold reports an unchecked item as unchecked`() {
        val result = saved(ItemFolding.add(listOf(item(1, "Milk")), "milk", null, newId = 2))

        assertEquals(false, result.itemChecked)
    }

    // --- comment rule ---

    @Test
    fun `fold keeps the new comment when the existing item has none`() {
        val result = saved(ItemFolding.add(listOf(item(1, "Milk", null)), "milk", "semi-skimmed", newId = 2))

        assertEquals("semi-skimmed", result.items.single().comment)
    }

    @Test
    fun `fold keeps the existing comment when the new entry has none`() {
        val result = saved(ItemFolding.add(listOf(item(1, "Milk", "2 L")), "milk", null, newId = 2))

        assertEquals("2 L", result.items.single().comment)
    }

    @Test
    fun `fold keeps equal comments once, comparing by item key`() {
        val result = saved(ItemFolding.add(listOf(item(1, "Milk", "Crème")), "milk", " creme ", newId = 2))

        assertEquals("Crème", result.items.single().comment)
    }

    @Test
    fun `fold joins different comments as existing slash new`() {
        val result = saved(ItemFolding.add(listOf(item(1, "Milk", "2 L")), "milk", "bio", newId = 2))

        assertEquals("2 L / bio", result.items.single().comment)
    }

    @Test
    fun `fold with no comment on either side leaves none`() {
        val result = saved(ItemFolding.add(listOf(item(1, "Milk")), "milk", "  ", newId = 2))

        assertEquals(null, result.items.single().comment)
    }

    // --- edit ---

    @Test
    fun `edit changes text and comment in place and keeps position and checked state`() {
        val items = listOf(item(1), item(2, "Milk", "2 L", checked = true), item(3))

        val result = saved(ItemFolding.edit(items, id = 2, text = "Oat milk", comment = null))

        assertEquals(listOf(item(1), item(2, "Oat milk", null, checked = true), item(3)), result.items)
        assertEquals(false, result.folded)
        assertEquals(true, result.itemChecked)
    }

    @Test
    fun `edit that only changes case accents or spacing of its own text is a plain edit`() {
        val items = listOf(item(1, "Creme fraiche", "a"), item(2, "Eggs"))

        val result = saved(ItemFolding.edit(items, id = 1, text = "Crème  Fraîche", comment = "a"))

        assertEquals(listOf(item(1, "Crème  Fraîche", "a"), item(2, "Eggs")), result.items)
        assertEquals(false, result.folded)
    }

    @Test
    fun `edit colliding with another item folds into it and removes the edited item`() {
        val items = listOf(item(1, "Milk", "2 L"), item(2, "Eggs", "x", checked = true), item(3, "Bread"))

        val result = saved(ItemFolding.edit(items, id = 3, text = "EGGS", comment = "bio"))

        assertEquals(listOf(item(1, "Milk", "2 L"), item(2, "Eggs", "x / bio", checked = true)), result.items)
        assertEquals(true, result.folded)
        assertEquals(true, result.itemChecked)
    }

    @Test
    fun `edit fold into an earlier or later item keeps the target position`() {
        val items = listOf(item(1, "Milk"), item(2, "Eggs"), item(3, "Bread"))

        val result = saved(ItemFolding.edit(items, id = 1, text = "bread", comment = null))

        assertEquals(listOf(item(2, "Eggs"), item(3, "Bread")), result.items)
    }

    @Test
    fun `edit rejects blank text and leaves the items alone`() {
        assertEquals(FoldOutcome.BlankText, ItemFolding.edit(listOf(item(1)), id = 1, text = "  ", comment = null))
    }

    @Test
    fun `edit works on a full list because it never adds an item`() {
        val full = (1L..100L).map { item(it) }

        val result = saved(ItemFolding.edit(full, id = 5, text = "renamed", comment = null))

        assertEquals(100, result.items.size)
        assertTrue(result.items.any { it.text == "renamed" })
    }

    @Test
    fun `edit of an unknown id is a programming error`() {
        assertThrows(IllegalArgumentException::class.java) {
            ItemFolding.edit(listOf(item(1)), id = 99, text = "x", comment = null)
        }
    }
}
