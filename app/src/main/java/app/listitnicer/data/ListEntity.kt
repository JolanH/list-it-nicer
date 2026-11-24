package app.listitnicer.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** [panelOrder]: lower comes first in the Lists Panel; the Active List is shown apart from this order. */
@Entity(tableName = "lists")
data class ListEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val panelOrder: Int = 0,
)
