package com.ochedarts.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [PlayerEntity::class, MatchEntity::class, VisitEntity::class],
    version = 1,
    exportSchema = true
)
abstract class OcheDatabase : RoomDatabase() {
    abstract fun playerDao(): PlayerDao
    abstract fun matchDao(): MatchDao
    abstract fun visitDao(): VisitDao

    companion object {
        @Volatile
        private var instance: OcheDatabase? = null

        fun getInstance(context: Context): OcheDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    OcheDatabase::class.java,
                    "oche_darts.db"
                ).build().also { instance = it }
            }
        }
    }
}
