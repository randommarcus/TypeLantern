package com.keyquest.tv.ui.screens

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.keyquest.tv.audio.Sfx
import com.keyquest.tv.data.HintMode
import com.keyquest.tv.rememberContainer
import com.keyquest.tv.typing.Finger
import com.keyquest.tv.typing.KeyResult
import com.keyquest.tv.typing.KeyTarget
import com.keyquest.tv.typing.KeyboardLayout
import com.keyquest.tv.typing.TypingEngine
import com.keyquest.tv.typing.TypingMetrics
import com.keyquest.tv.ui.components.HAND_ASPECT
import com.keyquest.tv.ui.components.HandGuide
import com.keyquest.tv.ui.components.KeyboardVisualizer
import com.keyquest.tv.ui.components.NoKeyboardChip
import com.keyquest.tv.ui.components.TYPING_LINE_HEIGHT
import com.keyquest.tv.ui.components.TvScaffold
import com.keyquest.tv.ui.components.TypingText
import com.keyquest.tv.ui.components.color
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private val GAP = 10.dp
private val MIN_HANDS = 128.dp
private val MAX_HANDS = 170.dp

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
    /** Timed mode: the session ends this long after the first keystroke (typing tests). */
    timeLimitMs: Long? = null,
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
    var remainingMs by remember(lines, round) { mutableLongStateOf(timeLimitMs ?: 0L) }
    val focus = remember { FocusRequester() }
    val finish: (TypingMetrics) -> Unit = { m ->
        if (finished == null) {
            finished = m
            profile?.let { p -> scope.launch { onSave(p.id, startedAt, m, engine) } }
        }
    }

    // Timed mode: the clock starts on the first keystroke and the result is measured exactly at the limit.
    if (timeLimitMs != null) {
        LaunchedEffect(lines, round) {
            while (isActive && finished == null) {
                val s = engine.startMs
                if (s >= 0) {
                    val left = timeLimitMs - (SystemClock.uptimeMillis() - s)
                    remainingMs = left.coerceAtLeast(0L)
                    if (left <= 0L) {
                        container.sound.play(Sfx.CHIME)
                        finish(engine.metrics(s + timeLimitMs))
                    }
                }
                delay(200)
            }
        }
    }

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
        trailing = {
            if (finished == null) {
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (!hasKeyboard) NoKeyboardChip()
                    LiveStats({ live }, if (timeLimitMs != null) ({ remainingMs }) else null)
                }
            }
        },
    ) {
        val done = finished
        if (done != null) {
            result(done) { round++ }
        } else {
            val highlight: () -> KeyTarget? = {
                if (hintVisible) text.getOrNull(position)?.let(layout::locate) else null
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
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
                            KeyResult.CORRECT -> {
                                position = engine.position
                                container.sound.play(Sfx.CLICK)
                            }
                            KeyResult.WRONG -> {
                                errorTick++
                                container.sound.play(Sfx.THUD)
                            }
                            KeyResult.COMPLETE -> {
                                position = engine.position
                                container.sound.play(Sfx.CHIME)
                                finish(engine.metrics(now))
                            }
                            KeyResult.IGNORED -> Unit
                        }
                        true
                    }
                    .focusable(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(GAP),
            ) {
                TypingText(lines, position = { position }, errorFlash = { errorFlash })
                BoxWithConstraints(Modifier.weight(1f), contentAlignment = Alignment.TopCenter) {
                    if (layout.unitsWide < 8f) {
                        KeypadArea(layout, highlight, maxHeight)
                    } else {
                        KeyboardArea(layout, highlight, maxWidth, maxHeight)
                    }
                }
            }
        }
    }
}

/** Fingers to light up: the key's finger plus the Shift finger, if any. */
private fun fingersFor(layout: KeyboardLayout, t: KeyTarget?): Set<Finger> = when {
    t == null -> emptySet()
    t.shiftKeyId >= 0 -> setOf(layout.keys[t.keyId].finger, layout.keys[t.shiftKeyId].finger)
    else -> setOf(layout.keys[t.keyId].finger)
}

