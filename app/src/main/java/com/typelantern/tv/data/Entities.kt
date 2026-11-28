package com.typelantern.tv.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val colorIndex: Int,
    val createdAt: Long,
)

/** Cumulative per-key stats. [charCode] is the ASCII code of the expected character. */
@Entity(
    tableName = "key_stats",
    primaryKeys = ["profileId", "charCode"],
    foreignKeys = [ForeignKey(ProfileEntity::class, ["id"], ["profileId"], onDelete = ForeignKey.CASCADE)],
)
data class KeyStatEntity(
    val profileId: Long,
    val charCode: Int,
    val attempts: Int,
    val errors: Int,
    val latencySumMs: Long,
    val latencyCount: Int,
)

/** Cumulative key-pair latency. [pair] = previousChar * 128 + currentChar (ASCII), as produced by TypingEngine. */
@Entity(
    tableName = "bigram_stats",
    primaryKeys = ["profileId", "pair"],
    foreignKeys = [ForeignKey(ProfileEntity::class, ["id"], ["profileId"], onDelete = ForeignKey.CASCADE)],
)
data class BigramStatEntity(
    val profileId: Long,
    val pair: Int,
    val count: Int,
    val latencySumMs: Long,
)

/** Best result per lesson. A lesson is unlocked when the previous lesson in its course is [passed]. */
@Entity(
    tableName = "lesson_progress",
    primaryKeys = ["profileId", "lessonId"],
    foreignKeys = [ForeignKey(ProfileEntity::class, ["id"], ["profileId"], onDelete = ForeignKey.CASCADE)],
)
data class LessonProgressEntity(
    val profileId: Long,
    val lessonId: String,
    val bestNetWpm: Float,
    val bestAccuracy: Float,
    val stars: Int,
    val passed: Boolean,
    val attempts: Int,
    val lastPlayedAt: Long,
)

@Entity(
    tableName = "sessions",
    foreignKeys = [ForeignKey(ProfileEntity::class, ["id"], ["profileId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("profileId", "startedAt")],
)
data class SessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Long,
    /** "lesson", "review", "test", "game" */
    val kind: String,
    /** lesson/test/game id, if any */
    val refId: String?,
    val startedAt: Long,
    val durationMs: Long,
    val typedChars: Int,
    val errors: Int,
    val grossWpm: Float,
    val netWpm: Float,
    val accuracy: Float,
    val consistency: Float,
)
