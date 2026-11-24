package app.listitnicer.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ListDao {
    @Insert
    suspend fun insert(list: ListEntity): Long

    @Query("SELECT * FROM lists ORDER BY panelOrder, id")
    suspend fun all(): List<ListEntity>

    @Query("SELECT * FROM lists ORDER BY panelOrder, id")
    fun observeAll(): Flow<List<ListEntity>>

    @Query("SELECT * FROM lists WHERE id = :id")
    suspend fun byId(id: Long): ListEntity?

    @Query("SELECT * FROM lists ORDER BY panelOrder, id LIMIT 1")
    suspend fun firstInPanelOrder(): ListEntity?

    @Query("SELECT MIN(panelOrder) FROM lists")
    suspend fun minPanelOrder(): Int?

    @Query("UPDATE lists SET name = :name WHERE id = :id")
    suspend fun rename(
        id: Long,
        name: String,
    ): Int

    @Query("UPDATE lists SET panelOrder = :panelOrder WHERE id = :id")
    suspend fun setPanelOrder(
        id: Long,
        panelOrder: Int,
    )

    @Query("DELETE FROM lists WHERE id = :id")
    suspend fun delete(id: Long)
}
