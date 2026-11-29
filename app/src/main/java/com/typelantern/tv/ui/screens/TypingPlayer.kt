package com.typelantern.tv.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import com.typelantern.tv.ui.components.Art
import com.typelantern.tv.ui.components.InfoPill
import com.typelantern.tv.ui.components.starPath
import com.typelantern.tv.ui.components.tinted
import com.typelantern.tv.ui.theme.Coral
import com.typelantern.tv.ui.theme.Mint
import com.typelantern.tv.ui.theme.Pink
import com.typelantern.tv.ui.theme.Sky
import com.typelantern.tv.ui.theme.Sunshine
import com.typelantern.tv.ui.theme.Violet
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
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
import com.typelantern.tv.audio.Sfx
import com.typelantern.tv.data.HintMode
import com.typelantern.tv.rememberContainer
import com.typelantern.tv.typing.Finger
import com.typelantern.tv.typing.KeyResult
import com.typelantern.tv.typing.KeyTarget
import com.typelantern.tv.typing.KeyboardLayout
import com.typelantern.tv.typing.TypingEngine
import com.typelantern.tv.typing.TypingMetrics
import com.typelantern.tv.ui.components.HAND_ASPECT
import com.typelantern.tv.ui.components.HandGuide
import com.typelantern.tv.ui.components.KeyboardVisualizer
import com.typelantern.tv.input.CapsLock
import com.typelantern.tv.ui.components.CapsLockChip
import com.typelantern.tv.ui.components.NoKeyboardChip
import com.typelantern.tv.ui.components.TYPING_LINE_HEIGHT
import com.typelantern.tv.ui.components.TvScaffold
import com.typelantern.tv.ui.components.TypingText
import com.typelantern.tv.ui.components.color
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
    val capsOn by CapsLock.on.collectAsStateWithLifecycle()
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
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (!hasKeyboard) NoKeyboardChip()
                    if (capsOn) CapsLockChip()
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
                        val ch = cp.toChar()
                        val expected = text.getOrNull(engine.position)
                        // Caps Lock (often hit by accident): a letter that is only wrong by case is not an oops.
                        if (e.nativeKeyEvent.isCapsLockOn && expected != null && ch.isLetter() && ch != expected && ch.lowercaseChar() == expected.lowercaseChar()) {
                            return@onPreviewKeyEvent true
                        }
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
                ProgressTrack({
                    if (timeLimitMs != null) 1f - remainingMs.toFloat() / timeLimitMs else position.toFloat() / text.length
                })
                TypingText(
                    lines,
                    position = { position },
                    errorFlash = { errorFlash },
                    modifier = Modifier.background(Color.White.copy(alpha = 0.06f), RoundedCornerShape(20.dp)),
                )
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

/** Fingers to light up (bitmask of [Finger.ordinal]): the key's finger plus the Shift finger, if any. Allocation-free. */
private fun fingersFor(layout: KeyboardLayout, t: KeyTarget?): Int = when {
    t == null -> 0
    t.shiftKeyId >= 0 -> (1 shl layout.keys[t.keyId].finger.ordinal) or (1 shl layout.keys[t.shiftKeyId].finger.ordinal)
    else -> 1 shl layout.keys[t.keyId].finger.ordinal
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
        InfoPill(Art.TESTS, "%d:%02d".format(s / 60, s % 60), if (s <= 10) Coral else Sunshine)
    }
    StatPill("%.0f".format(m.netWpm), "WPM", Sky)
    StatPill("%.0f%%".format(m.accuracy), "right", Mint)
    StatPill("${m.errors}", "oops", Coral)
}

@Composable
private fun StatPill(value: String, label: String, color: Color) {
    Row(
        Modifier.background(color.tinted(0.66f), RoundedCornerShape(50)).padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = Color.White)
        Text(label, style = MaterialTheme.typography.bodyMedium, color = color)
    }
}

/** Lesson progress track with a star at the tip. Reads [fraction] in the draw phase only (no recomposition). */
@Composable
private fun ProgressTrack(fraction: () -> Float, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(18.dp)
            .graphicsLayer()
            .drawWithCache {
                val h = 10.dp.toPx()
                val top = (size.height - h) / 2f
                val brush = Brush.horizontalGradient(listOf(Mint, Sky, Violet, Pink))
                val star = Path()
                onDrawBehind {
                    drawRoundRect(Color.White.copy(alpha = 0.12f), Offset(0f, top), Size(size.width, h), CornerRadius(h / 2))
                    val x = (size.width * fraction().coerceIn(0f, 1f)).coerceAtLeast(h)
                    drawRoundRect(brush, Offset(0f, top), Size(x, h), CornerRadius(h / 2))
                    drawPath(starPath(x, size.height / 2f, size.height * 0.55f, size.height * 0.24f, star), Sunshine)
                }
            },
    )
}

@Composable
private fun FingerHint(layout: KeyboardLayout, highlight: () -> KeyTarget?, modifier: Modifier = Modifier, bottom: Boolean = false) {
    // Packed (key finger, shift finger) so this only recomposes when the finger changes, not on every keystroke.
    val packed by remember(layout) {
        derivedStateOf {
            val t = highlight()
            if (t == null) -1 else layout.keys[t.keyId].finger.ordinal * 16 +
                (if (t.shiftKeyId >= 0) layout.keys[t.shiftKeyId].finger.ordinal + 1 else 0)
        }
    }
    Column(
        modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp, if (bottom) Alignment.Bottom else Alignment.Top),
    ) {
        if (packed >= 0) {
            val fingers = Finger.entries
            if (packed % 16 > 0) HintLine(fingers[packed % 16 - 1], "Shift")
            HintLine(fingers[packed / 16], null)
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
