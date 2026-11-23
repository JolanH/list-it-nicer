package app.listitnicer.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface ListDao {
    @Insert
    suspend fun insert(list: ListEntity): Long

    @Query("SELECT * FROM lists ORDER BY id")
    suspend fun all(): List<ListEntity>
}
