package com.typelantern.tv.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import com.typelantern.tv.ui.theme.Background
import com.typelantern.tv.ui.theme.Coral
import com.typelantern.tv.ui.theme.FingerColors
import com.typelantern.tv.ui.theme.Mint
import com.typelantern.tv.ui.theme.Pink
import com.typelantern.tv.ui.theme.Sky
import com.typelantern.tv.ui.theme.Sunshine
import com.typelantern.tv.ui.theme.Violet
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Small colourful illustrations, drawn as vectors in a 100 x 100 box (no bitmaps). Drawing commands are
 * recorded once per size by [drawWithCache], so these cost nothing per frame.
 */
enum class Art {
    LEARN, REVIEW, TESTS, GAMES, PROGRESS, SETTINGS,
    BALLOON, ROCKET, METEOR, LOCK, TROPHY, STAR, FLAME, KEYBOARD, BULB, SPEAKER, MEDAL, PERSON, PLUS, CHECK,
    HOME, MOUNTAIN, FISH, CROWN, BOLT, HASH, NUMPAD, LANTERN;

    companion object {
        fun forCourse(icon: String): Art = when (icon) {
            "home" -> HOME
            "mountain" -> MOUNTAIN
            "fish" -> FISH
            "crown" -> CROWN
            "bolt" -> BOLT
            "hash" -> HASH
            "numpad" -> NUMPAD
            else -> LEARN
        }
    }
}

private val Paper = Color(0xFFFFF4E0)
private val Paper2 = Color(0xFFFFE3B8)
private val Rock = Color(0xFF8B5E3C)
private val RockDark = Color(0xFF6B4528)
private val Gold = Color(0xFFFFC857)
private val GoldDark = Color(0xFFE09A2A)
private val Steel = Color(0xFFB4B9D6)
private val Ink = Color(0xFF1A1F36)

@Composable
fun ArtIcon(art: Art, modifier: Modifier = Modifier, tint: Color? = null) {
    Box(
        // Own layer: recorded once and reused when the card around it redraws (e.g. on focus).
        modifier.graphicsLayer().drawWithCache {
            val s = minOf(size.width, size.height) / 100f
            val ox = (size.width - 100f * s) / 2f
            val oy = (size.height - 100f * s) / 2f
            onDrawBehind {
                withTransform({
                    translate(ox, oy)
                    scale(s, s, pivot = Offset.Zero)
                }) { drawArt(art, tint) }
            }
        },
    )
}

private fun DrawScope.rr(c: Color, x: Float, y: Float, w: Float, h: Float, r: Float) =
    drawRoundRect(c, Offset(x, y), Size(w, h), CornerRadius(r))

private fun DrawScope.line(c: Color, x1: Float, y1: Float, x2: Float, y2: Float, w: Float) =
    drawLine(c, Offset(x1, y1), Offset(x2, y2), w, StrokeCap.Round)

