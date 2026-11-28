package com.keyquest.tv.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import com.keyquest.tv.rememberContainer
import com.keyquest.tv.ui.components.MenuCard
import com.keyquest.tv.ui.components.TvScaffold
import com.keyquest.tv.ui.rememberProgress
import com.keyquest.tv.ui.theme.ProfilePalette

/** Course picker. Focus starts on the first course that is not finished. */
@Composable
fun LearnScreen(onOpenCourse: (String) -> Unit) {
    val courses = rememberContainer().curriculum.courses
    val progress by rememberProgress()
    val done = progress

    val focus = remember { FocusRequester() }
    val startIndex = if (done == null) 0 else
        courses.indexOfFirst { c -> c.lessons.any { done[it.id]?.passed != true } }.let { if (it < 0) 0 else it }
    LaunchedEffect(done != null) { if (done != null) focus.requestFocus() }

    TvScaffold(title = "Learn", subtitle = "Pick a course") {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(24.dp)) {
            courses.chunked(3).forEachIndexed { r, row ->
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    row.forEachIndexed { c, course ->
                        val passed = course.lessons.count { done?.get(it.id)?.passed == true }
                        MenuCard(
                            title = course.title,
                            subtitle = "$passed / ${course.lessons.size} lessons",
                            accent = ProfilePalette[course.accent % ProfilePalette.size],
                            onClick = { onOpenCourse(course.id) },
                            modifier = Modifier.weight(1f).fillMaxSize()
                                .let { if (r * 3 + c == startIndex) it.focusRequester(focus) else it },
                            titleStyle = androidx.tv.material3.MaterialTheme.typography.titleLarge,
                        )
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}
