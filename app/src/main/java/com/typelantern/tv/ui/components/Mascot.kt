package com.typelantern.tv.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.typelantern.tv.ui.theme.Amber
import com.typelantern.tv.ui.theme.Background
import com.typelantern.tv.ui.theme.Coral
import com.typelantern.tv.ui.theme.Glow
import com.typelantern.tv.ui.theme.Mint
import com.typelantern.tv.ui.theme.Pink
import com.typelantern.tv.ui.theme.Sky
import com.typelantern.tv.ui.theme.Sunshine
import com.typelantern.tv.ui.theme.Violet
import kotlin.math.sin
import kotlin.random.Random

enum class Mood { HAPPY, CHEER, THINK }

/** The mascot's name, used in greetings. */
const val MASCOT_NAME = "Lumi"

internal val LanternBody = Color(0xFFFFB13B)
internal val LanternInner = Color(0xFFFFD98A)
internal val LanternRib = Color(0xFFE8902A)
internal val LanternCap = Color(0xFF7A3B2E)
private val Ink = Color(0xFF2A1A12)

/**
 * Draws a paper lantern in a 100 x 100 box: handle, caps, ribbed glowing body and tassel. Shared by the
 * mascot (with a face) and the logo / [Art.LANTERN] (without one).
 */
internal fun DrawScope.drawLantern(halo: Brush?) {
    if (halo != null) drawCircle(halo, 50f, Offset(50f, 56f))
    drawArc(LanternCap, 180f, 180f, false, Offset(40f, 2f), Size(20f, 20f), style = Stroke(4f, cap = StrokeCap.Round))
    drawRoundRect(LanternCap, Offset(32f, 13f), Size(36f, 10f), CornerRadius(4f))
    drawOval(LanternBody, Offset(15f, 20f), Size(70f, 68f))
    drawOval(LanternInner, Offset(27f, 28f), Size(46f, 52f))
    // Paper ribs.
    drawArc(LanternRib, 100f, 160f, false, Offset(28f, 20f), Size(22f, 68f), style = Stroke(2.2f))
    drawArc(LanternRib, -80f, 160f, false, Offset(50f, 20f), Size(22f, 68f), style = Stroke(2.2f))
    drawRoundRect(LanternCap, Offset(34f, 85f), Size(32f, 9f), CornerRadius(4f))
    drawLine(LanternCap, Offset(50f, 94f), Offset(50f, 98f), 3f, StrokeCap.Round)
    drawCircle(Coral, 2.6f, Offset(50f, 98f))
}

internal fun lanternHalo(): Brush =
    Brush.radialGradient(listOf(Amber.copy(alpha = 0.42f), Amber.copy(alpha = 0.12f), Color.Transparent), Offset(50f, 56f), 50f)

/**
 * Lumi, the app's lantern buddy (original character), drawn as vectors with a soft glow. The gentle bob is a
 * layer translation driven from the layer block, so it never recomposes or re-records the drawing.
 */
@Composable
fun Mascot(modifier: Modifier = Modifier, mood: Mood = Mood.HAPPY, bob: Boolean = true) {
    // A few bobs, then still: an endless animation would keep the whole screen redrawing every frame.
    val t = remember { Animatable(0f) }
    if (bob) {
        LaunchedEffect(Unit) {
            repeat(4) {
                t.snapTo(0f)
                t.animateTo(1f, tween(1600, easing = LinearEasing))
            }
        }
    }
    Box(
        modifier
            .graphicsLayer {
                translationY = sin(t.value * 2f * Math.PI.toFloat()) * size.height * 0.03f
            }
            .drawWithCache {
                val s = minOf(size.width / 100f, size.height / 100f)
                val ox = (size.width - 100f * s) / 2f
                val oy = (size.height - 100f * s) / 2f
                val halo = lanternHalo()
                val mouth = Path().apply { moveTo(41f, 64f); quadraticBezierTo(50f, 76f, 59f, 64f); close() }
                onDrawBehind {
                    withTransform({ translate(ox, oy); scale(s, s, Offset.Zero) }) {
                        // Little arms, raised when cheering.
                        val up = mood == Mood.CHEER
                        rotate(if (up) -125f else -25f, Offset(20f, 58f)) {
                            drawRoundRect(LanternCap, Offset(6f, 54f), Size(16f, 7f), CornerRadius(3.5f))
                        }
                        rotate(if (up) 125f else 25f, Offset(80f, 58f)) {
                            drawRoundRect(LanternCap, Offset(78f, 54f), Size(16f, 7f), CornerRadius(3.5f))
                        }
                        drawLantern(halo)
                        // Face.
                        val look = if (mood == Mood.THINK) -2.5f else 0f
                        drawOval(Ink, Offset(35f + look, 44f + look), Size(9f, 12f))
                        drawOval(Ink, Offset(56f + look, 44f + look), Size(9f, 12f))
                        drawCircle(Color.White, 1.8f, Offset(41f + look, 47f + look))
                        drawCircle(Color.White, 1.8f, Offset(62f + look, 47f + look))
                        drawCircle(Pink.copy(alpha = 0.6f), 4.5f, Offset(30f, 62f))
                        drawCircle(Pink.copy(alpha = 0.6f), 4.5f, Offset(70f, 62f))
                        when (mood) {
                            Mood.CHEER -> drawPath(mouth, Coral)
                            Mood.HAPPY -> drawArc(Ink, 20f, 140f, false, Offset(41f, 56f), Size(18f, 13f), style = Stroke(3f, cap = StrokeCap.Round))
                            Mood.THINK -> drawLine(Ink, Offset(45f, 66f), Offset(55f, 65f), 3f, StrokeCap.Round)
                        }
                    }
                }
            },
    )
}

