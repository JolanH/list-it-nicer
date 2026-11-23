package app.listitnicer.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** First table of the schema; T8 extends it with ordering and the item table. */
@Entity(tableName = "lists")
data class ListEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
)
