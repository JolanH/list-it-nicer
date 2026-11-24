package app.listitnicer.domain

/** An Item as carried by a Share Link: text and Comment only, no id, order or checked state (FR-14). */
data class SharedItem(
    val text: String,
    val comment: String?,
)

fun Item.toSharedItem() = SharedItem(text, comment)
