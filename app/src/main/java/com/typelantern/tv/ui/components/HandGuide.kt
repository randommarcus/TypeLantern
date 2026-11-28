package com.typelantern.tv.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.collectLatest
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import com.typelantern.tv.typing.Finger
import com.typelantern.tv.ui.theme.OnSurfaceMuted
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

private val PalmColor = Color(0xFF3A4170)

/** Width / height of the hand drawing. Size hands with `Modifier.aspectRatio(HAND_ASPECT)`. */
const val HAND_ASPECT = 100f / 104f

private const val PULSES = 3

// Geometry in a 100 x 104 unit box, drawn as a LEFT hand seen from above (palm down, fingers up). The top
// 12 units are headroom for the bouncing tap dot. The right hand is the same drawing mirrored, so slot 0 is
// always the outer (pinky) finger.
private val slotX = floatArrayOf(26f, 40.5f, 55f, 69.5f)
private val slotTop = floatArrayOf(34f, 20f, 14f, 20f)
private const val FINGER_W = 13.5f
private const val FINGER_BOTTOM = 72f

private val leftSlots = listOf(Finger.LeftPinky, Finger.LeftRing, Finger.LeftMiddle, Finger.LeftIndex)
private val rightSlots = listOf(Finger.RightPinky, Finger.RightRing, Finger.RightMiddle, Finger.RightIndex)

/**
 * Child-friendly finger guide: one hand, each finger tinted with its keyboard zone colour. Fingers in [active]
 * light up, pulse, and show a bouncing "tap" dot. [active] and the pulse are read only in the draw phase,
 * so a keystroke or animation frame redraws this small canvas without recomposing anything.
 */
@Composable
fun HandGuide(isLeft: Boolean, active: () -> Int, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    // A few pulses each time the lit fingers change, then a still frame: an endless animation would redraw the
    // whole window at 60 fps even while the child is just looking, which budget TV GPUs can barely sustain.
    val pulse = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        snapshotFlow { active() }.collectLatest { on ->
            pulse.snapTo(0f)
            if (on != 0) {
                repeat(PULSES) {
                    pulse.animateTo(1f, tween(900, easing = LinearEasing))
                    pulse.snapTo(0f)
                }
            }
        }
    }
    val slots = if (isLeft) leftSlots else rightSlots

    Box(
        // Own layer: the pulse redraws only this hand, not the keyboard and text around it.
        modifier = modifier.graphicsLayer().drawWithCache {
            val s = min(size.width / 100f, size.height / 104f)
            val ox = (size.width - 100f * s) / 2f
            val oy = (size.height - 104f * s) / 2f
            val label = measurer.measure(
                if (isLeft) "Left" else "Right",
                TextStyle(fontSize = (11f * s).toSp(), fontWeight = FontWeight.Bold),
            )
            onDrawBehind {
                val on = active()
                // Nothing lit: draw a still frame and don't subscribe to the pulse (no per-frame redraws).
                val p = pulse.value
                withTransform({
                    translate(ox, oy)
                    scale(s, s, pivot = Offset.Zero)
                    if (!isLeft) scale(-1f, 1f, pivot = Offset(50f, 0f))
                }) {
                    slots.forEachIndexed { i, f ->
                        drawFinger(slotX[i], slotTop[i], FINGER_W, FINGER_BOTTOM, f.color(), on and (1 shl f.ordinal) != 0, p)
                    }
                    // Thumb: tucked under the palm, angled towards the keyboard's space bar.
                    rotate(28f, pivot = Offset(78f, 94f)) {
                        drawFinger(78f, 62f, 15f, 94f, Finger.Thumb.color(), on and (1 shl Finger.Thumb.ordinal) != 0, p)
                    }
                    drawRoundRect(PalmColor, Offset(16f, 56f), Size(64f, 46f), CornerRadius(18f))
                }
                drawText(
                    label,
                    color = OnSurfaceMuted,
                    topLeft = Offset(
                        ox + (if (isLeft) 48f else 52f) * s - label.size.width / 2f,
                        oy + 80f * s - label.size.height / 2f,
                    ),
                )
            }
        },
    )
}

private fun DrawScope.drawFinger(cx: Float, top: Float, w: Float, bottom: Float, color: Color, on: Boolean, p: Float) {
    val tl = Offset(cx - w / 2f, top)
    val sz = Size(w, bottom - top)
    val r = CornerRadius(w / 2f)
    if (on) {
        val g = 2f + 7f * p
        drawRoundRect(
            color = color.copy(alpha = 0.55f * (1f - p)),
            topLeft = Offset(tl.x - g, tl.y - g),
            size = Size(sz.width + 2 * g, sz.height + 2 * g),
            cornerRadius = CornerRadius(w / 2f + g),
        )
    }
    drawRoundRect(if (on) color else color.copy(alpha = 0.28f), tl, sz, r)
    // Fingernail.
    drawRoundRect(
        Color.White.copy(alpha = if (on) 0.6f else 0.15f),
        Offset(cx - w * 0.28f, top + 2.5f),
        Size(w * 0.56f, 6f),
        CornerRadius(3f),
    )
    if (on) {
        drawRoundRect(Color.White, tl, sz, r, style = Stroke(1.6f))
        val bounce = sin(p * PI).toFloat() * 6f
        drawCircle(Color.White, radius = 3.4f, center = Offset(cx, top - 7f - bounce))
    }
}
