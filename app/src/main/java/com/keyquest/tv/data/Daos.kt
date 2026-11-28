package com.keyquest.tv.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    @Query("SELECT * FROM profiles ORDER BY id")
    fun observeAll(): Flow<List<ProfileEntity>>

    @Query("SELECT COUNT(*) FROM profiles")
    suspend fun count(): Int

    @Insert
    suspend fun insert(profile: ProfileEntity): Long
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
}
