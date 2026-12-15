package pl.bbqq.darts.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [PlayerEntity::class, MatchEntity::class, VisitEntity::class],
    version = 1,
    exportSchema = true
)
abstract class DartsDatabase : RoomDatabase() {
    abstract fun playerDao(): PlayerDao
    abstract fun matchDao(): MatchDao
    abstract fun visitDao(): VisitDao

    companion object {
        @Volatile
        private var instance: DartsDatabase? = null

        fun getInstance(context: Context): DartsDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    DartsDatabase::class.java,
                    "bbqq_darts.db"
                ).build().also { instance = it }
            }
        }
    }
}
