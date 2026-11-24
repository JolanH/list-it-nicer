package app.listitnicer.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ItemOrderingTest {
    private fun item(
        id: Long,
        checked: Boolean = false,
    ) = Item(id = id, text = "item$id", comment = null, checked = checked)

    private fun ids(items: List<Item>) = items.map { it.id }

    @Test
    fun `display shows unchecked items first then checked items each in item order`() {
        val items = listOf(item(1, checked = true), item(2), item(3, checked = true), item(4))

        assertEquals(listOf(2L, 4L, 1L, 3L), ids(ItemOrdering.display(items)))
    }

    @Test
    fun `display does not change the stored item order`() {
        val items = listOf(item(1, checked = true), item(2))

        ItemOrdering.display(items)

        assertEquals(listOf(1L, 2L), ids(items))
    }

    @Test
    fun `checking an item flips only its state and keeps the item order`() {
        val result = ItemOrdering.setChecked(listOf(item(1), item(2), item(3)), id = 2, checked = true)

        assertEquals(listOf(1L, 2L, 3L), ids(result))
        assertEquals(listOf(false, true, false), result.map { it.checked })
    }

    @Test
    fun `unchecking an item flips only its state and keeps the item order`() {
        val result = ItemOrdering.setChecked(listOf(item(1, true), item(2, true)), id = 1, checked = false)

        assertEquals(listOf(1L, 2L), ids(result))
        assertEquals(listOf(false, true), result.map { it.checked })
    }

    @Test
    fun `setting the state of an unknown id changes nothing`() {
        val items = listOf(item(1), item(2, true))

        assertEquals(items, ItemOrdering.setChecked(items, id = 99, checked = true))
    }

    @Test
    fun `check all checks every item without changing the item order`() {
        val result = ItemOrdering.setAllChecked(listOf(item(3), item(1, true), item(2)), checked = true)

        assertEquals(listOf(3L, 1L, 2L), ids(result))
        assertEquals(listOf(true, true, true), result.map { it.checked })
    }

    @Test
    fun `uncheck all unchecks every item without changing the item order`() {
        val result = ItemOrdering.setAllChecked(listOf(item(3, true), item(1), item(2, true)), checked = false)

        assertEquals(listOf(3L, 1L, 2L), ids(result))
        assertEquals(listOf(false, false, false), result.map { it.checked })
    }

    @Test
    fun `check all then uncheck all restores the original order`() {
        val items = listOf(item(5), item(1, true), item(3))

        val result = ItemOrdering.setAllChecked(ItemOrdering.setAllChecked(items, true), false)

        assertEquals(ids(items), ids(result))
    }

    @Test
    fun `moving down within the unchecked sublist keeps checked items in their slots`() {
        // stored: 1(u) 2(c) 3(u) 4(u); unchecked sublist is [1, 3, 4]
        val items = listOf(item(1), item(2, true), item(3), item(4))

        val result = ItemOrdering.moveUnchecked(items, from = 0, to = 2)

        assertEquals(listOf(3L, 2L, 4L, 1L), ids(result))
    }

    @Test
    fun `moving up within the unchecked sublist keeps checked items in their slots`() {
        val items = listOf(item(1), item(2, true), item(3), item(4))

        val result = ItemOrdering.moveUnchecked(items, from = 2, to = 0)

        assertEquals(listOf(4L, 2L, 1L, 3L), ids(result))
    }

    @Test
    fun `moving to the same position changes nothing`() {
        val items = listOf(item(1), item(2, true), item(3))

        assertEquals(items, ItemOrdering.moveUnchecked(items, from = 1, to = 1))
    }

    @Test
    fun `a move never changes which items are checked`() {
        val items = listOf(item(1), item(2, true), item(3))

        val result = ItemOrdering.moveUnchecked(items, from = 0, to = 1)

        assertEquals(setOf(2L), result.filter { it.checked }.map { it.id }.toSet())
    }

    @Test
    fun `the displayed order after a move shows the moved item at its target position`() {
        val items = listOf(item(1, true), item(2), item(3), item(4, true), item(5))

        val shown = ItemOrdering.display(ItemOrdering.moveUnchecked(items, from = 2, to = 0))

        assertEquals(listOf(5L, 2L, 3L, 1L, 4L), ids(shown))
    }

    @Test
    fun `moving an index outside the unchecked sublist is rejected so checked items cannot be moved`() {
        val items = listOf(item(1), item(2, true))

        assertThrows(IllegalArgumentException::class.java) { ItemOrdering.moveUnchecked(items, from = 1, to = 0) }
        assertThrows(IllegalArgumentException::class.java) { ItemOrdering.moveUnchecked(items, from = 0, to = 1) }
        assertThrows(IllegalArgumentException::class.java) { ItemOrdering.moveUnchecked(items, from = -1, to = 0) }
    }
}
