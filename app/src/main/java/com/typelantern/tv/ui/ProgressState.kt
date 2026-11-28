package com.typelantern.tv.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.typelantern.tv.curriculum.Course
import com.typelantern.tv.curriculum.Curriculum
import com.typelantern.tv.curriculum.Lesson
import com.typelantern.tv.data.LessonProgressEntity
import com.typelantern.tv.rememberContainer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** Lesson progress of the active profile, keyed by lesson id. `null` until the first load finishes. */
@Composable
fun rememberProgress(): State<Map<String, LessonProgressEntity>?> {
    val container = rememberContainer()
    val profile by container.profiles.active.collectAsStateWithLifecycle()
    val id = profile?.id
    val flow: Flow<Map<String, LessonProgressEntity>?> =
        remember(id) { if (id == null) flowOf(null) else container.progress.observe(id) }
    return flow.collectAsStateWithLifecycle(initialValue = null)
}

/** Where the active profile is on the learning journey. Immutable snapshot of one progress map. */
class Journey(val curriculum: Curriculum, val progress: Map<String, LessonProgressEntity>) {
    val passed: (String) -> Boolean = { progress[it]?.passed == true }
    val done: Int = curriculum.journeyPassed(passed)
    val total: Int = curriculum.journeyLessonCount
    val gamesUnlocked: Boolean = curriculum.gamesUnlocked(passed)
    val fraction: Float get() = if (total == 0) 0f else done.toFloat() / total

    fun isCourseOpen(c: Course) = curriculum.isCourseOpen(c, passed)

    /** The next lesson to do on the journey (first unpassed lesson of the first unfinished course). */
    val next: Pair<Course, Lesson>? = curriculum.journey.firstNotNullOfOrNull { c ->
        c.lessons.firstOrNull { !passed(it.id) }?.let { c to it }
    }
}

/** `null` until progress has loaded. */
@Composable
fun rememberJourney(): Journey? {
    val curriculum = rememberContainer().curriculum
    val progress by rememberProgress()
    val p = progress ?: return null
    return remember(p) { Journey(curriculum, p) }
}
