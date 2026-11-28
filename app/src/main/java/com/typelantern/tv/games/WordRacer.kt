package com.typelantern.tv.games

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.typelantern.tv.audio.Sfx
import com.typelantern.tv.ui.theme.Background
import com.typelantern.tv.ui.theme.Coral
import com.typelantern.tv.ui.theme.Mint
import com.typelantern.tv.ui.theme.OnSurfaceMuted
import com.typelantern.tv.ui.theme.Sky
import com.typelantern.tv.ui.theme.Sunshine
import com.typelantern.tv.ui.theme.Surface1
import com.typelantern.tv.ui.theme.Violet
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

/**
 * Type the words to fly your rocket to the finish before the pace car (driving at [paceWpm]). The pace car starts
 * on your first key. Each correct letter moves the rocket; mistakes shake it.
 */
class WordRacer(source: WordSource, random: Random, val paceWpm: Int) : TypingGame {
    val text: String = List(8) { source.word(6) }.joinToString(" ")

    override val id = ID
    override val stats = GameStats()
    override var onSound: (Sfx) -> Unit = {}

    var won: Boolean? = null
        private set
    override val isOver get() = won != null
    override val resultTitle get() = if (won == true) "You won the race!" else "The pace car won this time"

    private var pos = 0
    private var pace = 0f
    private var started = false
    private var shake = 0f
    private var t = 0f
    private var finalScore = -1
    override val score get() = if (finalScore >= 0) finalScore else pos * 10

    private var w = 0f
    private var h = 0f
    private var ix = 0f
    private var iy = 0f
    private val rocket = Path()

    override fun resize(w: Float, h: Float, insetX: Float, insetY: Float) {
        this.w = w; this.h = h; ix = insetX; iy = insetY
    }

    override fun update(dt: Float) {
        t += dt
        shake = max(0f, shake - dt)
        if (!started || isOver) return
        pace += paceWpm * 5f / 60f * dt
        if (pace >= text.length) end(false)
    }

    override fun onChar(c: Char) {
        if (isOver) return
        started = true
        val want = text[pos]
        if (c == want) {
            stats.hit(want)
            pos++
            onSound(Sfx.CLICK)
            if (pos == text.length) end(true)
        } else {
            stats.miss(want)
            shake = 0.25f
            onSound(Sfx.THUD)
        }
    }

    private fun end(win: Boolean) {
        won = win
        // Bonus for winning by a wide margin.
        finalScore = pos * 10 + if (win) 300 + ((text.length - pace) * 5).toInt().coerceAtLeast(0) else 0
        onSound(if (win) Sfx.CHIME else Sfx.THUD)
    }

    override fun draw(d: DrawScope, text: GameText) = with(d) {
        drawRect(Background)
        val start = ix + h * 0.16f // room for the rocket's flame and the car's tail at the start line
        val finish = w - ix - w * 0.06f
        val laneH = h * 0.16f
        val lane1 = h * 0.56f
        val lane2 = h * 0.78f

        // Lanes and checkered finish line.
        for (y in listOf(lane1, lane2)) {
            drawRoundRect(Surface1, Offset(start - h * 0.04f, y - laneH / 2), Size(finish - start + h * 0.08f, laneH), CornerRadius(laneH / 2))
            var x = start
            while (x < finish) {
                drawLine(OnSurfaceMuted.copy(alpha = 0.25f), Offset(x, y), Offset(x + h * 0.03f, y), 3f)
                x += h * 0.07f
            }
        }
        val sq = laneH / 6
        for (row in 0 until 15) for (col in 0 until 2) {
            val y0 = lane1 - laneH / 2 + row * sq
            if (y0 > lane2 + laneH / 2) break
            drawRect(if ((row + col) % 2 == 0) Color.White else Color.Black, Offset(finish + col * sq, y0), Size(sq, sq))
        }

        // Player rocket.
        val px = start + (finish - start) * pos / this@WordRacer.text.length
        val jitter = if (shake > 0) sin(t * 80f) * h * 0.01f else 0f
        val rh = laneH * 0.55f
        val rx = px + jitter
        val flame = rh * (0.5f + 0.25f * sin(t * 30f))
        drawCircle(Sunshine.copy(alpha = 0.8f), rh * 0.28f, Offset(rx - rh * 1.2f - flame * 0.3f, lane1))
        drawCircle(Coral.copy(alpha = 0.7f), rh * 0.2f, Offset(rx - rh * 1.3f - flame * 0.6f, lane1))
        drawRoundRect(Violet, Offset(rx - rh * 1.2f, lane1 - rh / 2), Size(rh * 1.4f, rh), CornerRadius(rh * 0.3f))
        rocket.reset()
        rocket.moveTo(rx + rh * 0.2f, lane1 - rh / 2)
        rocket.lineTo(rx + rh * 0.9f, lane1)
        rocket.lineTo(rx + rh * 0.2f, lane1 + rh / 2)
        rocket.close()
        drawPath(rocket, Coral)
        drawCircle(Sky, rh * 0.18f, Offset(rx - rh * 0.25f, lane1))

        // Pace car.
        val cx = start + (finish - start) * (pace / this@WordRacer.text.length).coerceAtMost(1f)
        drawRoundRect(Sky, Offset(cx - rh * 1.3f, lane2 - rh * 0.45f), Size(rh * 1.6f, rh * 0.6f), CornerRadius(rh * 0.2f))
        drawRoundRect(Sky.copy(alpha = 0.7f), Offset(cx - rh * 0.9f, lane2 - rh * 0.8f), Size(rh * 0.8f, rh * 0.4f), CornerRadius(rh * 0.15f))
        drawCircle(Color.Black, rh * 0.18f, Offset(cx - rh * 0.95f, lane2 + rh * 0.18f))
        drawCircle(Color.Black, rh * 0.18f, Offset(cx - rh * 0.05f, lane2 + rh * 0.18f))

        val small = h * 0.045f
        text.draw(this, "You", small, Violet, ix, lane1 - laneH * 0.75f, alignX = 0f)
        text.draw(this, "Pace car  $paceWpm WPM", small, Sky, ix, lane2 - laneH * 0.75f, alignX = 0f)

        // Text strip: a window of the race text around the cursor, monospace.
        val big = h * 0.085f
        val adv = text.width(this, "M", big, mono = true)
        val from = max(0, pos - 4)
        val stripY = iy + h * 0.2f
        var x = w * 0.3f - adv * (pos - from) // cursor about a third across: more upcoming text is visible
        for (i in from until minOf(this@WordRacer.text.length, from + 40)) {
            if (x > w - ix) break
            val ch = this@WordRacer.text[i]
            if (i == pos) drawRoundRect(if (shake > 0) Coral.copy(alpha = 0.6f) else Violet.copy(alpha = 0.5f), Offset(x - 4f, stripY - big * 0.7f), Size(adv + 8f, big * 1.4f), CornerRadius(10f))
            if (ch != ' ') text.draw(this, ch.toString(), big, if (i < pos) Mint.copy(alpha = 0.6f) else Color.White, x + adv / 2f, stripY, mono = true)
            x += adv
        }
        val hud = h * 0.05f
        text.draw(this, if (started) "${pos * 100 / this@WordRacer.text.length}% of the race" else "Start typing to race!", hud, Sunshine, w / 2f, iy + hud * 0.8f)
    }

    companion object {
        const val ID = "racer"
    }
}
