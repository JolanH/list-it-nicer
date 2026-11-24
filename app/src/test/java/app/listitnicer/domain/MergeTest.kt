package app.listitnicer.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class MergeTest {
    private fun item(
        id: Long,
        text: String = "item$id",
        comment: String? = null,
        checked: Boolean = false,
    ) = Item(id = id, text = text, comment = comment, checked = checked)

    private fun shared(
        text: String,
        comment: String? = null,
    ) = SharedItem(text, comment)

    private fun idGenerator(start: Long): () -> Long {
        var next = start
        return { next++ }
    }

    private fun merge(
        items: List<Item>,
        incoming: List<SharedItem>,
        firstId: Long = 1000,
    ) = Merge.apply(items, incoming, idGenerator(firstId))

    @Test
    fun `adds absent items unchecked in link order after the existing items`() {
        val result = merge(listOf(item(1, "Milk")), listOf(shared("Eggs", "x"), shared("Bread")))

        assertEquals(
            listOf(item(1, "Milk"), item(1000, "Eggs", "x"), item(1001, "Bread")),
            result.items,
        )
        assertEquals(listOf(1000L, 1001L), result.addedIds)
    }

    @Test
    fun `existing items are untouched and a checked item stays checked`() {
        val existing = listOf(item(1, "Milk", "2 L", checked = true), item(2, "Eggs"))

        val result = merge(existing, listOf(shared("MILK", "other comment"), shared("eggs")))

        assertEquals(existing, result.items)
        assertEquals(emptyList<Long>(), result.addedIds)
    }

    @Test
    fun `nothing is removed`() {
        val existing = listOf(item(1, "Milk"), item(2, "Eggs", checked = true))

        val result = merge(existing, listOf(shared("Bread")))

        assertTrue(result.items.containsAll(existing))
    }

    @Test
    fun `duplicate keys inside the link collapse to the first`() {
        val result = merge(emptyList(), listOf(shared("Milk", "first"), shared(" milk ", "second"), shared("Eggs")))

        assertEquals(listOf(item(1000, "Milk", "first"), item(1001, "Eggs")), result.items)
        assertEquals(2, result.newCount)
    }

    @Test
    fun `counts new already present and wont fit`() {
        val result = merge(listOf(item(1, "Milk")), listOf(shared("milk"), shared("Eggs"), shared("Bread")))

        assertEquals(2, result.newCount)
        assertEquals(1, result.alreadyPresent)
        assertEquals(0, result.wontFit)
    }

    @Test
    fun `the cap stops additions in link order and counts the rest as wont fit`() {
        val existing = (1L..98L).map { item(it) }

        val result = merge(existing, listOf(shared("a"), shared("b"), shared("c"), shared("d")))

        assertEquals(100, result.items.size)
        assertEquals(listOf("a", "b"), result.items.takeLast(2).map { it.text })
        assertEquals(2, result.newCount)
        assertEquals(2, result.wontFit)
    }

    @Test
    fun `a full list adds nothing and every absent item wont fit`() {
        val full = (1L..100L).map { item(it) }

        val result = merge(full, listOf(shared("a"), shared("item5")))

        assertEquals(full, result.items)
        assertEquals(0, result.newCount)
        assertEquals(1, result.alreadyPresent)
        assertEquals(1, result.wontFit)
    }

    @Test
    fun `blank link items are ignored`() {
        val result = merge(emptyList(), listOf(shared("  "), shared("Milk")))

        assertEquals(listOf(item(1000, "Milk")), result.items)
        assertEquals(1, result.newCount)
    }

    @Test
    fun `merging the same link twice adds nothing the second time`() {
        val link = listOf(shared("Milk"), shared("Eggs", "x"))
        val first = merge(listOf(item(1, "Bread")), link)

        val second = merge(first.items, link, firstId = 2000)

        assertEquals(first.items, second.items)
        assertEquals(0, second.newCount)
        assertEquals(2, second.alreadyPresent)
    }

    @Test
    fun `undo removes exactly the added items and restores the prior list`() {
        val before = listOf(item(1, "Milk", checked = true), item(2, "Eggs"))
        val result = merge(before, listOf(shared("Bread"), shared("milk")))

        assertEquals(before, Merge.undo(result.items, result.addedIds))
    }

    @Test
    fun `undo keeps changes made after the merge`() {
        val result = merge(listOf(item(1, "Milk")), listOf(shared("Bread")))
        val afterwards = ItemOrdering.setChecked(result.items, id = 1, checked = true) + item(7, "Later")

        val undone = Merge.undo(afterwards, result.addedIds)

        assertEquals(listOf(item(1, "Milk", checked = true), item(7, "Later")), undone)
    }

    @Test
    fun `property merge invariants hold for random lists and links`() {
        val random = Random(42)
        val words = listOf("milk", "Milk ", "EGGS", "eggs", "crème", "creme", "bread", "tea", "  ", "rice", "oil")
        repeat(300) {
            val existing =
                (1..random.nextInt(0, 101)).map { i ->
                    item(i.toLong(), "x${random.nextInt(0, 150)}", checked = random.nextBoolean())
                }.distinctBy { ItemKey.of(it.text) }
            val link =
                List(random.nextInt(0, 40)) {
                    val text = if (random.nextBoolean()) words.random(random) else "x${random.nextInt(0, 150)}"
                    shared(text)
                }

            val result = merge(existing, link)

            assertTrue(result.items.size <= 100)
            assertEquals(existing, result.items.take(existing.size))
            assertEquals(result.items.size - existing.size, result.newCount)
            assertEquals(result.addedIds, result.items.drop(existing.size).map { it.id })
            assertTrue(result.items.drop(existing.size).none { it.checked })
            assertEquals(result.items.size, result.items.map { ItemKey.of(it.text) }.distinct().size)
            assertEquals(existing, Merge.undo(result.items, result.addedIds))
            val again = merge(result.items, link, firstId = 5000)
            assertEquals(result.items, again.items)
            assertEquals(0, again.newCount)
        }
    }
}
