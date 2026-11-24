package app.listitnicer.ui.item

import app.listitnicer.domain.FoldOutcome

/** What the user is told after an add or edit (FR-7, FR-10). */
sealed interface ItemFeedback {
    /** Saved as a plain add or edit: nothing to say. */
    data object Saved : ItemFeedback

    /** The entry was folded into an existing Item that is [checked] or not. */
    data class Folded(val checked: Boolean) : ItemFeedback

    data object BlankText : ItemFeedback

    data object ListFull : ItemFeedback
}

fun FoldOutcome.toFeedback(): ItemFeedback =
    when (this) {
        is FoldOutcome.Saved -> if (folded) ItemFeedback.Folded(itemChecked) else ItemFeedback.Saved
        FoldOutcome.BlankText -> ItemFeedback.BlankText
        FoldOutcome.ListFull -> ItemFeedback.ListFull
    }
