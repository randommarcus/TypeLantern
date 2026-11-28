package com.keyquest.tv.data

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [ProfileEntity::class, KeyStatEntity::class, BigramStatEntity::class, SessionEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class KeyQuestDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun statsDao(): StatsDao
}
