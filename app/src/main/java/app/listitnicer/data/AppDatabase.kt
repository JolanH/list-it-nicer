package app.listitnicer.data

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [ListEntity::class], version = 1)
abstract class AppDatabase : RoomDatabase() {
    abstract fun listDao(): ListDao
}
