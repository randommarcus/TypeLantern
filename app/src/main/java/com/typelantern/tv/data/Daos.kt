package com.typelantern.tv.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

data class Totals(val sessions: Int, val totalMs: Long)

data class RefBest(val refId: String?, val best: Float)

@Dao
interface ProfileDao {
    @Query("SELECT * FROM profiles ORDER BY id")
    fun observeAll(): Flow<List<ProfileEntity>>

    @Query("SELECT COUNT(*) FROM profiles")
    suspend fun count(): Int

    @Insert
    suspend fun insert(profile: ProfileEntity): Long

    @Query("UPDATE profiles SET name = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String)
}

@Dao
interface ProgressDao {
    @Query("SELECT * FROM lesson_progress WHERE profileId = :profileId")
    fun observe(profileId: Long): Flow<List<LessonProgressEntity>>

    @Query("SELECT * FROM lesson_progress WHERE profileId = :profileId AND lessonId = :lessonId")
    suspend fun get(profileId: Long, lessonId: String): LessonProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(item: LessonProgressEntity)
}

@Dao
interface StatsDao {
    @Query("SELECT * FROM key_stats WHERE profileId = :profileId")
    suspend fun keyStats(profileId: Long): List<KeyStatEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putKeyStats(items: List<KeyStatEntity>)

    @Query("SELECT * FROM bigram_stats WHERE profileId = :profileId")
    suspend fun bigramStats(profileId: Long): List<BigramStatEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putBigrams(items: List<BigramStatEntity>)

    @Insert
    suspend fun insertSession(session: SessionEntity): Long

    @Query("SELECT * FROM sessions WHERE profileId = :profileId ORDER BY startedAt DESC LIMIT :limit")
    fun recentSessions(profileId: Long, limit: Int): Flow<List<SessionEntity>>

    @Query("SELECT * FROM sessions WHERE profileId = :profileId ORDER BY startedAt DESC LIMIT :limit")
    suspend fun recent(profileId: Long, limit: Int): List<SessionEntity>

    /** Local epoch days (startedAt shifted by the time-zone offset) on which the profile practised. */
    @Query("SELECT DISTINCT (startedAt + :offsetMs) / 86400000 FROM sessions WHERE profileId = :profileId ORDER BY 1 DESC")
    suspend fun practiceDays(profileId: Long, offsetMs: Long): List<Long>

    @Query("SELECT COUNT(*) AS sessions, COALESCE(SUM(durationMs), 0) AS totalMs FROM sessions WHERE profileId = :profileId")
    suspend fun totals(profileId: Long): Totals

    @Query(
        "SELECT * FROM sessions WHERE profileId = :profileId AND kind = 'test' AND accuracy >= :minAccuracy " +
            "ORDER BY netWpm DESC LIMIT 1",
    )
    suspend fun bestTest(profileId: Long, minAccuracy: Float): SessionEntity?

    @Query("SELECT refId, MAX(netWpm) AS best FROM sessions WHERE profileId = :profileId AND kind = :kind GROUP BY refId")
    suspend fun bestByRef(profileId: Long, kind: String): List<RefBest>
}
