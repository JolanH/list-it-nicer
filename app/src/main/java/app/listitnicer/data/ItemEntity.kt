package app.listitnicer.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** [position] is the Item Order inside the List, independent of the checked state. */
@Entity(
    tableName = "items",
    foreignKeys = [ForeignKey(ListEntity::class, ["id"], ["listId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("listId")],
)
data class ItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val listId: Long,
    val position: Int,
    val text: String,
    val comment: String?,
    val checked: Boolean,
)