fun starPath(cx: Float, cy: Float, outer: Float, inner: Float, path: Path = Path()): Path {
    path.reset()
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) outer else inner
        val a = -PI / 2 + i * PI / 5
        val x = cx + (r * cos(a)).toFloat()
        val y = cy + (r * sin(a)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

private fun poly(vararg p: Float): Path = Path().apply {
    moveTo(p[0], p[1])
    var i = 2
    while (i < p.size) { lineTo(p[i], p[i + 1]); i += 2 }
    close()
}

private fun DrawScope.drawArt(art: Art, tint: Color?) {
    when (art) {
        Art.LANTERN -> drawLantern(lanternHalo())
        Art.LEARN -> {
            rr(Violet, 6f, 24f, 88f, 62f, 10f)
            rr(Paper, 11f, 20f, 39f, 60f, 6f)
            rr(Paper2, 50f, 20f, 39f, 60f, 6f)
            line(Violet, 50f, 22f, 50f, 78f, 3f)
            for ((i, c) in listOf(Sky, Pink, Mint).withIndex()) {
                line(c, 18f, 34f + i * 12f, 42f, 34f + i * 12f, 5f)
                line(c, 58f, 34f + i * 12f, 82f - i * 6f, 34f + i * 12f, 5f)
            }
            drawPath(starPath(84f, 14f, 10f, 4.5f), Sunshine)
        }
        Art.REVIEW -> {
            rr(Color(0xFF1C9C74), 10f, 36f, 52f, 52f, 12f)
            rr(Mint, 10f, 30f, 52f, 50f, 12f)
            rr(Color(0xFF7FF3CB), 18f, 36f, 36f, 30f, 8f)
            drawCircle(Sky.copy(alpha = 0.35f), 22f, Offset(62f, 44f))
            drawCircle(Color.White, 22f, Offset(62f, 44f), style = Stroke(7f))
            line(Sunshine, 78f, 60f, 92f, 76f, 10f)
        }
        Art.TESTS -> {
            rr(Coral, 43f, 6f, 14f, 10f, 3f)
            rr(Coral, 76f, 20f, 10f, 8f, 3f)
            drawCircle(Color.White, 36f, Offset(50f, 56f))
            drawCircle(Coral, 36f, Offset(50f, 56f), style = Stroke(6f))
            for (i in 0 until 12) {
                val a = i * PI / 6
                line(Steel, 50f + 26f * cos(a).toFloat(), 56f + 26f * sin(a).toFloat(), 50f + 30f * cos(a).toFloat(), 56f + 30f * sin(a).toFloat(), 2.5f)
            }
            line(Violet, 50f, 56f, 50f, 32f, 6f)
            line(Coral, 50f, 56f, 68f, 48f, 4f)
            drawCircle(Ink, 5f, Offset(50f, 56f))
        }
        Art.GAMES -> {
            drawCircle(Coral, 16f, Offset(25f, 66f))
            drawCircle(Coral, 16f, Offset(75f, 66f))
            rr(Coral, 8f, 32f, 84f, 42f, 21f)
            rr(Color.White, 18f, 48f, 22f, 8f, 3f)
            rr(Color.White, 25f, 41f, 8f, 22f, 3f)
            drawCircle(Sunshine, 5.5f, Offset(70f, 44f))
            drawCircle(Mint, 5.5f, Offset(80f, 53f))
            drawCircle(Sky, 5.5f, Offset(70f, 62f))
            drawCircle(Pink, 5.5f, Offset(60f, 53f))
        }
        Art.PROGRESS -> {
            rr(Mint, 12f, 60f, 20f, 30f, 5f)
            rr(Sky, 40f, 42f, 20f, 48f, 5f)
            rr(Sunshine, 68f, 24f, 20f, 66f, 5f)
            val p = Path().apply { moveTo(10f, 48f); lineTo(36f, 30f); lineTo(52f, 36f); lineTo(80f, 10f) }
            drawPath(p, Pink, style = Stroke(6f, cap = StrokeCap.Round))
            drawPath(poly(88f, 4f, 72f, 8f, 84f, 20f), Pink)
        }
        Art.SETTINGS -> {
            for (i in 0 until 8) rotate(i * 45f, Offset(50f, 50f)) { rr(Sky, 42f, 8f, 16f, 22f, 5f) }
            drawCircle(Sky, 32f, Offset(50f, 50f))
            drawCircle(Color(0xFF9AD8FF), 20f, Offset(50f, 50f))
            drawCircle(Ink, 10f, Offset(50f, 50f))
        }
        Art.BALLOON -> {
            val str = Path().apply { moveTo(34f, 58f); cubicTo(30f, 70f, 40f, 80f, 34f, 96f) }
            drawPath(str, Color.White.copy(alpha = 0.8f), style = Stroke(2f))
            val str2 = Path().apply { moveTo(62f, 66f); cubicTo(58f, 78f, 68f, 86f, 60f, 96f) }
            drawPath(str2, Color.White.copy(alpha = 0.8f), style = Stroke(2f))
            drawOval(Sky, Offset(14f, 16f), Size(40f, 44f))
            drawOval(Color.White.copy(alpha = 0.45f), Offset(22f, 22f), Size(9f, 14f))
            drawPath(poly(34f, 58f, 30f, 64f, 38f, 64f), Sky)
            drawOval(Coral, Offset(40f, 8f), Size(44f, 50f))
            drawOval(Color.White.copy(alpha = 0.5f), Offset(49f, 16f), Size(10f, 16f))
            drawPath(poly(62f, 58f, 57f, 66f, 67f, 66f), Coral)
        }
        Art.ROCKET -> rotate(40f, Offset(50f, 50f)) {
            drawOval(Sunshine, Offset(40f, 70f), Size(20f, 28f))
            drawOval(Coral, Offset(44f, 72f), Size(12f, 18f))
            drawPath(poly(38f, 52f, 24f, 76f, 38f, 72f), Coral)
            drawPath(poly(62f, 52f, 76f, 76f, 62f, 72f), Coral)
            rr(Color.White, 37f, 22f, 26f, 54f, 13f)
            drawPath(poly(37f, 32f, 50f, 4f, 63f, 32f), Coral)
            drawCircle(Sky, 8f, Offset(50f, 42f))
            drawCircle(Violet, 8f, Offset(50f, 42f), style = Stroke(3f))
        }
        Art.METEOR -> {
            drawCircle(Sunshine.copy(alpha = 0.35f), 9f, Offset(18f, 18f))
            drawCircle(Coral.copy(alpha = 0.5f), 13f, Offset(30f, 30f))
            drawCircle(Sunshine.copy(alpha = 0.75f), 17f, Offset(43f, 43f))
            drawCircle(Rock, 25f, Offset(60f, 60f))
            drawCircle(RockDark, 7f, Offset(52f, 54f))
            drawCircle(RockDark, 5f, Offset(68f, 68f))
            drawCircle(RockDark, 4f, Offset(70f, 52f))
        }
        Art.LOCK -> {
            val c = tint ?: Steel
            drawArc(c, 180f, 180f, false, Offset(30f, 14f), Size(40f, 44f), style = Stroke(9f))
            line(c, 30f, 36f, 30f, 48f, 9f)
            line(c, 70f, 36f, 70f, 48f, 9f)
            rr(Sunshine, 20f, 44f, 60f, 46f, 10f)
            rr(GoldDark, 20f, 78f, 60f, 12f, 6f)
            drawCircle(Ink, 7f, Offset(50f, 62f))
            rr(Ink, 46f, 62f, 8f, 14f, 3f)
        }
        Art.TROPHY -> {
            drawArc(Gold, 90f, 180f, false, Offset(10f, 18f), Size(26f, 28f), style = Stroke(6f))
            drawArc(Gold, -90f, 180f, false, Offset(64f, 18f), Size(26f, 28f), style = Stroke(6f))
            val cup = Path().apply {
                moveTo(24f, 12f); lineTo(76f, 12f); lineTo(74f, 36f)
                cubicTo(72f, 54f, 60f, 62f, 50f, 62f); cubicTo(40f, 62f, 28f, 54f, 26f, 36f); close()
            }
            drawPath(cup, Gold)
            rr(GoldDark, 44f, 60f, 12f, 14f, 2f)
            rr(Gold, 30f, 72f, 40f, 16f, 5f)
            rr(GoldDark, 30f, 82f, 40f, 6f, 3f)
            drawPath(starPath(50f, 34f, 13f, 5.5f), Color.White)
        }
        Art.STAR -> {
            drawPath(starPath(50f, 54f, 46f, 20f), tint ?: Gold)
            drawPath(starPath(50f, 54f, 30f, 13f), Color.White.copy(alpha = 0.25f))
        }
        Art.FLAME -> {
            val outer = Path().apply {
                moveTo(50f, 6f); cubicTo(64f, 26f, 84f, 40f, 82f, 64f); cubicTo(80f, 84f, 66f, 94f, 50f, 94f)
                cubicTo(34f, 94f, 20f, 84f, 18f, 64f); cubicTo(17f, 48f, 30f, 40f, 34f, 26f); cubicTo(40f, 36f, 44f, 38f, 46f, 40f)
                cubicTo(46f, 28f, 46f, 18f, 50f, 6f); close()
            }
            drawPath(outer, Coral)
            val inner = Path().apply {
                moveTo(50f, 44f); cubicTo(60f, 56f, 68f, 64f, 66f, 76f); cubicTo(64f, 86f, 58f, 90f, 50f, 90f)
                cubicTo(42f, 90f, 35f, 86f, 34f, 76f); cubicTo(33f, 64f, 42f, 58f, 50f, 44f); close()
            }
            drawPath(inner, Sunshine)
        }
        Art.KEYBOARD -> {
            rr(Color(0xFF3A4170), 4f, 26f, 92f, 52f, 9f)
            val colors = listOf(FingerColors.LeftPinky, FingerColors.LeftRing, FingerColors.LeftMiddle, FingerColors.LeftIndex,
                FingerColors.RightIndex, FingerColors.RightMiddle, FingerColors.RightRing, FingerColors.RightPinky)
            for (r in 0 until 3) for (k in 0 until 8) rr(colors[k], 10f + k * 10.5f + r * 2f, 32f + r * 12f, 8f, 9f, 2.5f)
            rr(Steel, 28f, 68f, 44f, 6f, 2.5f)
        }
        Art.BULB -> {
            for (i in 0 until 7) {
                val a = PI + i * PI / 6
                line(Sunshine, 50f + 34f * cos(a).toFloat(), 42f + 34f * sin(a).toFloat(), 50f + 42f * cos(a).toFloat(), 42f + 42f * sin(a).toFloat(), 4f)
            }
            drawCircle(Sunshine, 26f, Offset(50f, 42f))
            drawCircle(Color.White.copy(alpha = 0.5f), 8f, Offset(41f, 34f))
            rr(Steel, 38f, 64f, 24f, 10f, 3f)
            rr(Color(0xFF8A90B5), 40f, 74f, 20f, 8f, 3f)
            rr(Steel, 44f, 82f, 12f, 6f, 3f)
        }
        Art.SPEAKER -> {
            rr(Violet, 10f, 36f, 20f, 28f, 4f)
            drawPath(poly(28f, 36f, 52f, 16f, 52f, 84f, 28f, 64f), Violet)
            drawArc(Mint, -45f, 90f, false, Offset(46f, 34f), Size(28f, 32f), style = Stroke(6f, cap = StrokeCap.Round))
            drawArc(Sky, -45f, 90f, false, Offset(46f, 20f), Size(44f, 60f), style = Stroke(6f, cap = StrokeCap.Round))
        }
        Art.MEDAL -> {
            drawPath(poly(30f, 6f, 46f, 6f, 58f, 44f, 42f, 44f), Sky)
            drawPath(poly(70f, 6f, 54f, 6f, 42f, 44f, 58f, 44f), Coral)
            drawCircle(GoldDark, 28f, Offset(50f, 64f))
            drawCircle(Gold, 23f, Offset(50f, 64f))
            drawPath(starPath(50f, 65f, 14f, 6f), Color.White)
        }
        Art.PERSON -> {
            val c = tint ?: Violet
            drawCircle(c, 20f, Offset(50f, 32f))
            rr(c, 18f, 58f, 64f, 36f, 18f)
            drawCircle(Ink, 3f, Offset(43f, 30f))
            drawCircle(Ink, 3f, Offset(57f, 30f))
            drawArc(Ink, 20f, 140f, false, Offset(41f, 28f), Size(18f, 14f), style = Stroke(3f, cap = StrokeCap.Round))
        }
        Art.PLUS -> {
            drawCircle(tint ?: Mint, 44f, Offset(50f, 50f))
            line(Color.White, 50f, 28f, 50f, 72f, 10f)
            line(Color.White, 28f, 50f, 72f, 50f, 10f)
        }
        Art.CHECK -> {
            drawCircle(tint ?: Mint, 44f, Offset(50f, 50f))
            val p = Path().apply { moveTo(28f, 52f); lineTo(44f, 68f); lineTo(74f, 34f) }
            drawPath(p, Color.White, style = Stroke(10f, cap = StrokeCap.Round))
        }
        Art.HOME -> {
            rr(Sunshine, 20f, 44f, 60f, 46f, 6f)
            drawPath(poly(10f, 48f, 50f, 10f, 90f, 48f), Coral)
            rr(Violet, 42f, 62f, 16f, 28f, 4f)
            rr(Sky, 26f, 54f, 12f, 12f, 3f)
            rr(Sky, 62f, 54f, 12f, 12f, 3f)
            rr(RockDark, 66f, 18f, 9f, 18f, 2f)
        }
        Art.MOUNTAIN -> {
            drawPath(poly(2f, 90f, 36f, 34f, 70f, 90f), Sky)
            drawPath(poly(30f, 90f, 64f, 16f, 98f, 90f), Mint)
            drawPath(poly(55f, 36f, 64f, 16f, 73f, 36f, 68f, 32f, 64f, 38f, 60f, 32f), Color.White)
            line(Color.White, 64f, 16f, 64f, 2f, 3f)
            drawPath(poly(64f, 2f, 80f, 7f, 64f, 12f), Coral)
        }
        Art.FISH -> {
            drawPath(poly(66f, 50f, 94f, 30f, 94f, 70f), Coral)
            drawOval(Sky, Offset(10f, 28f), Size(64f, 44f))
            drawOval(Color.White.copy(alpha = 0.3f), Offset(20f, 34f), Size(30f, 14f))
            drawCircle(Color.White, 7f, Offset(28f, 46f))
            drawCircle(Ink, 3.5f, Offset(29f, 46f))
            drawArc(Ink, 20f, 120f, false, Offset(14f, 50f), Size(16f, 10f), style = Stroke(2.5f, cap = StrokeCap.Round))
            drawCircle(Color.White.copy(alpha = 0.7f), 4f, Offset(10f, 20f), style = Stroke(2f))
            drawCircle(Color.White.copy(alpha = 0.7f), 6f, Offset(18f, 8f), style = Stroke(2f))
        }
        Art.CROWN -> {
            drawPath(poly(10f, 76f, 14f, 26f, 32f, 50f, 50f, 18f, 68f, 50f, 86f, 26f, 90f, 76f), Gold)
            rr(GoldDark, 10f, 72f, 80f, 14f, 4f)
            drawCircle(Coral, 6f, Offset(30f, 79f))
            drawCircle(Sky, 6f, Offset(50f, 79f))
            drawCircle(Mint, 6f, Offset(70f, 79f))
            drawCircle(Pink, 5f, Offset(14f, 24f))
            drawCircle(Pink, 5f, Offset(50f, 16f))
            drawCircle(Pink, 5f, Offset(86f, 24f))
        }
        Art.BOLT -> {
            drawPath(poly(58f, 4f, 18f, 56f, 46f, 56f, 36f, 96f, 82f, 40f, 54f, 40f), Sunshine)
            drawPath(poly(58f, 4f, 18f, 56f, 30f, 56f), Color.White.copy(alpha = 0.3f))
        }
        Art.HASH -> {
            line(Pink, 38f, 10f, 28f, 90f, 10f)
            line(Pink, 70f, 10f, 60f, 90f, 10f)
            line(Sky, 14f, 34f, 88f, 34f, 10f)
            line(Sky, 10f, 66f, 84f, 66f, 10f)
        }
        Art.NUMPAD -> {
            val c = listOf(Coral, Sunshine, Mint, Sky, Violet, Pink, Coral, Sunshine, Mint)
            for (r in 0 until 3) for (k in 0 until 3) rr(c[r * 3 + k], 8f + k * 30f, 8f + r * 30f, 24f, 24f, 6f)
        }
    }
}

/** [count] gold stars out of [max], drawn (no font glyphs needed). */
@Composable
fun StarRow(count: Int, modifier: Modifier = Modifier, max: Int = 3) {
    Box(
        modifier.drawWithCache {
            val step = size.width / max
            val r = minOf(step, size.height) * 0.46f
            val paths = List(max) { i -> starPath(step * (i + 0.5f), size.height / 2f + r * 0.08f, r, r * 0.45f) }
            onDrawBehind {
                paths.forEachIndexed { i, p ->
                    if (i < count) drawPath(p, Gold) else drawPath(p, Color.White.copy(alpha = 0.18f))
                }
            }
        },
    )
}

/** Dark-on-light colour for text on a bright accent. */
val OnAccent = Background
