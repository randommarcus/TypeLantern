package com.typelantern.tv.curriculum

import kotlin.math.max
import kotlin.random.Random

class KeyPerf(val code: Int, val attempts: Int, val errors: Int, val latencySumMs: Long, val latencyCount: Int)
class PairPerf(val pair: Int, val count: Int, val latencySumMs: Long)

class ReviewPlan(val keys: List<Char>, val pairs: List<String>, val lines: List<String>)

/** Builds targeted drills from a profile's accumulated key accuracy / latency and bigram latency. */
object ReviewGenerator {
    const val MIN_ATTEMPTS = 5
    const val MAX_CUSTOM_KEYS = 6

    /** Weakest keys by error rate and slowness relative to the profile's median. Empty if there is too little data. */
    fun weakKeys(stats: List<KeyPerf>, limit: Int = 6): List<Char> {
        val cands = stats.filter { it.attempts >= MIN_ATTEMPTS && it.code in 33..126 }
        if (cands.size < 3) return emptyList()
        val avgs = cands.filter { it.latencyCount > 0 }.map { it.latencySumMs.toDouble() / it.latencyCount }.sorted()
        val median = if (avgs.isEmpty()) 0.0 else avgs[avgs.size / 2]
        fun score(k: KeyPerf): Double {
            val err = k.errors.toDouble() / k.attempts
            val slow = if (median > 0 && k.latencyCount > 0) max(0.0, k.latencySumMs.toDouble() / k.latencyCount / median - 1.0) else 0.0
            return err * 3.0 + slow
        }
        return cands.sortedWith(compareByDescending<KeyPerf> { score(it) }.thenByDescending { it.attempts })
            .take(limit).map { it.code.toChar() }
    }

    /** Slowest letter pairs (both chars letters) seen at least 3 times. */
    fun slowPairs(pairs: List<PairPerf>, limit: Int = 3): List<String> = pairs
        .filter { it.count >= 3 }
        .filter { val a = (it.pair / 128).toChar(); val b = (it.pair % 128).toChar(); a.isLetter() && b.isLetter() }
        .sortedByDescending { it.latencySumMs.toDouble() / it.count }
        .take(limit)
        .map { "${(it.pair / 128).toChar()}${(it.pair % 128).toChar()}" }

    fun smart(keyStats: List<KeyPerf>, pairStats: List<PairPerf>, words: List<String>, random: Random): ReviewPlan? {
        val keys = weakKeys(keyStats)
        if (keys.isEmpty()) return null
        val known = keyStats.filter { it.attempts > 0 }.map { it.code.toChar().lowercaseChar() }.filter { it.isLetter() }.toSet()
        val pairs = slowPairs(pairStats)
        return ReviewPlan(keys, pairs, build(keys, pairs, words, known, random))
    }

    fun custom(keys: List<Char>, words: List<String>, random: Random): ReviewPlan =
        ReviewPlan(keys, emptyList(), build(keys, emptyList(), words, null, random))

    private fun build(keys: List<Char>, pairs: List<String>, words: List<String>, allowed: Set<Char>?, random: Random): List<String> {
        val pool = keys.joinToString("")
        val lines = ArrayList<String>(4)
        lines += DrillGenerator.keyLines(pool, "", 1, random)
        lines += if (pairs.isNotEmpty()) {
            listOf(pairs.joinToString(" ") { "$it $it $it" }.take(DrillGenerator.MAX_LEN).trim())
        } else {
            DrillGenerator.keyLines(pool, "", 1, random)
        }

        val keyLower = keys.map { it.lowercaseChar() }.toSet()
        val eligible = words
            .filter { w -> (allowed == null || w.all { it in allowed }) && w.any { it in keyLower } }
            .sortedByDescending { w -> w.count { it in keyLower } }
            .take(40)
            .shuffled(random)
        if (eligible.size < 4) {
            lines += DrillGenerator.keyLines(pool, "", 2, random)
        } else {
            var i = 0
            repeat(2) {
                lines += buildString {
                    while (i < eligible.size) {
                        val w = eligible[i]
                        val extra = if (isEmpty()) 0 else 1
                        if (length + extra + w.length > DrillGenerator.MAX_LEN) break
                        if (extra == 1) append(' ')
                        append(w)
                        i++
                    }
                }
            }
        }
        return lines.filter { it.isNotBlank() }
    }
}
