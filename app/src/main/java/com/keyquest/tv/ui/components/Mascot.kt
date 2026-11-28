package com.keyquest.tv.ui.components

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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.keyquest.tv.ui.theme.Background
import com.keyquest.tv.ui.theme.Coral
import com.keyquest.tv.ui.theme.Mint
import com.keyquest.tv.ui.theme.Pink
import com.keyquest.tv.ui.theme.Sky
import com.keyquest.tv.ui.theme.Sunshine
import com.keyquest.tv.ui.theme.Violet
import kotlin.math.sin
import kotlin.random.Random

enum class Mood { HAPPY, CHEER, THINK }

private val Body = Color(0xFF7C5CFF)
private val BodyTop = Color(0xFF9B82FF)
private val BodyDark = Color(0xFF5A3FD6)
private val Ink = Color(0xFF1A1F36)

/**
 * "Kiki", the app's keycap buddy (original character). Drawn as vectors; the gentle bob is a layer
 * translation driven from the layer block, so it never recomposes or re-records the drawing.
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
                val mouth = Path().apply { moveTo(40f, 62f); quadraticBezierTo(50f, 76f, 60f, 62f); close() }
                val star = starPath(50f, 8f, 7f, 3f)
                onDrawBehind {
                    withTransform({ translate(ox, oy); scale(s, s, Offset.Zero) }) {
                        // Arms (raised when cheering).
                        val armUp = mood == Mood.CHEER
                        rotate(if (armUp) -140f else -20f, Offset(20f, 60f)) {
                            drawRoundRect(BodyDark, Offset(14f, 56f), Size(22f, 9f), CornerRadius(4.5f))
                        }
                        rotate(if (armUp) 140f else 20f, Offset(80f, 60f)) {
                            drawRoundRect(BodyDark, Offset(64f, 56f), Size(22f, 9f), CornerRadius(4.5f))
                        }
                        // Feet, body (a keycap: darker base, lighter top face), antenna.
                        drawRoundRect(BodyDark, Offset(30f, 86f), Size(14f, 10f), CornerRadius(5f))
                        drawRoundRect(BodyDark, Offset(56f, 86f), Size(14f, 10f), CornerRadius(5f))
                        drawRoundRect(BodyDark, Offset(16f, 26f), Size(68f, 64f), CornerRadius(20f))
                        drawRoundRect(Body, Offset(16f, 22f), Size(68f, 62f), CornerRadius(20f))
                        drawRoundRect(BodyTop, Offset(22f, 26f), Size(56f, 48f), CornerRadius(15f))
                        drawLine(BodyDark, Offset(50f, 22f), Offset(50f, 12f), 3f, StrokeCap.Round)
                        drawPath(star, Sunshine)
                        // Face.
                        drawOval(Color.White, Offset(31f, 36f), Size(15f, 19f))
                        drawOval(Color.White, Offset(54f, 36f), Size(15f, 19f))
                        val look = if (mood == Mood.THINK) -2.5f else 0f
                        drawCircle(Ink, 4.5f, Offset(39f + look, 47f + look))
                        drawCircle(Ink, 4.5f, Offset(62f + look, 47f + look))
                        drawCircle(Color.White, 1.6f, Offset(40.5f + look, 45f + look))
                        drawCircle(Color.White, 1.6f, Offset(63.5f + look, 45f + look))
                        drawCircle(Pink.copy(alpha = 0.55f), 5f, Offset(30f, 61f))
                        drawCircle(Pink.copy(alpha = 0.55f), 5f, Offset(70f, 61f))
                        when (mood) {
                            Mood.CHEER -> drawPath(mouth, Coral)
                            Mood.HAPPY -> drawArc(Ink, 20f, 140f, false, Offset(40f, 54f), Size(20f, 14f), style = Stroke(3f, cap = StrokeCap.Round))
                            Mood.THINK -> drawLine(Ink, Offset(45f, 64f), Offset(55f, 63f), 3f, StrokeCap.Round)
                        }
                    }
                }
            },
    )
}

/** Rounded speech bubble with a tail pointing left (towards a mascot placed before it). */
@Composable
fun SpeechBubble(text: String, modifier: Modifier = Modifier, color: Color = Color.White) {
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
        val colors = listOf(Coral, Sunshine, Mint, Sky, Violet, Pink)
        List(70) {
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
 * App backdrop: a deep night-sky gradient with soft colour glows and tiny stars. Static and on its own
 * layer, so screens redrawing on top never re-record it.
 */
@Composable
fun Backdrop(modifier: Modifier = Modifier) {
    Box(
        // Offscreen = a cached hardware texture: each frame blits one bitmap instead of re-filling gradients.
        modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithCache {
            val bg = Brush.verticalGradient(listOf(Color(0xFF141933), Background, Color(0xFF1A1230)))
            val glows = listOf(
                Triple(Offset(size.width * 0.08f, size.height * 0.12f), size.height * 0.45f, Violet),
                Triple(Offset(size.width * 0.95f, size.height * 0.2f), size.height * 0.4f, Sky),
                Triple(Offset(size.width * 0.85f, size.height * 1.0f), size.height * 0.5f, Pink),
                Triple(Offset(size.width * 0.2f, size.height * 0.95f), size.height * 0.35f, Mint),
            ).map { (c, r, col) -> Triple(c, r, Brush.radialGradient(listOf(col.copy(alpha = 0.16f), Color.Transparent), c, r)) }
            val r = Random(11)
            val stars = List(60) { Offset(r.nextFloat() * size.width, r.nextFloat() * size.height) to (0.8f + r.nextFloat() * 1.8f) }
            onDrawBehind {
                drawRect(bg)
                for ((c, rad, brush) in glows) drawCircle(brush, rad, c)
                for ((o, s) in stars) drawCircle(Color.White.copy(alpha = 0.22f), s * density / 2f, o)
            }
        },
    )
}
