package com.typelantern.tv.games

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import com.typelantern.tv.audio.Sfx
import com.typelantern.tv.typing.KeyDelta
import com.typelantern.tv.typing.TypingMetrics
import kotlin.math.max
import kotlin.random.Random

/**
 * A typing game. Logic ([update], [onChar]) is plain Kotlin and unit-tested; [draw] renders onto a Canvas.
 * The host calls [update] once per display frame (dt in seconds) and redraws without recomposition.
 * Coordinates are pixels; [resize] gives the size and the overscan-safe insets for HUD and spawn areas.
 */
interface TypingGame {
    val id: String
    val score: Int
    val isOver: Boolean
    val stats: GameStats
    val resultTitle: String
    var onSound: (Sfx) -> Unit
    fun resize(w: Float, h: Float, insetX: Float, insetY: Float)
    fun update(dt: Float)
    fun onChar(c: Char)
    fun draw(d: DrawScope, text: GameText)
}

/** Keystroke accounting for games, folded into the same per-key stats as lessons. */
class GameStats {
    var hits = 0
        private set
    var errors = 0
        private set
    private val attempts = IntArray(128)
    private val errs = IntArray(128)

    fun hit(c: Char) {
        hits++
        if (c.code < 128) attempts[c.code]++
    }

    /** [expected] is the key the player should have pressed, when the game knows it. */
    fun miss(expected: Char?) {
        errors++
        if (expected != null && expected.code < 128) {
            attempts[expected.code]++
            errs[expected.code]++
        }
    }

    fun keyDeltas(): List<KeyDelta> = (0 until 128).filter { attempts[it] > 0 }.map { KeyDelta(it, attempts[it], errs[it], 0L, 0) }

    fun metrics(elapsedMs: Long): TypingMetrics {
        val ms = max(elapsedMs, 1000L)
        val minutes = ms / 60000.0
        val typed = hits + errors
        val gross = typed / 5.0 / minutes
        return TypingMetrics(
            grossWpm = gross,
            netWpm = max(0.0, gross - errors / minutes),
            kpm = typed / minutes,
            accuracy = if (typed == 0) 100.0 else hits * 100.0 / typed,
            consistency = 0.0,
            typed = typed,
            errors = errors,
            elapsedMs = ms,
        )
    }
}

/** Letters and words limited to the keys the child knows. */
class WordSource(words: List<String>, letters: Set<Char>, private val random: Random) {
    private val letterList: List<Char> = letters.filter { it.isLetter() }.ifEmpty { "asdfjkl".toList() }
    private val pool: List<String> = words.filter { w -> w.length in 2..7 && w.all { it in letters } }

    fun letter(): Char = letterList[random.nextInt(letterList.size)]

    fun word(maxLen: Int): String {
        val fit = pool.filter { it.length <= maxLen }
        if (fit.size >= 6) return fit[random.nextInt(fit.size)]
        val n = random.nextInt(2, (minOf(4, maxLen) + 1).coerceAtLeast(3))
        return String(CharArray(n) { letter() })
    }

    companion object {
        const val HOME_ROW = "asdfghjkl"
    }
}

/** Caches text layouts so the per-frame draw does not re-measure (or allocate) strings it has seen. */
class GameText(private val measurer: TextMeasurer) {
    private val caches = HashMap<Int, HashMap<String, TextLayoutResult>>()

    fun layout(density: Density, s: String, sizePx: Float, mono: Boolean = false): TextLayoutResult {
        val key = (sizePx.toInt() shl 1) or (if (mono) 1 else 0)
        val m = caches.getOrPut(key) { HashMap() }
        if (m.size > 300) m.clear()
        return m.getOrPut(s) {
            measurer.measure(
                s,
                TextStyle(
                    fontSize = with(density) { sizePx.toSp() },
                    fontWeight = FontWeight.Bold,
                    fontFamily = if (mono) FontFamily.Monospace else FontFamily.Default,
                ),
            )
        }
    }

    /** Draws [s] with its anchor at ([x], [y]); [alignX] 0 = left edge, 0.5 = centre, 1 = right edge. Vertically centred. */
    fun draw(d: DrawScope, s: String, sizePx: Float, color: Color, x: Float, y: Float, alignX: Float = 0.5f, mono: Boolean = false) {
        val l = layout(d, s, sizePx, mono)
        d.drawText(l, color, Offset(x - l.size.width * alignX, y - l.size.height / 2f))
    }

    fun width(d: Density, s: String, sizePx: Float, mono: Boolean = false): Float = layout(d, s, sizePx, mono).size.width.toFloat()
}