/** Rounded speech bubble with a tail pointing left (towards a mascot placed before it). */
@Composable
fun SpeechBubble(text: String, modifier: Modifier = Modifier, color: Color = Glow) {
    Box(
        modifier
            .drawBehind {
                val tail = Path().apply {
                    moveTo(0f, size.height * 0.55f)
                    lineTo(18.dp.toPx(), size.height * 0.35f)
                    lineTo(18.dp.toPx(), size.height * 0.75f)
                    close()
                }
                drawPath(tail, color)
            }
            .padding(start = 14.dp)
            .background(color, RoundedCornerShape(22.dp))
            .padding(horizontal = 22.dp, vertical = 12.dp),
    ) {
        Text(text, style = MaterialTheme.typography.titleLarge, color = Background)
    }
}

private class Bit(val x: Float, val vx: Float, val vy: Float, val spin: Float, val size: Float, val color: Color, val round: Boolean)

/**
 * One-shot confetti burst (about 2 s), then nothing is drawn. Particles are generated once; only the
 * progress value changes, read in the draw phase of this layer.
 */
@Composable
fun Confetti(modifier: Modifier = Modifier, seed: Int = 1) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) { progress.animateTo(1f, tween(2200, easing = LinearEasing)) }
    val bits = remember(seed) {
        val r = Random(seed)
        val colors = listOf(Amber, Coral, Sunshine, Mint, Sky, Violet, Pink)
        List(60) {
            Bit(r.nextFloat(), (r.nextFloat() - 0.5f) * 0.3f, 0.5f + r.nextFloat() * 0.7f, (r.nextFloat() - 0.5f) * 1440f,
                8f + r.nextFloat() * 10f, colors[r.nextInt(colors.size)], r.nextBoolean())
        }
    }
    Box(
        modifier.fillMaxSize().graphicsLayer().drawBehind {
            val p = progress.value
            if (p >= 1f) return@drawBehind
            val fade = if (p > 0.75f) (1f - p) / 0.25f else 1f
            for (b in bits) {
                val x = (b.x + b.vx * p) * size.width
                // Thrown up a little, then falling under gravity.
                val y = (-0.1f + b.vy * p * 1.4f - 0.25f * p + 0.6f * p * p) * size.height
                val c = b.color.copy(alpha = fade)
                val sz = b.size * density / 2f
                if (b.round) {
                    drawCircle(c, sz / 2f, Offset(x, y))
                } else {
                    rotate(b.spin * p, Offset(x, y)) { drawRect(c, Offset(x - sz / 2f, y - sz / 4f), Size(sz, sz / 2f)) }
                }
            }
        },
    )
}

/**
 * App backdrop: a calm night sky with a warm moon, stars, distant lantern-lit hills and a few fireflies.
 * Static and drawn into an offscreen (cached texture) layer, so each frame blits one bitmap and screens
 * redrawing on top never re-record it.
 */
@Composable
fun Backdrop(modifier: Modifier = Modifier) {
    Box(
        modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithCache {
            val w = size.width
            val h = size.height
            val sky = Brush.verticalGradient(listOf(Color(0xFF0A0C27), Background, Color(0xFF1E1648)))
            val moonC = Offset(w * 0.9f, h * 0.12f)
            val moonGlow = Brush.radialGradient(listOf(Glow.copy(alpha = 0.14f), Color.Transparent), moonC, h * 0.32f)
            val violetGlow = Brush.radialGradient(listOf(Violet.copy(alpha = 0.14f), Color.Transparent), Offset(w * 0.05f, h * 0.1f), h * 0.5f)
            val r = Random(11)
            val stars = List(70) { Offset(r.nextFloat() * w, r.nextFloat() * h * 0.7f) to (0.6f + r.nextFloat() * 1.6f) }
            val flies = List(10) { Offset(r.nextFloat() * w, h * (0.6f + r.nextFloat() * 0.38f)) to (0.6f + r.nextFloat()) }
            fun hill(base: Float, amp: Float, phase: Float) = Path().apply {
                moveTo(0f, h)
                var x = 0f
                while (x <= w) {
                    lineTo(x, h * base - amp * h * (0.6f + 0.4f * sin(x / w * 6.2f + phase)))
                    x += w / 48f
                }
                lineTo(w, h); close()
            }
            val far = hill(0.93f, 0.06f, 1f)
            val near = hill(0.99f, 0.05f, 3.4f)
            onDrawBehind {
                drawRect(sky)
                drawCircle(violetGlow, h * 0.5f, Offset(w * 0.05f, h * 0.1f))
                drawCircle(moonGlow, h * 0.32f, moonC)
                for ((o, s) in stars) drawCircle(Color.White.copy(alpha = 0.25f), s * density / 2f, o)
                drawPath(far, Color(0xFF16143A))
                drawPath(near, Color(0xFF100E2C))
                for ((o, s) in flies) {
                    drawCircle(Glow.copy(alpha = 0.45f), 1.6f * s * density / 2f, o)
                }
            }
        },
    )
}
