package com.keyquest.tv.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import com.keyquest.tv.curriculum.Course
import com.keyquest.tv.data.LessonProgressEntity
import com.keyquest.tv.rememberContainer
import com.keyquest.tv.ui.components.MenuCard
import com.keyquest.tv.ui.components.TvScaffold
import com.keyquest.tv.ui.rememberProgress
import com.keyquest.tv.ui.theme.Mint
import com.keyquest.tv.ui.theme.ProfilePalette
import com.keyquest.tv.ui.theme.Surface2
import kotlinx.coroutines.delay

@Composable
fun LessonListScreen(courseId: String, onOpenLesson: (String) -> Unit) {
    val course = rememberContainer().curriculum.course(courseId)
    val progress by rememberProgress()
    val loaded = progress
    TvScaffold(title = course?.title ?: "Course", subtitle = course?.subtitle) {
        if (course != null && loaded != null) LessonGrid(course, loaded, onOpenLesson)
    }
}

/** A lesson is open when it is first, already passed, or follows a passed lesson. */
private fun isOpen(course: Course, progress: Map<String, LessonProgressEntity>, index: Int): Boolean =
    index == 0 || progress[course.lessons[index].id]?.passed == true ||
        progress[course.lessons[index - 1].id]?.passed == true

@Composable
private fun LessonGrid(course: Course, progress: Map<String, LessonProgressEntity>, onOpenLesson: (String) -> Unit) {
    val firstTodo = course.lessons.indexOfFirst { progress[it.id]?.passed != true }.let { if (it < 0) 0 else it }
    val state = rememberLazyGridState()
    val focus = remember { FocusRequester() }
    val accent = ProfilePalette[course.accent % ProfilePalette.size]

    LaunchedEffect(course.id) {
        state.scrollToItem(firstTodo)
        repeat(10) {
            try {
                focus.requestFocus()
                return@LaunchedEffect
            } catch (e: Exception) {
                delay(50)
            }
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        state = state,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        itemsIndexed(course.lessons, key = { _, l -> l.id }) { i, lesson ->
            val p = progress[lesson.id]
            val open = isOpen(course, progress, i)
            val subtitle = when {
                p?.passed == true -> "★".repeat(p.stars) + "☆".repeat(3 - p.stars) + "  %.0f WPM".format(p.bestNetWpm)
                open -> "Ready"
                else -> "Locked"
            }
            MenuCard(
                title = "${i + 1}. ${lesson.title}",
                subtitle = subtitle,
                accent = when {
                    p?.passed == true -> Mint
                    open -> accent
                    else -> Surface2
                },
                onClick = { if (open) onOpenLesson(lesson.id) },
                modifier = Modifier.height(120.dp).let { if (i == firstTodo) it.focusRequester(focus) else it },
                titleStyle = MaterialTheme.typography.titleLarge,
            )
        }
    }
}
