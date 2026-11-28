package com.typelantern.tv.data

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ProfileEntity::class, KeyStatEntity::class, BigramStatEntity::class,
        SessionEntity::class, LessonProgressEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
abstract class TypeLanternDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun statsDao(): StatsDao
    abstract fun progressDao(): ProgressDao
}

/** Phase 3: lesson progress. Never wipe user data; add a migration for every schema change. */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `lesson_progress` (`profileId` INTEGER NOT NULL, `lessonId` TEXT NOT NULL, " +
                "`bestNetWpm` REAL NOT NULL, `bestAccuracy` REAL NOT NULL, `stars` INTEGER NOT NULL, " +
                "`passed` INTEGER NOT NULL, `attempts` INTEGER NOT NULL, `lastPlayedAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`profileId`, `lessonId`), " +
                "FOREIGN KEY(`profileId`) REFERENCES `profiles`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
        )
    }
}
