package com.keyquest.tv.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Button
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.keyquest.tv.curriculum.Course
import com.keyquest.tv.curriculum.DrillGenerator
import com.keyquest.tv.curriculum.Lesson
import com.keyquest.tv.rememberContainer
import com.keyquest.tv.typing.KeyboardLayouts
import com.keyquest.tv.typing.TypingMetrics
import com.keyquest.tv.ui.components.ResultStats
import kotlin.random.Random

@Composable
fun LessonScreen(
    courseId: String,
    lessonId: String,
    hasKeyboard: Boolean,
    onNext: (String) -> Unit,
    onBack: () -> Unit,
) {
    val container = rememberContainer()
    val curriculum = container.curriculum
    val course = curriculum.course(courseId)
    val lesson = curriculum.lesson(courseId, lessonId)
    if (course == null || lesson == null) {
        PlaceholderScreen("Lesson", "This lesson could not be found.", onBack)
        return
    }
    val lines = remember(lessonId) { DrillGenerator.generate(lesson, curriculum.words, Random(System.nanoTime())) }

    TypingPlayer(
        title = lesson.title,
        lines = lines,
        layout = KeyboardLayouts.byId(course.layoutId),
        hasKeyboard = hasKeyboard,
        onSave = { profileId, startedAt, m, engine ->
            container.stats.saveSession(profileId, "lesson", lesson.id, startedAt, m, engine)
            container.progress.record(profileId, lesson.id, m, course.isPass(m), course.stars(m))
        },
        result = { m, retry ->
            LessonResult(m, course, lesson, next = course.next(lesson.id), onNext = onNext, onRetry = retry, onBack = onBack)
        },
    )
}

@Composable
private fun LessonResult(
    m: TypingMetrics,
    course: Course,
    lesson: Lesson,
    next: Lesson?,
    onNext: (String) -> Unit,
    onRetry: () -> Unit,
    onBack: () -> Unit,
) {
    val passed = course.isPass(m)
    val stars = course.stars(m)
    val primary = remember { FocusRequester() }
    LaunchedEffect(Unit) { primary.requestFocus() }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            text = if (passed) "Lesson complete!  " + "★".repeat(stars) + "☆".repeat(3 - stars) else "Nearly there!",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        if (!passed) {
            Text(
                "To pass: ${course.minAccuracy}% accuracy" + if (course.minWpm > 0) " and ${course.minWpm} WPM." else ".",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        ResultStats(m)
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            val canAdvance = passed && next != null
            if (canAdvance) {
                Button(onClick = { onNext(next!!.id) }, modifier = Modifier.focusRequester(primary)) { Text("Next lesson") }
                Button(onClick = onRetry) { Text("Try again") }
            } else {
                Button(onClick = onRetry, modifier = Modifier.focusRequester(primary)) { Text("Try again") }
            }
            Button(onClick = onBack) { Text(if (passed && next == null) "Course complete!" else "Back") }
        }
    }
}
