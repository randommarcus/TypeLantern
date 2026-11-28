package com.typelantern.tv.typing

import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

enum class KeyResult { CORRECT, WRONG, COMPLETE, IGNORED }

data class TypingMetrics(
    val grossWpm: Double,
    val netWpm: Double,
    val kpm: Double,
    val accuracy: Double,
    val consistency: Double,
    val typed: Int,
    val errors: Int,
    val elapsedMs: Long,
) {
    companion object {
        val EMPTY = TypingMetrics(0.0, 0.0, 0.0, 100.0, 100.0, 0, 0, 0)
    }
}

class KeyDelta(val code: Int, val attempts: Int, val errors: Int, val latencySumMs: Long, val latencyCount: Int)

/** [pair] = previousChar * 128 + currentChar, ASCII only. */
class BigramDelta(val pair: Int, val count: Int, val latencySumMs: Long)

/**
 * Pure-Kotlin typing session over a fixed [target]. Stop-on-error: a wrong key is counted against the
 * expected key and the cursor stays put. Keystroke path uses fixed arrays and does not allocate.
 * Timestamps are passed in (use KeyEvent.eventTime) so behaviour is deterministic and testable.
 */
class TypingEngine(val target: String) {
    var position = 0
        private set
    var correct = 0
        private set
    var errors = 0
        private set
    var startMs = -1L
        private set
    var endMs = -1L
        private set

    private var lastCorrectMs = -1L
    private var prevCode = -1

    private val keyAttempts = IntArray(ASCII)
    private val keyErrors = IntArray(ASCII)
    private val keyLatencySum = LongArray(ASCII)
    private val keyLatencyCount = IntArray(ASCII)
    private val bigramCount = IntArray(ASCII * ASCII)
    private val bigramLatencySum = LongArray(ASCII * ASCII)

    private var latCount = 0
    private var latSum = 0L
    private var latSumSq = 0.0

    val isComplete: Boolean get() = position >= target.length
    val expected: Char? get() = target.getOrNull(position)

    fun onChar(c: Char, timeMs: Long): KeyResult {
        if (isComplete) return KeyResult.IGNORED
        if (startMs < 0) startMs = timeMs
        val want = target[position]
        val w = want.code
        val ascii = w < ASCII

        if (c != want) {
            errors++
            if (ascii) {
                keyAttempts[w]++
                keyErrors[w]++
            }
            return KeyResult.WRONG
        }

        correct++
        if (ascii) keyAttempts[w]++
        if (lastCorrectMs >= 0) {
            val lat = min(max(timeMs - lastCorrectMs, 0L), MAX_LATENCY_MS)
            latCount++
            latSum += lat
            latSumSq += lat.toDouble() * lat
            if (ascii) {
                keyLatencySum[w] += lat
                keyLatencyCount[w]++
                if (prevCode in 0 until ASCII) {
                    val idx = prevCode * ASCII + w
                    bigramCount[idx]++
                    bigramLatencySum[idx] += lat
                }
            }
        }
        lastCorrectMs = timeMs
        prevCode = w
        position++
        if (isComplete) {
            endMs = timeMs
            return KeyResult.COMPLETE
        }
        return KeyResult.CORRECT
    }

    fun metrics(nowMs: Long): TypingMetrics {
        if (startMs < 0) return TypingMetrics.EMPTY
        val end = if (endMs >= 0) endMs else nowMs
        val elapsed = max(end - startMs, 1000L)
        val minutes = elapsed / 60000.0
        val typed = correct + errors
        val gross = typed / 5.0 / minutes
        val net = max(0.0, gross - errors / minutes)
        val accuracy = if (typed == 0) 100.0 else correct * 100.0 / typed
        var consistency = 100.0
        if (latCount >= 2) {
            val mean = latSum.toDouble() / latCount
            val variance = max(0.0, latSumSq / latCount - mean * mean)
            if (mean > 0) consistency = (100.0 * (1.0 - sqrt(variance) / mean)).coerceIn(0.0, 100.0)
        }
        return TypingMetrics(gross, net, typed / minutes, accuracy, consistency, typed, errors, elapsed)
    }

    fun keyDeltas(): List<KeyDelta> = (0 until ASCII)
        .filter { keyAttempts[it] > 0 }
        .map { KeyDelta(it, keyAttempts[it], keyErrors[it], keyLatencySum[it], keyLatencyCount[it]) }

    fun bigramDeltas(): List<BigramDelta> = (0 until ASCII * ASCII)
        .filter { bigramCount[it] > 0 }
        .map { BigramDelta(it, bigramCount[it], bigramLatencySum[it]) }

    companion object {
        const val ASCII = 128
        const val MAX_LATENCY_MS = 3000L
    }
}
