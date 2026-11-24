package app.listitnicer.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ItemDao {
    @Insert
    suspend fun insertAll(items: List<ItemEntity>)

    @Upsert
    suspend fun upsertAll(items: List<ItemEntity>)

    @Query("DELETE FROM items WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("SELECT * FROM items WHERE listId = :listId ORDER BY position, id")
    suspend fun forList(listId: Long): List<ItemEntity>

    @Query("SELECT * FROM items WHERE listId = :listId ORDER BY position, id")
    fun observeForList(listId: Long): Flow<List<ItemEntity>>

    /** Highest id ever handed out (AUTOINCREMENT never reuses one), so ids can be chosen before the insert. */
    @Query(
        "SELECT MAX(COALESCE((SELECT seq FROM sqlite_sequence WHERE name = 'items'), 0), " +
            "COALESCE(MAX(id), 0)) FROM items",
    )
    suspend fun highestId(): Long
}
