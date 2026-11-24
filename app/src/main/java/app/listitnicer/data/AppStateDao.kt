package app.listitnicer.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AppStateDao {
    @Query("SELECT activeListId FROM app_state WHERE id = 0")
    suspend fun activeListId(): Long?

    @Query("SELECT activeListId FROM app_state WHERE id = 0")
    fun observeActiveListId(): Flow<Long?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun set(state: AppStateEntity)
}
