package com.keyquest.tv.ui.screens

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.utf16CodePoint
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Button
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.keyquest.tv.data.HintMode
import com.keyquest.tv.rememberContainer
import com.keyquest.tv.typing.KeyResult
import com.keyquest.tv.typing.KeyTarget
import com.keyquest.tv.typing.TypingEngine
import com.keyquest.tv.typing.TypingMetrics
import com.keyquest.tv.typing.UsQwertyLayout
import com.keyquest.tv.ui.components.KeyboardBanner
import com.keyquest.tv.ui.components.KeyboardVisualizer
import com.keyquest.tv.ui.components.TvScaffold
import com.keyquest.tv.ui.components.TypingText
import com.keyquest.tv.ui.components.color
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private class Drill(val id: String, val lines: List<String>) {
    val text: String = lines.joinToString(" ")
}

// Temporary content for the Phase 2 engine demo; Phase 3 replaces this with the JSON curriculum.
private val demoDrill = Drill(
    "demo-home-row",
    listOf("asdf jkl; asdf jkl;", "fj dk sl a; fj dk sl a;", "Fall Dad; ask Jack.", "Hello, World! 2026"),
)

/**
 * Phase 2 "Typing Lab": exercises the engine, layout, visualizer, hint modes and persistence on a real TV.
 * Esc / Back leave the screen; everything else printable is routed to the engine.
 */
@Composable
fun PracticeScreen(hasKeyboard: Boolean, onBack: () -> Unit) {
    val container = rememberContainer()
    val scope = rememberCoroutineScope()
    val layout = UsQwertyLayout
    val hintMode by container.settings.hintMode.collectAsStateWithLifecycle()
    val profile by container.profiles.active.collectAsStateWithLifecycle()

    var round by remember { mutableIntStateOf(0) }
    val engine = remember(round) { TypingEngine(demoDrill.text) }
    val startedAt = remember(round) { System.currentTimeMillis() }
    var position by remember(round) { mutableIntStateOf(0) }
    var errorTick by remember(round) { mutableIntStateOf(0) }
    var errorFlash by remember(round) { mutableStateOf(false) }
    var hintVisible by remember(round) { mutableStateOf(false) }
    var live by remember(round) { mutableStateOf(TypingMetrics.EMPTY) }
    var finished by remember(round) { mutableStateOf<TypingMetrics?>(null) }
    val focus = remember { FocusRequester() }

    LaunchedEffect(round, finished) { if (finished == null) focus.requestFocus() }

    LaunchedEffect(errorTick) {
        if (errorTick > 0) {
            errorFlash = true
            delay(180)
            errorFlash = false
        }
    }

    // Hint policy. Reads `position` via snapshotFlow so the screen itself does not recompose per key.
    LaunchedEffect(round, hintMode) {
        snapshotFlow { position }.collectLatest {
            when (hintMode) {
                HintMode.IMMEDIATE -> hintVisible = true
                HintMode.DELAYED -> {
                    hintVisible = false
                    delay(2000)
                    hintVisible = true
                }
                HintMode.OFF -> hintVisible = false
            }
        }
    }

    // Live stats at 2 Hz instead of per keystroke.
    LaunchedEffect(round) {
        while (isActive && finished == null) {
            live = engine.metrics(SystemClock.uptimeMillis())
            delay(500)
        }
    }

    TvScaffold(
        title = "Typing Lab",
        compact = true,
        trailing = { if (finished == null) LiveStats { live } },
        banner = if (hasKeyboard) null else ({ KeyboardBanner(compact = true) }),
    ) {
        val result = finished
        if (result != null) {
            ResultPanel(result, onRetry = { round++ }, onBack = onBack)
        } else {
            Column(
                modifier = Modifier
                    .focusRequester(focus)
                    .onPreviewKeyEvent { e ->
                        if (e.type != KeyEventType.KeyDown || e.isCtrlPressed || e.isAltPressed || e.isMetaPressed) {
                            return@onPreviewKeyEvent false
                        }
                        val cp = e.utf16CodePoint
                        if (cp < 32 || cp > 0xFFFF) return@onPreviewKeyEvent false
                        if (e.nativeKeyEvent.repeatCount > 0) return@onPreviewKeyEvent true
                        val now = e.nativeKeyEvent.eventTime
                        when (engine.onChar(cp.toChar(), now)) {
                            KeyResult.CORRECT -> position = engine.position
                            KeyResult.WRONG -> errorTick++
                            KeyResult.COMPLETE -> {
                                position = engine.position
                                val m = engine.metrics(now)
                                finished = m
                                profile?.let { p ->
                                    scope.launch {
                                        container.stats.saveSession(
                                            p.id, "lesson", demoDrill.id, startedAt, m,
                                            engine.keyDeltas(), engine.bigramDeltas(),
                                        )
                                    }
                                }
                            }
                            KeyResult.IGNORED -> Unit
                        }
                        true
                    }
                    .focusable(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TypingText(demoDrill.lines, position = { position }, errorFlash = { errorFlash })
                val highlight: () -> KeyTarget? = {
                    if (hintVisible) demoDrill.text.getOrNull(position)?.let(layout::locate) else null
                }
                KeyboardVisualizer(layout, highlight, Modifier.fillMaxWidth(0.8f))
                FingerHint(layout, target = { if (hintVisible) demoDrill.text.getOrNull(position) else null })
            }
        }
    }
}

@Composable
private fun LiveStats(metrics: () -> TypingMetrics) {
    val m = metrics()
    Text(
        text = "%.0f WPM   %.0f%% accuracy   %d errors".format(m.netWpm, m.accuracy, m.errors),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun FingerHint(layout: com.keyquest.tv.typing.KeyboardLayout, target: () -> Char?) {
    val c = target()
    val t = c?.let(layout::locate)
    Row(
        modifier = Modifier.fillMaxWidth(0.8f).height(28.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (t != null) {
            val key = layout.keys[t.keyId]
            Box(Modifier.size(14.dp).background(key.finger.color(), CircleShape))
            val text = if (t.shiftKeyId >= 0) {
                "  Hold Shift with your ${layout.keys[t.shiftKeyId].finger.displayName}, press with your ${key.finger.displayName}"
            } else {
                "  Use your ${key.finger.displayName}"
            }
            Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ResultPanel(m: TypingMetrics, onRetry: () -> Unit, onBack: () -> Unit) {
    val retry = remember { FocusRequester() }
    LaunchedEffect(Unit) { retry.requestFocus() }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Great work!", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
        Row(horizontalArrangement = Arrangement.spacedBy(40.dp)) {
            Stat("Net WPM", "%.0f".format(m.netWpm))
            Stat("Gross WPM", "%.0f".format(m.grossWpm))
            Stat("KPM", "%.0f".format(m.kpm))
            Stat("Accuracy", "%.0f%%".format(m.accuracy))
            Stat("Consistency", "%.0f%%".format(m.consistency))
            Stat("Errors", "${m.errors}")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Button(onClick = onRetry, modifier = Modifier.focusRequester(retry)) { Text("Try again") }
            Button(onClick = onBack) { Text("Back") }
        }
    }
}

@Composable
private fun Stat(label: String, value: String) {
    Column {
        Text(value, style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
