package com.typelantern.tv.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import com.typelantern.tv.ui.components.LanternButton
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.typelantern.tv.curriculum.Course
import com.typelantern.tv.curriculum.DrillGenerator
import com.typelantern.tv.curriculum.Lesson
import com.typelantern.tv.rememberContainer
import com.typelantern.tv.typing.KeyboardLayout
import com.typelantern.tv.typing.KeyboardLayouts
import com.typelantern.tv.typing.TypingMetrics
import com.typelantern.tv.ui.components.Art
import com.typelantern.tv.ui.components.HAND_ASPECT
import com.typelantern.tv.ui.components.HandGuide
import com.typelantern.tv.ui.components.Keycap
import com.typelantern.tv.ui.components.Mascot
import com.typelantern.tv.ui.components.NoKeyboardChip
import com.typelantern.tv.ui.components.ResultLayout
import com.typelantern.tv.ui.components.SpeechBubble
import com.typelantern.tv.ui.components.TvScaffold
import com.typelantern.tv.ui.components.color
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
    val layout = KeyboardLayouts.byId(course.layoutId)
    var started by rememberSaveable(lessonId) { mutableStateOf(false) }
    if (!started) {
        LessonIntro(course, lesson, layout, hasKeyboard) { started = true }
        return
    }
    val lines = remember(lessonId) { DrillGenerator.generate(lesson, curriculum.words, Random(System.nanoTime())) }

    TypingPlayer(
        title = lesson.title,
        lines = lines,
        layout = layout,
        hasKeyboard = hasKeyboard,
        onSave = { profileId, startedAt, m, engine ->
            container.stats.saveSession(profileId, "lesson", lesson.id, startedAt, m, engine)
            container.progress.record(profileId, lesson.id, m, course.isPass(m), course.stars(m))
        },
        result = { m, retry ->
            LessonResult(m, course, next = course.next(lesson.id), onNext = onNext, onRetry = retry, onBack = onBack)
        },
    )
}

/** Fingers (bitmask) that type [keys] on [layout], for lighting up the hand guide. */
private fun fingerMask(layout: KeyboardLayout, keys: String): Int {
    var mask = 0
    for (ch in keys) {
        val t = layout.locate(ch) ?: continue
        mask = mask or (1 shl layout.keys[t.keyId].finger.ordinal)
        if (t.shiftKeyId >= 0) mask = mask or (1 shl layout.keys[t.shiftKeyId].finger.ordinal)
    }
    return mask
}

/**
 * "Get ready" card before a lesson: Lumi explains the tip, the new keys are shown as big keycaps in their
 * finger colours and the hands light up the fingers that type them. Space, Enter or the Start button begins.
 */
@Composable
private fun LessonIntro(course: Course, lesson: Lesson, layout: KeyboardLayout, hasKeyboard: Boolean, onStart: () -> Unit) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    val keys = remember(lesson.id) { lesson.newKeys.toList().distinct() }
    val mask = remember(lesson.id) { fingerMask(layout, lesson.newKeys) }
    val oneHand = layout.unitsWide < 8f

    TvScaffold(
        title = lesson.title,
        art = Art.forCourse(course.icon),
        trailing = { if (!hasKeyboard) NoKeyboardChip() },
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .onPreviewKeyEvent { e ->
                    if (e.type == KeyEventType.KeyDown && (e.key == Key.Spacebar || e.key == Key.Enter || e.key == Key.NumPadEnter)) {
                        onStart()
                        true
                    } else {
                        false
                    }
                },
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Mascot(Modifier.size(120.dp))
                SpeechBubble(lesson.tip.ifEmpty { "Ready? Let's go!" })
            }
            Row(
                Modifier.fillMaxWidth().weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
            ) {
                if (!oneHand) HandGuide(isLeft = true, active = { mask }, modifier = Modifier.height(190.dp).aspectRatio(HAND_ASPECT))
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    if (keys.isNotEmpty()) {
                        Text(
                            if (keys.size == 1) "New key" else "New keys",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        val shown = keys.take(6)
                        val size = if (shown.size > 3) 72.dp else 104.dp
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            shown.forEach { ch ->
                                val t = layout.locate(ch)
                                Keycap(ch.toString(), t?.let { layout.keys[it.keyId].finger.color() } ?: MaterialTheme.colorScheme.primary, size = size)
                            }
                        }
                        if (keys.size > shown.size) {
                            Text("and ${keys.size - shown.size} more", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        Text(
                            "Practice time!",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    LanternButton(onClick = onStart, modifier = Modifier.focusRequester(focus).width(320.dp)) {
                        Text("Start  (press Space)", style = MaterialTheme.typography.titleLarge)
                    }
                }
                HandGuide(isLeft = false, active = { mask }, modifier = Modifier.height(190.dp).aspectRatio(HAND_ASPECT))
            }
        }
    }
}

@Composable
private fun LessonResult(
    m: TypingMetrics,
    course: Course,
    next: Lesson?,
    onNext: (String) -> Unit,
    onRetry: () -> Unit,
    onBack: () -> Unit,
) {
    val passed = course.isPass(m)
    val stars = course.stars(m)
    val primary = remember { FocusRequester() }
    LaunchedEffect(Unit) { primary.requestFocus() }

    ResultLayout(
        title = when {
            !passed -> "Nearly there!"
            stars == 3 -> "Perfect glow!"
            else -> "Lantern lit!"
        },
        m = m,
        celebrate = passed,
        stars = if (passed) stars else null,
        message = if (passed) {
            if (next == null) "You lit every lantern in this course. Amazing!" else "You lit another lantern! Ready for the next one?"
        } else {
            "To pass: ${course.minAccuracy}% accuracy" + (if (course.minWpm > 0) " and ${course.minWpm} WPM." else ".") +
                " Go slow and steady. You can do it!"
        },
    ) {
        val canAdvance = passed && next != null
        if (canAdvance) {
            LanternButton(onClick = { onNext(next!!.id) }, modifier = Modifier.focusRequester(primary)) { Text("Next lesson") }
            LanternButton(onClick = onRetry) { Text("Try again") }
        } else {
            LanternButton(onClick = onRetry, modifier = Modifier.focusRequester(primary)) { Text("Try again") }
        }
        LanternButton(onClick = onBack) { Text(if (passed && next == null) "Course complete!" else "Back") }
    }
}
