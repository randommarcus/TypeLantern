package com.keyquest.tv.analytics

import com.keyquest.tv.curriculum.DrillGenerator
import kotlin.math.max
import kotlin.random.Random

/** Certificate levels, earned by a typing-test net WPM at >= [Milestones.MIN_ACCURACY]% accuracy. */
data class Milestone(val title: String, val wpm: Int)

object Milestones {
    const val MIN_ACCURACY = 90f
    val all = listOf(
        Milestone("Bronze Keys", 10),
        Milestone("Silver Keys", 20),
        Milestone("Gold Keys", 30),
        Milestone("Rocket Typist", 40),
        Milestone("Keyboard Legend", 60),
    )

    fun earned(bestWpm: Double): Milestone? = all.lastOrNull { bestWpm >= it.wpm }
    fun next(bestWpm: Double): Milestone? = all.firstOrNull { bestWpm < it.wpm }
}

data class Streak(val current: Int, val best: Int)

fun daysText(n: Int) = if (n == 1) "1 day" else "$n days"

object Streaks {
    /**
     * [days] are local epoch days with practice (any order, duplicates allowed). The current streak counts back
     * from today, or from yesterday so a streak is not "lost" before today's practice.
     */
    fun compute(days: List<Long>, today: Long): Streak {
        val d = days.distinct().sortedDescending()
        if (d.isEmpty()) return Streak(0, 0)
        var best = 1
        var run = 1
        for (i in 1 until d.size) {
            run = if (d[i - 1] - d[i] == 1L) run + 1 else 1
            best = max(best, run)
        }
        var current = 0
        if (d[0] >= today - 1) {
            current = 1
            for (i in 1 until d.size) {
                if (d[i - 1] - d[i] == 1L) current++ else break
            }
        }
        return Streak(current, best)
    }
}

data class DiplomaData(
    val name: String,
    val milestone: Milestone?,
    val bestWpm: Double,
    val bestAccuracy: Double,
    val lessonsPassed: Int,
    val streak: Streak,
    val dateText: String,
)

/** Plain-text QR payload: any phone camera shows it, no server or internet needed. */
fun qrPayload(d: DiplomaData): String = buildString {
    appendLine("KeyQuest Certificate")
    appendLine("Name: ${d.name}")
    appendLine("Level: ${d.milestone?.title ?: "In training"}")
    if (d.bestWpm > 0) appendLine("Best test: %.0f WPM, %.0f%% accuracy".format(d.bestWpm, d.bestAccuracy))
    appendLine("Lessons passed: ${d.lessonsPassed}")
    appendLine("Practice streak: ${daysText(d.streak.current)} (best ${d.streak.best})")
    append("Date: ${d.dateText}")
}

/** Builds long, line-wrapped test text from the bundled passages. */
object TestText {
    /** Enough text for 120 WPM, so nobody runs out before the timer. */
    const val CHARS_PER_MINUTE = 600

    fun passages(raw: String): List<String> = raw.split(Regex("\\n\\s*\\n"))
        .map { it.replace(Regex("\\s+"), " ").trim() }
        .filter { it.isNotEmpty() }

    fun build(passages: List<String>, minutes: Int, random: Random, maxLen: Int = DrillGenerator.MAX_LEN): List<String> {
        if (passages.isEmpty()) return emptyList()
        val target = minutes * CHARS_PER_MINUTE
        val words = ArrayList<String>()
        var count = 0
        while (count < target) {
            for (p in passages.shuffled(random)) {
                for (w in p.split(' ')) {
                    words += w
                    count += w.length + 1
                }
                if (count >= target) break
            }
        }
        val lines = ArrayList<String>()
        val sb = StringBuilder()
        for (w in words) {
            if (sb.isNotEmpty() && sb.length + 1 + w.length > maxLen) {
                lines += sb.toString()
                sb.clear()
            }
            if (sb.isNotEmpty()) sb.append(' ')
            sb.append(w)
        }
        if (sb.isNotEmpty()) lines += sb.toString()
        return lines
    }
}
