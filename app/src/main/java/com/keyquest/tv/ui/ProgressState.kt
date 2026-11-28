package com.keyquest.tv.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.keyquest.tv.data.LessonProgressEntity
import com.keyquest.tv.rememberContainer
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