/**
 * Full keyboard as large as the space allows, with hands below its left and right halves (where real hands rest)
 * and the finger caption between them. The hand row is tucked up by one key row into the empty space either side
 * of the space bar, so hands get more height and the keyboard can be wider. Keyboard and hand row share one width
 * so their edges line up.
 */
@Composable
private fun KeyboardArea(layout: KeyboardLayout, highlight: () -> KeyTarget?, maxW: Dp, maxH: Dp) {
    val rows = layout.rows.size
    // Visible height per unit width once the bottom key row is shared with the hands.
    val stackedRatio = (rows - 1) / layout.unitsWide
    val kbW = minOf(maxW * 0.84f, (maxH - GAP - MIN_HANDS) / stackedRatio)
    val unit = kbW / layout.unitsWide
    val kbH = unit * rows
    val handH = (maxH - GAP - kbH + unit).coerceIn(MIN_HANDS, MAX_HANDS)
    val fingers = { fingersFor(layout, highlight()) }

    Box(Modifier.width(kbW).height(kbH - unit + GAP + handH)) {
        KeyboardVisualizer(layout, highlight, Modifier.width(kbW).align(Alignment.TopCenter))
        Row(Modifier.fillMaxWidth().height(handH).align(Alignment.BottomCenter), verticalAlignment = Alignment.Bottom) {
            HandGuide(isLeft = true, active = fingers, modifier = Modifier.height(handH).aspectRatio(HAND_ASPECT))
            // Bottom-aligned so the caption stays clear of the space bar above it.
            FingerHint(layout, highlight, Modifier.weight(1f).height(handH - unit), bottom = true)
            HandGuide(isLeft = false, active = fingers, modifier = Modifier.height(handH).aspectRatio(HAND_ASPECT))
        }
    }
}

/** Keypad lessons are one-handed: keypad with the right hand beside it, caption under the hand. */
@Composable
private fun KeypadArea(layout: KeyboardLayout, highlight: () -> KeyTarget?, maxH: Dp) {
    val padSize = maxH.coerceAtMost(300.dp)
    val fingers = { fingersFor(layout, highlight()) }
    Row(horizontalArrangement = Arrangement.spacedBy(40.dp), verticalAlignment = Alignment.CenterVertically) {
        KeyboardVisualizer(layout, highlight, Modifier.width(padSize * (layout.unitsWide / layout.rows.size)))
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(GAP)) {
            HandGuide(isLeft = false, active = fingers, modifier = Modifier.height(padSize * 0.7f).aspectRatio(HAND_ASPECT))
            FingerHint(layout, highlight, Modifier.width(padSize))
        }
    }
}

@Composable
private fun LiveStats(metrics: () -> TypingMetrics, remainingMs: (() -> Long)?) {
    val m = metrics()
    if (remainingMs != null) {
        val s = (remainingMs() + 999) / 1000
        Text(
            text = "%d:%02d".format(s / 60, s % 60),
            style = MaterialTheme.typography.headlineMedium,
            color = if (s <= 10) com.keyquest.tv.ui.theme.Coral else com.keyquest.tv.ui.theme.Sunshine,
        )
    }
    Text(
        text = "%.0f WPM  •  %.0f%%  •  %d %s".format(m.netWpm, m.accuracy, m.errors, if (m.errors == 1) "error" else "errors"),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun FingerHint(layout: KeyboardLayout, highlight: () -> KeyTarget?, modifier: Modifier = Modifier, bottom: Boolean = false) {
    val t = highlight()
    Column(
        modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp, if (bottom) Alignment.Bottom else Alignment.Top),
    ) {
        if (t != null) {
            if (t.shiftKeyId >= 0) HintLine(layout.keys[t.shiftKeyId].finger, "Shift")
            HintLine(layout.keys[t.keyId].finger, null)
        }
    }
}

@Composable
private fun HintLine(finger: Finger, what: String?) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.size(16.dp).background(finger.color(), CircleShape))
        Text(
            text = (what?.let { "$it: " } ?: "") + finger.displayName.replaceFirstChar { it.uppercaseChar() },
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
