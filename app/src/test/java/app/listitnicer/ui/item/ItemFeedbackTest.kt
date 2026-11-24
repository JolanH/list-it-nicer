package app.listitnicer.ui.item

import app.listitnicer.domain.FoldOutcome
import org.junit.Assert.assertEquals
import org.junit.Test

class ItemFeedbackTest {
    @Test
    fun `a plain save has no message`() {
        assertEquals(
            ItemFeedback.Saved,
            FoldOutcome.Saved(emptyList(), folded = false, itemChecked = false).toFeedback(),
        )
    }

    @Test
    fun `a fold says whether the item is checked`() {
        assertEquals(
            ItemFeedback.Folded(true),
            FoldOutcome.Saved(emptyList(), folded = true, itemChecked = true).toFeedback(),
        )
        assertEquals(
            ItemFeedback.Folded(false),
            FoldOutcome.Saved(emptyList(), folded = true, itemChecked = false).toFeedback(),
        )
    }

    @Test
    fun `rejections map to their own feedback`() {
        assertEquals(ItemFeedback.BlankText, FoldOutcome.BlankText.toFeedback())
        assertEquals(ItemFeedback.ListFull, FoldOutcome.ListFull.toFeedback())
    }
}
