package app.listitnicer.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Single row holding the Active List pointer (FR-3). */
@Entity(tableName = "app_state")
data class AppStateEntity(
    @PrimaryKey val id: Int = 0,
    val activeListId: Long?,
)
