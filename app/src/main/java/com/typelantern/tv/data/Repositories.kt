package com.typelantern.tv.data

import android.content.SharedPreferences
import androidx.room.withTransaction
import com.typelantern.tv.analytics.Streak
import com.typelantern.tv.analytics.Streaks
import java.util.TimeZone
import com.typelantern.tv.typing.BigramDelta
import com.typelantern.tv.curriculum.KeyPerf
import com.typelantern.tv.curriculum.PairPerf
import com.typelantern.tv.typing.KeyDelta
import com.typelantern.tv.typing.TypingEngine
import com.typelantern.tv.typing.TypingMetrics
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class HintMode { IMMEDIATE, DELAYED, OFF }

class SettingsRepository(private val prefs: SharedPreferences) {
    private val _hintMode = MutableStateFlow(HintMode.entries.getOrElse(prefs.getInt(KEY_HINT, 0)) { HintMode.IMMEDIATE })
    val hintMode: StateFlow<HintMode> = _hintMode

    fun setHintMode(mode: HintMode) {
        _hintMode.value = mode
        prefs.edit().putInt(KEY_HINT, mode.ordinal).apply()
    }

    private val _soundOn = MutableStateFlow(prefs.getBoolean(KEY_SOUND, true))
    val soundOn: StateFlow<Boolean> = _soundOn
    private val _clicksOn = MutableStateFlow(prefs.getBoolean(KEY_CLICKS, false))
    val clicksOn: StateFlow<Boolean> = _clicksOn

    fun setSoundOn(on: Boolean) {
        _soundOn.value = on
        prefs.edit().putBoolean(KEY_SOUND, on).apply()
    }

    fun setClicksOn(on: Boolean) {
        _clicksOn.value = on
        prefs.edit().putBoolean(KEY_CLICKS, on).apply()
    }

    fun bestScore(profileId: Long, gameId: String): Int = prefs.getInt("best_${profileId}_$gameId", 0)

    /** Stores [score] if it beats the best; returns the previous best. */
    fun recordScore(profileId: Long, gameId: String, score: Int): Int {
        val prev = bestScore(profileId, gameId)
        if (score > prev) prefs.edit().putInt("best_${profileId}_$gameId", score).apply()
        return prev
    }

    private companion object {
        const val KEY_HINT = "hint_mode"
        const val KEY_SOUND = "sound_on"
        const val KEY_CLICKS = "clicks_on"
    }
}

class ProfileRepository(
    private val dao: ProfileDao,
    private val prefs: SharedPreferences,
    private val scope: CoroutineScope,
) {
    private val activeId = MutableStateFlow(prefs.getLong(KEY_ACTIVE, -1L))

    val all: StateFlow<List<ProfileEntity>> =
        dao.observeAll().stateIn(scope, SharingStarted.Eagerly, emptyList())

    val active: StateFlow<ProfileEntity?> =
        combine(all, activeId) { list, id -> list.firstOrNull { it.id == id } ?: list.firstOrNull() }
            .stateIn(scope, SharingStarted.Eagerly, null)

    init {
        scope.launch { if (dao.count() == 0) create() }
    }

    fun add() {
        scope.launch { if (dao.count() < MAX_PROFILES) create() }
    }

    /** Renames a profile; [name] is cleaned with [cleanName] and ignored if nothing is left. */
    fun rename(id: Long, name: String) {
        val clean = cleanName(name)
        if (clean.isNotEmpty()) scope.launch { dao.rename(id, clean) }
    }

    fun select(id: Long) {
        activeId.value = id
        prefs.edit().putLong(KEY_ACTIVE, id).apply()
    }

    private suspend fun create() {
        val n = dao.count()
        val id = dao.insert(ProfileEntity(name = "Player ${n + 1}", colorIndex = n % PALETTE_SIZE, createdAt = System.currentTimeMillis()))
        select(id)
    }

    companion object {
        const val MAX_PROFILES = 8
        const val MAX_NAME = 14

        /** Trims, collapses spaces, drops control characters and caps the length so names fit on cards. */
        fun cleanName(raw: String): String =
            raw.filter { !it.isISOControl() }.replace(Regex("\\s+"), " ").trim().take(MAX_NAME).trim()
        const val PALETTE_SIZE = 6
        private const val KEY_ACTIVE = "active_profile"
    }
}

