package com.typelantern.tv.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.typelantern.tv.typing.BigramDelta
import com.typelantern.tv.typing.KeyDelta
import com.typelantern.tv.typing.TypingMetrics
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Real SQLite on the device: DAOs, the stats merge and lesson progress rules. */
@RunWith(AndroidJUnit4::class)
class RepositoryTest {
    private lateinit var db: TypeLanternDatabase
    private var profileId = 0L

    @Before
    fun setUp() = runBlocking {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(ctx, TypeLanternDatabase::class.java).build()
        profileId = db.profileDao().insert(ProfileEntity(name = "Player 1", colorIndex = 0, createdAt = 1))
    }

    @After
    fun tearDown() = db.close()

    private fun metrics(wpm: Double, acc: Double) = TypingMetrics(wpm, wpm, wpm * 5, acc, 90.0, 50, 1, 30_000)

    @Test
    fun renameStoresCleanName() = runBlocking {
        db.profileDao().rename(profileId, ProfileRepository.cleanName("  Mia   Rose\n "))
        assertEquals("Mia Rose", db.profileDao().observeAll().first().single().name)
    }

    @Test
    fun progressKeepsBestAndStaysPassed() = runBlocking {
        val repo = ProgressRepository(db.progressDao())
        repo.record(profileId, "jr-02", metrics(20.0, 97.0), passed = true, stars = 2)
        repo.record(profileId, "jr-02", metrics(10.0, 70.0), passed = false, stars = 0)
        val p = repo.observe(profileId).first().getValue("jr-02")
        assertTrue(p.passed)
        assertEquals(2, p.stars)
        assertEquals(20f, p.bestNetWpm)
        assertEquals(97f, p.bestAccuracy)
        assertEquals(2, p.attempts)
    }

    @Test
    fun sessionsMergeKeyAndPairStats() = runBlocking {
        val stats = StatsRepository(db)
        val keys = listOf(KeyDelta('f'.code, 10, 1, 2000, 9))
        val pairs = listOf(BigramDelta(('f'.code shl 8) or 'j'.code, 4, 800))
        stats.saveSession(profileId, "lesson", "jr-02", 1000, metrics(15.0, 95.0), keys, pairs)
        stats.saveSession(profileId, "lesson", "jr-02", 2000, metrics(18.0, 96.0), keys, pairs)
        val f = stats.keyPerf(profileId).single()
        assertEquals(20, f.attempts)
        assertEquals(2, f.errors)
        assertEquals(8, stats.pairPerf(profileId).single().count)
        assertEquals(2, stats.totals(profileId).sessions)
        assertEquals(18f, stats.bestByRef(profileId, "lesson").single().best)
    }

    @Test
    fun deletingProfileCascades() = runBlocking {
        StatsRepository(db).saveSession(profileId, "test", "1m", 1, metrics(10.0, 90.0), emptyList(), emptyList())
        db.openHelper.writableDatabase.execSQL("DELETE FROM profiles WHERE id = $profileId")
        assertEquals(0, db.statsDao().totals(profileId).sessions)
    }
}
