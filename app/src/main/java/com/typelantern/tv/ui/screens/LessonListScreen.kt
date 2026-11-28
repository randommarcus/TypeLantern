package com.typelantern.tv.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.typelantern.tv.ui.theme.Glow
import com.typelantern.tv.curriculum.Course
import com.typelantern.tv.curriculum.Lesson
import com.typelantern.tv.curriculum.LessonKind
import com.typelantern.tv.rememberContainer
import com.typelantern.tv.typing.KeyboardLayouts
import com.typelantern.tv.ui.Journey
import com.typelantern.tv.ui.components.Art
import com.typelantern.tv.ui.components.ArtIcon
import com.typelantern.tv.ui.components.KeyboardBanner
import com.typelantern.tv.ui.components.Keycap
import com.typelantern.tv.ui.components.StarRow
import com.typelantern.tv.ui.components.TvScaffold
import com.typelantern.tv.ui.components.color
import com.typelantern.tv.ui.components.tinted
import com.typelantern.tv.ui.rememberJourney
import com.typelantern.tv.ui.theme.Background
import com.typelantern.tv.ui.theme.Mint
import com.typelantern.tv.ui.theme.OnSurfaceMuted
import kotlinx.coroutines.delay

@Composable
fun LessonListScreen(courseId: String, onOpenLesson: (String) -> Unit) {
    val course = rememberContainer().curriculum.course(courseId)
    val journey = rememberJourney()
    TvScaffold(
        title = course?.title ?: "Course",
        subtitle = course?.subtitle,
        art = course?.let { Art.forCourse(it.icon) },
    ) {
        if (course != null && journey != null) LessonGrid(course, journey, onOpenLesson)
    }
}

/** A lesson is open when its course is open and it is first, already passed, or follows a passed lesson. */
private fun isOpen(course: Course, journey: Journey, index: Int): Boolean =
    journey.isCourseOpen(course) &&
        (index == 0 || journey.passed(course.lessons[index].id) || journey.passed(course.lessons[index - 1].id))

@Composable
private fun LessonGrid(course: Course, journey: Journey, onOpenLesson: (String) -> Unit) {
    val firstTodo = course.lessons.indexOfFirst { !journey.passed(it.id) }.let { if (it < 0) 0 else it }
    val state = rememberLazyGridState()
    val focus = remember { FocusRequester() }
    val accent = courseColor(course)
    val layout = remember(course.layoutId) { KeyboardLayouts.byId(course.layoutId) }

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

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (!journey.isCourseOpen(course)) {
            val prev = journey.curriculum.journey.let { j -> j.getOrNull(j.indexOf(course) - 1) }
            KeyboardBanner(compact = true, text = "This course opens when you finish ${prev?.title ?: "the course before it"}.", art = Art.LOCK)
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
                val open = isOpen(course, journey, i)
                LessonTile(
                    number = i + 1,
                    lesson = lesson,
                    stars = journey.progress[lesson.id]?.takeIf { it.passed }?.stars,
                    open = open,
                    accent = accent,
                    keyColor = { ch -> layout.locate(ch)?.let { layout.keys[it.keyId].finger.color() } ?: accent },
                    onClick = { if (open) onOpenLesson(lesson.id) },
                    modifier = Modifier.height(140.dp).let { if (i == firstTodo) it.focusRequester(focus) else it },
                )
            }
        }
    }
}

private val TileShape = RoundedCornerShape(22.dp)

private fun kindLabel(k: LessonKind) = when (k) {
    LessonKind.KEYS -> "Key drill"
    LessonKind.WORDS -> "Words"
    LessonKind.MIX -> "Keys and words"
    LessonKind.TEXT -> "Story"
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun LessonTile(
    number: Int,
    lesson: Lesson,
    stars: Int?,
    open: Boolean,
    accent: Color,
    keyColor: (Char) -> Color,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val passed = stars != null
    val locked = !open && !passed
    val base = if (passed) Mint else accent
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = ClickableSurfaceDefaults.shape(TileShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = base.tinted(if (locked) 0.82f else 0.64f),
            contentColor = Color.White,
            focusedContainerColor = base.tinted(if (locked) 0.68f else 0.42f),
            focusedContentColor = Color.White,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.06f),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(2.dp, base.copy(alpha = 0.4f)), shape = TileShape),
            focusedBorder = Border(BorderStroke(4.dp, Glow), shape = TileShape),
        ),
    ) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(Modifier.size(48.dp).background(if (locked) base.tinted(0.6f) else base, CircleShape), contentAlignment = Alignment.Center) {
                if (locked) {
                    ArtIcon(Art.LOCK, Modifier.size(34.dp))
                } else if (passed) {
                    ArtIcon(Art.LANTERN, Modifier.size(44.dp)) // a lit lantern for every passed lesson
                } else {
                    Text("$number", style = MaterialTheme.typography.titleLarge, color = Background, fontWeight = FontWeight.Bold)
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    lesson.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = if (locked) OnSurfaceMuted else Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val keys = lesson.newKeys.toList().distinct()
                    if (keys.isNotEmpty() && keys.size <= 5) {
                        keys.forEach { Keycap(it.toString(), if (locked) keyColor(it).tinted(0.5f) else keyColor(it), size = 34.dp) }
                    } else {
                        Text(kindLabel(lesson.kind), style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.8f))
                    }
                    Spacer(Modifier.weight(1f))
                    if (passed) StarRow(stars ?: 0, Modifier.width(78.dp).height(26.dp))
                }
            }
        }
    }
}
