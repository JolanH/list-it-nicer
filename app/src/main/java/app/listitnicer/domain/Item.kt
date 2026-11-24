package app.listitnicer.domain

/** An entry of a List. Item Order is the position in the list that holds it, never a field. */
data class Item(
    val id: Long,
    val text: String,
    val comment: String?,
    val checked: Boolean,
)
