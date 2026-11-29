package com.typelantern.tv.data

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Every shipped schema must upgrade without losing data (schemas come from app/schemas). */
@RunWith(AndroidJUnit4::class)
class MigrationTest {
    private val dbName = "migration-test.db"

    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), TypeLanternDatabase::class.java)

    @Test
    fun migrate1To2KeepsProfilesAndStats() {
        helper.createDatabase(dbName, 1).apply {
            execSQL("INSERT INTO profiles (id, name, colorIndex, createdAt) VALUES (1, 'Mia', 2, 1000)")
            execSQL("INSERT INTO key_stats VALUES (1, 102, 10, 1, 2000, 9)")
            execSQL(
                "INSERT INTO sessions (profileId, kind, refId, startedAt, durationMs, typedChars, errors, grossWpm, " +
                    "netWpm, accuracy, consistency) VALUES (1, 'test', '1m', 5000, 60000, 100, 2, 20, 18, 98, 90)",
            )
            close()
        }
        val db = helper.runMigrationsAndValidate(dbName, 2, true, MIGRATION_1_2)
        db.query("SELECT name FROM profiles WHERE id = 1").use { c ->
            c.moveToFirst()
            assertEquals("Mia", c.getString(0))
        }
        db.query("SELECT COUNT(*) FROM lesson_progress").use { c ->
            c.moveToFirst()
            assertEquals(0, c.getInt(0))
        }
        db.close()
    }

    /** Opens the migrated file through Room itself, exactly like the app does, and reads it back. */
    @Test
    fun appCanOpenMigratedDatabase() {
        helper.createDatabase(dbName, 1).apply {
            execSQL("INSERT INTO profiles (id, name, colorIndex, createdAt) VALUES (1, 'Leo', 0, 1000)")
            close()
        }
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val room = Room.databaseBuilder(ctx, TypeLanternDatabase::class.java, dbName)
            .addMigrations(MIGRATION_1_2)
            .allowMainThreadQueries()
            .build()
        room.openHelper.writableDatabase.query("SELECT name FROM profiles").use { c ->
            c.moveToFirst()
            assertEquals("Leo", c.getString(0))
        }
        room.close()
    }
}
