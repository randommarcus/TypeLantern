package com.typelantern.tv.curriculum

import kotlin.random.Random

/** Builds drill lines (each at most [MAX_LEN] chars so they fit one TV line) from a lesson's pool. */
object DrillGenerator {
    const val MAX_LEN = 30
    private const val CLOSERS = ".,;:!?'\""

    fun generate(lesson: Lesson, words: List<String>, random: Random): List<String> = when (lesson.kind) {
        LessonKind.TEXT -> lesson.lines
        LessonKind.KEYS -> keyLines(lesson.pool, lesson.newKeys, lesson.lineCount, random)
        LessonKind.WORDS ->
            wordLines(lesson, words, lesson.lineCount, random) ?: keyLines(lesson.pool, lesson.newKeys, lesson.lineCount, random)
        LessonKind.MIX -> {
            val keyCount = lesson.lineCount / 2
            val w = wordLines(lesson, words, lesson.lineCount - keyCount, random)
            if (w == null) {
                keyLines(lesson.pool, lesson.newKeys, lesson.lineCount, random)
            } else {
                val k = keyLines(lesson.pool, lesson.newKeys, keyCount, random)
                w.flatMapIndexed { i, line -> listOfNotNull(line, k.getOrNull(i)) }
            }
        }
    }

    /** Groups of 2-4 random pool characters; new keys are drawn three times as often. */
    fun keyLines(pool: String, newKeys: String, count: Int, random: Random): List<String> {
        val base = pool.filter { !it.isWhitespace() }
        if (base.isEmpty()) return emptyList()
        val bag = ArrayList<Char>()
        base.forEach { bag.add(it) }
        newKeys.filter { !it.isWhitespace() }.forEach { c -> repeat(2) { bag.add(c) } }
        return List(count) {
            buildString {
                while (true) {
                    val g = random.nextInt(2, 5)
                    val extra = if (isEmpty()) 0 else 1
                    if (length + extra + g > MAX_LEN) break
                    if (extra == 1) append(' ')
                    repeat(g) { append(bag[random.nextInt(bag.size)]) }
                }
            }
        }
    }

    /** Returns null when the pool allows fewer than 5 words, so callers can fall back to key groups. */
    fun wordLines(lesson: Lesson, words: List<String>, count: Int, random: Random): List<String>? {
        val poolLower = lesson.pool.lowercase().filter { it.isLetter() }.toSet()
        val src = if (lesson.topWords > 0) words.take(lesson.topWords) else words
        val eligible = src.filter { w -> w.isNotEmpty() && w.all { it in poolLower } }
        if (eligible.size < 5) return null

        val capLesson = lesson.newKeys.any { it.isUpperCase() }
        val newUpper = lesson.newKeys.filter { it.isUpperCase() }.toSet()
        val newLower = lesson.newKeys.lowercase().toSet()
        val priority = eligible.filter { w -> if (capLesson) w[0].uppercaseChar() in newUpper else w.any { it in newLower } }
        val capProb = when {
            capLesson -> 0.6
            lesson.pool.any { it.isUpperCase() } -> 0.2
            else -> 0.0
        }
        val closers = lesson.pool.filter { it in CLOSERS }

        return List(count) {
            buildString {
                while (true) {
                    var w = if (priority.isNotEmpty() && random.nextDouble() < 0.6) {
                        priority[random.nextInt(priority.size)]
                    } else {
                        eligible[random.nextInt(eligible.size)]
                    }
                    if (capProb > 0 && w[0].uppercaseChar() in lesson.pool && random.nextDouble() < capProb) {
                        w = w.replaceFirstChar { it.uppercaseChar() }
                    }
                    if (closers.isNotEmpty() && random.nextDouble() < 0.25) w += closers[random.nextInt(closers.length)]
                    val extra = if (isEmpty()) 0 else 1
                    if (length + extra + w.length > MAX_LEN) break
                    if (extra == 1) append(' ')
                    append(w)
                }
            }
        }
    }
}
