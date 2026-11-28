package com.typelantern.tv.games

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.typelantern.tv.audio.Sfx
import com.typelantern.tv.ui.theme.Background
import com.typelantern.tv.ui.theme.Coral
import com.typelantern.tv.ui.theme.Mint
import com.typelantern.tv.ui.theme.Pink
import com.typelantern.tv.ui.theme.Sky
import com.typelantern.tv.ui.theme.Sunshine
import com.typelantern.tv.ui.theme.Violet
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

/** Letter balloons float up; type a letter to pop it before it escapes. 5 lives; speeds up every 10 pops. */
class SkyPop(private val source: WordSource, private val random: Random) : TypingGame {
    private class Balloon(val x: Float, var y: Float, val c: Char, val color: Color, val speed: Float, val phase: Float) {
        var popT = -1f
    }

    override val id = ID
    override var score = 0
        private set
    var lives = MAX_LIVES
        private set
    override val stats = GameStats()
    override val isOver get() = lives <= 0
    override val resultTitle = "The balloons got away!"
    override var onSound: (Sfx) -> Unit = {}

    private val balloons = ArrayList<Balloon>()
    private var w = 0f
    private var h = 0f
    private var ix = 0f
    private var iy = 0f
    private var r = 0f
    private var t = 0f
    private var spawnIn = 0.3f
    private var sky: Brush? = null
    private val level get() = score / 10

    /** Letters currently on screen (not popping). */
    fun visibleLetters(): List<Char> = balloons.filter { it.popT < 0 }.map { it.c }

    override fun resize(w: Float, h: Float, insetX: Float, insetY: Float) {
        this.w = w; this.h = h; ix = insetX; iy = insetY
        r = h * 0.075f
        sky = Brush.verticalGradient(listOf(Color(0xFF17204A), Color(0xFF3A2760)))
    }

    override fun update(dt: Float) {
        if (w == 0f || isOver) return
        t += dt
        spawnIn -= dt
        if (spawnIn <= 0f) {
            spawn()
            spawnIn = max(0.55f, 1.7f - level * 0.12f)
        }
        val it = balloons.iterator()
        while (it.hasNext()) {
            val b = it.next()
            if (b.popT >= 0f) {
                b.popT += dt
                if (b.popT > POP_TIME) it.remove()
                continue
            }
            b.y -= b.speed * dt
            if (b.y < -r * 1.2f) {
                it.remove()
                lives--
                onSound(Sfx.THUD)
            }
        }
    }

    private fun spawn() {
        val onScreen = visibleLetters()
        var c = source.letter()
        repeat(6) { if (c in onScreen) c = source.letter() } // avoid duplicates on screen when possible
        val margin = ix + r * 1.4f
        val x = margin + random.nextFloat() * (w - 2 * margin).coerceAtLeast(0f)
        val speed = h * (0.10f + 0.012f * level) * (0.85f + random.nextFloat() * 0.3f)
        balloons += Balloon(x, h + r, c, COLORS[random.nextInt(COLORS.size)], speed, random.nextFloat() * 6.28f)
    }

    override fun onChar(c: Char) {
        if (isOver) return
        val lc = c.lowercaseChar()
        val b = balloons.filter { it.popT < 0 && it.c == lc }.minByOrNull { it.y } // the one closest to escaping
        if (b != null) {
            b.popT = 0f
            score++
            stats.hit(lc)
            onSound(Sfx.POP)
        } else {
            stats.miss(null)
            onSound(Sfx.THUD)
        }
    }

    override fun draw(d: DrawScope, text: GameText) = with(d) {
        sky?.let { drawRect(it) }
        // Drifting clouds.
        for (i in 0 until 4) {
            val cx = ((i * 0.31f + t * 0.01f * (i + 1)) % 1.2f - 0.1f) * w
            val cy = h * (0.18f + 0.17f * i)
            for (k in 0 until 3) drawCircle(Color.White.copy(alpha = 0.05f), r * (0.9f + k * 0.25f), Offset(cx + k * r * 0.9f, cy))
        }
        for (b in balloons) {
            if (b.popT >= 0f) {
                val p = b.popT / POP_TIME
                drawCircle(b.color.copy(alpha = 1f - p), r * (1f + p * 1.6f), Offset(b.x, b.y), style = Stroke(r * 0.14f))
                continue
            }
            val sway = sin(t * 2f + b.phase) * r * 0.15f
            val cx = b.x + sway
            drawLine(Color.White.copy(alpha = 0.45f), Offset(cx, b.y + r * 1.1f), Offset(cx - sway * 2f, b.y + r * 2.6f), 3f)
            drawOval(b.color, Offset(cx - r * 0.92f, b.y - r * 1.1f), Size(r * 1.84f, r * 2.2f))
            drawCircle(Color.White.copy(alpha = 0.35f), r * 0.22f, Offset(cx - r * 0.38f, b.y - r * 0.5f))
            text.draw(this, b.c.toString(), r * 1.1f, Background, cx, b.y)
        }
        val hud = h * 0.055f
        text.draw(this, "Score $score", hud, Color.White, ix, iy + hud, alignX = 0f)
        text.draw(this, "♥".repeat(lives) + "♡".repeat(MAX_LIVES - lives), hud, Coral, w - ix, iy + hud, alignX = 1f)
        text.draw(this, "Level ${level + 1}", hud * 0.8f, Sunshine, w / 2f, iy + hud)
    }

    companion object {
        const val ID = "skypop"
        const val MAX_LIVES = 5
        private const val POP_TIME = 0.3f
        private val COLORS = listOf(Coral, Mint, Sunshine, Sky, Pink, Violet)
    }
}
