package com.keyquest.tv.data

import android.content.SharedPreferences
import androidx.room.withTransaction
import com.keyquest.tv.typing.BigramDelta
import com.keyquest.tv.typing.KeyDelta
import com.keyquest.tv.typing.TypingMetrics
import kotlinx.coroutines.CoroutineScope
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

    private companion object {
        const val KEY_HINT = "hint_mode"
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
        const val PALETTE_SIZE = 6
        private const val KEY_ACTIVE = "active_profile"
    }
}

class StatsRepository(private val db: KeyQuestDatabase) {
    private val dao = db.statsDao()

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
}
