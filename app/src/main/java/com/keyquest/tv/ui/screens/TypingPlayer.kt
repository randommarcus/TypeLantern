package com.keyquest.tv.ui.screens

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.keyquest.tv.data.HintMode
import com.keyquest.tv.rememberContainer
import com.keyquest.tv.typing.Finger
import com.keyquest.tv.typing.KeyResult
import com.keyquest.tv.typing.KeyTarget
import com.keyquest.tv.typing.KeyboardLayout
import com.keyquest.tv.typing.TypingEngine
import com.keyquest.tv.typing.TypingMetrics
import com.keyquest.tv.ui.components.HandGuide
import com.keyquest.tv.ui.components.KeyboardBanner
import com.keyquest.tv.ui.components.KeyboardVisualizer
import com.keyquest.tv.ui.components.TvScaffold
import com.keyquest.tv.ui.components.TypingText
import com.keyquest.tv.ui.components.color
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * One typing session over [lines] (joined by spaces into the engine target). Shared by lessons and reviews.
 * When the last character is typed it calls [onSave] and shows [result]; [retry] restarts the same lines.
 * Esc/Back are handled by the app root, never here. Everything printable goes to the engine.
 * A new [lines] list resets the session.
 */
@Composable
fun TypingPlayer(
    title: String,
    lines: List<String>,
    layout: KeyboardLayout,
    hasKeyboard: Boolean,
    onSave: suspend (profileId: Long, startedAt: Long, metrics: TypingMetrics, engine: TypingEngine) -> Unit,
    result: @Composable (metrics: TypingMetrics, retry: () -> Unit) -> Unit,
) {
    val container = rememberContainer()
    val scope = rememberCoroutineScope()
    val hintMode by container.settings.hintMode.collectAsStateWithLifecycle()
    val profile by container.profiles.active.collectAsStateWithLifecycle()

    val text = remember(lines) { lines.joinToString(" ") }
    var round by remember(lines) { mutableIntStateOf(0) }
    val engine = remember(lines, round) { TypingEngine(text) }
    val startedAt = remember(lines, round) { System.currentTimeMillis() }
    var position by remember(lines, round) { mutableIntStateOf(0) }
    var errorTick by remember(lines, round) { mutableIntStateOf(0) }
    var errorFlash by remember(lines, round) { mutableStateOf(false) }
    var hintVisible by remember(lines, round) { mutableStateOf(false) }
    var live by remember(lines, round) { mutableStateOf(TypingMetrics.EMPTY) }
    var finished by remember(lines, round) { mutableStateOf<TypingMetrics?>(null) }
    val focus = remember { FocusRequester() }

    LaunchedEffect(lines, round, finished) { if (finished == null) focus.requestFocus() }

    LaunchedEffect(errorTick) {
        if (errorTick > 0) {
            errorFlash = true
            delay(180)
            errorFlash = false
        }
    }

    // Hint policy. Reads `position` via snapshotFlow so the screen does not recompose per key.
    LaunchedEffect(lines, round, hintMode) {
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
    LaunchedEffect(lines, round) {
        while (isActive && finished == null) {
            live = engine.metrics(SystemClock.uptimeMillis())
            delay(500)
        }
    }

    TvScaffold(
        title = title,
        compact = true,
        trailing = { if (finished == null) LiveStats { live } },
        banner = if (hasKeyboard) null else ({ KeyboardBanner(compact = true) }),
    ) {
        val done = finished
        if (done != null) {
            result(done) { round++ }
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
                                profile?.let { p -> scope.launch { onSave(p.id, startedAt, m, engine) } }
                            }
                            KeyResult.IGNORED -> Unit
                        }
                        true
                    }
                    .focusable(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TypingText(lines, position = { position }, errorFlash = { errorFlash })
                val highlight: () -> KeyTarget? = {
                    if (hintVisible) text.getOrNull(position)?.let(layout::locate) else null
                }
                // Fingers to light up: the key's finger plus the Shift finger, if any.
                val fingers: () -> Set<Finger> = {
                    val t = highlight()
                    when {
                        t == null -> emptySet()
                        t.shiftKeyId >= 0 -> setOf(layout.keys[t.keyId].finger, layout.keys[t.shiftKeyId].finger)
                        else -> setOf(layout.keys[t.keyId].finger)
                    }
                }
                val keypad = layout.unitsWide < 8f
                // On the keypad only the right hand types, so its thumb (key 0) is the only one to light.
                val leftFingers: () -> Set<Finger> = { if (keypad) emptySet() else fingers() }
                val handModifier = Modifier.heightIn(max = 215.dp).aspectRatio(100f / 120f)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        HandGuide(isLeft = true, active = leftFingers, modifier = handModifier)
                    }
                    KeyboardVisualizer(layout, highlight, Modifier.fillMaxWidth(if (keypad) 0.26f else 0.64f))
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        HandGuide(isLeft = false, active = fingers, modifier = handModifier)
                    }
                }
                FingerHint(layout, target = { if (hintVisible) text.getOrNull(position) else null })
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
private fun FingerHint(layout: KeyboardLayout, target: () -> Char?) {
    val t = target()?.let(layout::locate)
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
