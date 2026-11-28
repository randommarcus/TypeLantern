package com.typelantern.tv.curriculum

import android.content.Context
import org.json.JSONObject

/**
 * courses.json format (see assets/curriculum). A course with "cumulative": true builds each lesson's pool from
 * the union of all "new" keys so far; otherwise a lesson needs its own "pool" (or falls back to "new").
 */
object CurriculumParser {
    fun parse(coursesJson: String, wordsText: String): Curriculum {
        val arr = JSONObject(coursesJson).getJSONArray("courses")
        val courses = (0 until arr.length()).map { ci ->
            val c = arr.getJSONObject(ci)
            val cumulative = c.optBoolean("cumulative", false)
            // "base": keys already learned in earlier courses. In the pool, but not weighted as new.
            val acc = StringBuilder(c.optString("base", ""))
            val la = c.getJSONArray("lessons")
            val lessons = (0 until la.length()).map { li ->
                val l = la.getJSONObject(li)
                val new = l.optString("new", "")
                if (cumulative) acc.append(new)
                val explicit = l.optString("pool", "")
                val pool = when {
                    explicit.isNotEmpty() -> explicit
                    cumulative -> acc.toString()
                    else -> new
                }.toList().distinct().joinToString("")
                val lines = l.optJSONArray("lines")?.let { a -> (0 until a.length()).map { a.getString(it) } } ?: emptyList()
                Lesson(
                    id = l.getString("id"),
                    title = l.getString("title"),
                    newKeys = new,
                    pool = pool,
                    kind = LessonKind.valueOf(l.getString("kind").uppercase()),
                    lines = lines,
                    lineCount = l.optInt("count", 4),
                    topWords = l.optInt("top", 0),
                    tip = l.optString("tip", ""),
                )
            }
            Course(
                id = c.getString("id"),
                title = c.getString("title"),
                subtitle = c.optString("subtitle", ""),
                accent = ci,
                layoutId = c.optString("layout", "us-qwerty"),
                minAccuracy = c.optInt("minAccuracy", 90),
                minWpm = c.optInt("minWpm", 0),
                lessons = lessons,
                icon = c.optString("icon", ""),
            )
        }
        return Curriculum(courses, wordsText.split(Regex("\\s+")).filter { it.isNotEmpty() })
    }

    fun load(context: Context): Curriculum {
        fun read(name: String) = context.assets.open("curriculum/$name").bufferedReader().use { it.readText() }
        return parse(read("courses.json"), read("words.txt"))
    }
}
