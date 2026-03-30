package ai.gruha.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ProjectEntity::class, DesignEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class GruhaDatabase : RoomDatabase() {
    abstract fun gruhaDao(): GruhaDao

    companion object {
        fun get(context: Context): GruhaDatabase =
            Room.databaseBuilder(context, GruhaDatabase::class.java, "gruha.db")
                .fallbackToDestructiveMigration()
                .build()
    }
}