class ProgressRepository(private val dao: ProgressDao) {
    fun observe(profileId: Long): Flow<Map<String, LessonProgressEntity>> =
        dao.observe(profileId).map { list -> list.associateBy { it.lessonId } }

    /** Keeps the best WPM / accuracy / stars and sticky [passed]. */
    suspend fun record(profileId: Long, lessonId: String, m: TypingMetrics, passed: Boolean, stars: Int) {
        val e = dao.get(profileId, lessonId)
        dao.put(
            LessonProgressEntity(
                profileId = profileId,
                lessonId = lessonId,
                bestNetWpm = maxOf(e?.bestNetWpm ?: 0f, m.netWpm.toFloat()),
                bestAccuracy = maxOf(e?.bestAccuracy ?: 0f, m.accuracy.toFloat()),
                stars = maxOf(e?.stars ?: 0, stars),
                passed = (e?.passed ?: false) || passed,
                attempts = (e?.attempts ?: 0) + 1,
                lastPlayedAt = System.currentTimeMillis(),
            ),
        )
    }
}

class StatsRepository(private val db: TypeLanternDatabase) {
    private val dao = db.statsDao()

    suspend fun keyPerf(profileId: Long): List<KeyPerf> =
        dao.keyStats(profileId).map { KeyPerf(it.charCode, it.attempts, it.errors, it.latencySumMs, it.latencyCount) }

    suspend fun pairPerf(profileId: Long): List<PairPerf> =
        dao.bigramStats(profileId).map { PairPerf(it.pair, it.count, it.latencySumMs) }

    suspend fun saveSession(
        profileId: Long,
        kind: String,
        refId: String?,
        startedAt: Long,
        metrics: TypingMetrics,
        engine: TypingEngine,
    ) = saveSession(profileId, kind, refId, startedAt, metrics, engine.keyDeltas(), engine.bigramDeltas())

    /** Persists a finished session and folds its per-key and bigram deltas into the cumulative stats. */
    suspend fun saveSession(
        profileId: Long,
        kind: String,
        refId: String?,
        startedAt: Long,
        metrics: TypingMetrics,
        keyDeltas: List<KeyDelta>,
        bigramDeltas: List<BigramDelta>,
    ) = db.withTransaction {
        val keys = dao.keyStats(profileId).associateBy { it.charCode }
        dao.putKeyStats(keyDeltas.map { d ->
            val e = keys[d.code]
            KeyStatEntity(
                profileId, d.code,
                (e?.attempts ?: 0) + d.attempts,
                (e?.errors ?: 0) + d.errors,
                (e?.latencySumMs ?: 0L) + d.latencySumMs,
                (e?.latencyCount ?: 0) + d.latencyCount,
            )
        })
        val pairs = dao.bigramStats(profileId).associateBy { it.pair }
        dao.putBigrams(bigramDeltas.map { d ->
            val e = pairs[d.pair]
            BigramStatEntity(profileId, d.pair, (e?.count ?: 0) + d.count, (e?.latencySumMs ?: 0L) + d.latencySumMs)
        })
        dao.insertSession(
            SessionEntity(
                profileId = profileId, kind = kind, refId = refId, startedAt = startedAt,
                durationMs = metrics.elapsedMs, typedChars = metrics.typed, errors = metrics.errors,
                grossWpm = metrics.grossWpm.toFloat(), netWpm = metrics.netWpm.toFloat(),
                accuracy = metrics.accuracy.toFloat(), consistency = metrics.consistency.toFloat(),
            ),
        )
    }

    fun recentSessions(profileId: Long, limit: Int = 30) = dao.recentSessions(profileId, limit)

    suspend fun recent(profileId: Long, limit: Int = 20) = dao.recent(profileId, limit)
    suspend fun totals(profileId: Long) = dao.totals(profileId)
    suspend fun bestTest(profileId: Long, minAccuracy: Float = 0f) = dao.bestTest(profileId, minAccuracy)
    suspend fun bestByRef(profileId: Long, kind: String) = dao.bestByRef(profileId, kind)

    /** Current and best daily practice streak, in the device's time zone. */
    suspend fun streak(profileId: Long): Streak {
        val now = System.currentTimeMillis()
        val offset = TimeZone.getDefault().getOffset(now).toLong()
        return Streaks.compute(dao.practiceDays(profileId, offset), (now + offset) / 86_400_000L)
    }
}
