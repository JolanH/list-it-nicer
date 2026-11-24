package app.listitnicer.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface ItemDao {
    @Insert
    suspend fun insertAll(items: List<ItemEntity>)

    @Query("SELECT * FROM items WHERE listId = :listId ORDER BY position, id")
    suspend fun forList(listId: Long): List<ItemEntity>
}
