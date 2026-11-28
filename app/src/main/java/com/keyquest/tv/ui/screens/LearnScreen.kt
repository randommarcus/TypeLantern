package com.keyquest.tv.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import com.keyquest.tv.curriculum.Course
import com.keyquest.tv.rememberContainer
import com.keyquest.tv.ui.components.Art
import com.keyquest.tv.ui.components.MenuCard
import com.keyquest.tv.ui.components.TvScaffold
import com.keyquest.tv.ui.rememberJourney
import com.keyquest.tv.ui.theme.Coral
import com.keyquest.tv.ui.theme.Mint
import com.keyquest.tv.ui.theme.Pink
import com.keyquest.tv.ui.theme.Sky
import com.keyquest.tv.ui.theme.Sunshine
import com.keyquest.tv.ui.theme.Violet

/** Course colours, in journey order. */
val CourseColors = listOf(Mint, Sky, Violet, Sunshine, Coral, Pink, Sky)

fun courseColor(c: Course) = CourseColors[c.accent % CourseColors.size]

/** Course picker. Journey courses open in order; focus starts on the first unfinished open course. */
@Composable
fun LearnScreen(onOpenCourse: (String) -> Unit) {
    val courses = rememberContainer().curriculum.courses
    val journey = rememberJourney()

    val focus = remember { FocusRequester() }
    val startIndex = if (journey == null) 0 else
        courses.indexOfFirst { c -> journey.isCourseOpen(c) && !c.isComplete(journey.passed) }.let { if (it < 0) 0 else it }
    LaunchedEffect(journey != null) { if (journey != null) focus.requestFocus() }

    TvScaffold(title = "Learn", subtitle = "Your typing journey, one course at a time", art = Art.LEARN) {
        if (journey == null) return@TvScaffold
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            courses.chunked(3).forEachIndexed { r, row ->
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    row.forEachIndexed { c, course ->
                        val open = journey.isCourseOpen(course)
                        val passed = course.passedCount(journey.passed)
                        val total = course.lessons.size
                        MenuCard(
                            title = course.title,
                            subtitle = when {
                                !open -> "Locked"
                                passed == total -> "Done!"
                                !course.inJourney -> "Bonus $passed/$total"
                                else -> "$passed / $total"
                            },
                            accent = courseColor(course),
                            art = Art.forCourse(course.icon),
                            locked = !open,
                            progress = passed.toFloat() / total,
                            onClick = { onOpenCourse(course.id) },
                            modifier = Modifier.weight(1f).fillMaxSize()
                                .let { if (r * 3 + c == startIndex) it.focusRequester(focus) else it },
                            titleStyle = MaterialTheme.typography.titleLarge,
                        )
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}
