package com.mhuang.multiplymonsters.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [FactProgressEntity::class, GhostRunEntity::class, RaceAttemptEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun factProgressDao(): FactProgressDao
    abstract fun ghostRunDao(): GhostRunDao
    abstract fun raceAttemptDao(): RaceAttemptDao

    companion object {
        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "multiply_monsters.db")
                .fallbackToDestructiveMigration()
                .build()
    }
}
