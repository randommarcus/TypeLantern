package com.typelantern.tv.games

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.typelantern.tv.audio.Sfx
import com.typelantern.tv.ui.theme.Coral
import com.typelantern.tv.ui.theme.Mint
import com.typelantern.tv.ui.theme.Sky
import com.typelantern.tv.ui.theme.Sunshine
import com.typelantern.tv.ui.theme.Surface2
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

/**
 * Words fall as meteors. Type a word to zap it: the first letter locks on to the lowest meteor starting with it.
 * A meteor reaching the base costs a shield (3 shields). Waves get bigger, faster and use longer words.
 */
class MeteorDefense(private val source: WordSource, private val random: Random) : TypingGame {
    private class Meteor(val x: Float, var y: Float, val word: String, val speed: Float) {
        var typed = 0
    }

    private class Boom(val x: Float, val y: Float) {
        var t = 0f
    }

    override val id = ID
    override var score = 0
        private set
    var shields = MAX_SHIELDS
        private set
    var wave = 1
        private set
    override val stats = GameStats()
    override val isOver get() = shields <= 0
    override val resultTitle = "The meteors broke through!"
    override var onSound: (Sfx) -> Unit = {}

    private val meteors = ArrayList<Meteor>()
    private val booms = ArrayList<Boom>()
    private var target: Meteor? = null
    private var toSpawn = waveSize(1)
    private var spawnIn = 1.0f
    private var laserT = 0f
    private var bannerT = 2f
    private var t = 0f
    private var w = 0f
    private var h = 0f
    private var ix = 0f
    private var iy = 0f
    private var stars = FloatArray(0)

    fun meteorWords(): List<String> = meteors.map { it.word }

    override fun resize(w: Float, h: Float, insetX: Float, insetY: Float) {
        this.w = w; this.h = h; ix = insetX; iy = insetY
        val r = Random(7)
        stars = FloatArray(90) { r.nextFloat() }
    }

    private val baseY get() = h * 0.86f
    private val meteorR get() = h * 0.045f

    override fun update(dt: Float) {
        if (w == 0f || isOver) return
        t += dt
        laserT = max(0f, laserT - dt)
        bannerT = max(0f, bannerT - dt)
        booms.forEach { it.t += dt }
        booms.removeAll { it.t > 0.45f }

        if (toSpawn > 0) {
            spawnIn -= dt
            if (spawnIn <= 0f) {
                spawn()
                toSpawn--
                spawnIn = max(0.9f, 2.4f - 0.2f * wave)
            }
        } else if (meteors.isEmpty()) {
            wave++
            toSpawn = waveSize(wave)
            spawnIn = 2f
            bannerT = 2f
            onSound(Sfx.CHIME)
        }

        val it = meteors.iterator()
        while (it.hasNext()) {
            val m = it.next()
            m.y += m.speed * dt
            if (m.y >= baseY - meteorR) {
                it.remove()
                if (m === target) target = null
                shields--
                booms += Boom(m.x, baseY - meteorR)
                onSound(Sfx.THUD)
            }
        }
    }

    private fun spawn() {
        val word = source.word(minOf(7, 3 + wave))
        fun pick() = ix + w * 0.06f + random.nextFloat() * (w - 2 * ix - w * 0.12f)
        // Keep clear of meteors still near the top so their words never overlap.
        var x = pick()
        repeat(8) {
            if (meteors.none { it.y < h * 0.35f && kotlin.math.abs(it.x - x) < w * 0.14f }) return@repeat
            x = pick()
        }
        meteors += Meteor(x, -meteorR, word, h * (0.045f + 0.008f * wave) * (0.9f + random.nextFloat() * 0.2f))
    }

    override fun onChar(c: Char) {
        if (isOver) return
        var m = target
        if (m == null) {
            m = meteors.filter { it.word[0] == c }.maxByOrNull { it.y }
            if (m == null) {
                stats.miss(null)
                onSound(Sfx.THUD)
                return
            }
            target = m
        }
        val want = m.word[m.typed]
        if (c != want) {
            stats.miss(want)
            onSound(Sfx.THUD)
            return
        }
        stats.hit(want)
        m.typed++
        laserT = 0.12f
        if (m.typed == m.word.length) {
            meteors.remove(m)
            target = null
            score += m.word.length * 10 * wave
            booms += Boom(m.x, m.y)
            onSound(Sfx.POP)
        } else {
            onSound(Sfx.LASER)
        }
    }

    override fun draw(d: DrawScope, text: GameText) = with(d) {
        drawRect(Color(0xFF080B18))
        for (i in 0 until stars.size / 3) {
            val a = 0.3f + 0.3f * sin(t * 2f + i)
            drawCircle(Color.White.copy(alpha = a), 1.5f + stars[i * 3 + 2] * 2f, Offset(stars[i * 3] * w, stars[i * 3 + 1] * h * 0.8f))
        }
        val r = meteorR
        // Base and shields.
        val baseCx = w / 2f
        drawCircle(Sky.copy(alpha = 0.25f), h * 0.12f, Offset(baseCx, baseY + h * 0.08f))
        drawCircle(Sky, h * 0.07f, Offset(baseCx, baseY + h * 0.08f))
        for (i in 0 until MAX_SHIELDS) {
            val bw = w * 0.08f
            val bx = baseCx - bw * 1.6f + i * bw * 1.1f
            drawRoundRect(if (i < shields) Mint else Surface2, Offset(bx, baseY + h * 0.005f), Size(bw, h * 0.02f), CornerRadius(h * 0.01f))
        }
        // Laser to the locked target.
        target?.let { tg ->
            if (laserT > 0f) drawLine(Mint.copy(alpha = laserT / 0.12f), Offset(baseCx, baseY), Offset(tg.x, tg.y), 6f)
        }
        val wordSize = h * 0.06f
        for (m in meteors) {
            // Fiery tail above the falling rock.
            for (k in 3 downTo 1) {
                drawCircle(
                    (if (k == 1) Sunshine else Coral).copy(alpha = 0.5f / k),
                    r * (1f - 0.22f * k),
                    Offset(m.x, m.y - r * 0.85f * k),
                )
            }
            drawCircle(Color(0xFF8B5E3C), r, Offset(m.x, m.y))
            drawCircle(Color(0xFF6B4528), r * 0.28f, Offset(m.x - r * 0.3f, m.y - r * 0.2f))
            drawCircle(Color(0xFF6B4528), r * 0.18f, Offset(m.x + r * 0.35f, m.y + r * 0.3f))
            if (m === target) drawCircle(Mint, r * 1.35f, Offset(m.x, m.y), style = Stroke(4f))
            // Word label: typed part green, rest white, on a dark pill for legibility.
            val total = text.width(this, m.word, wordSize, mono = true)
            val lx = m.x - total / 2f
            val ly = m.y + r * 1.9f
            drawRoundRect(Color.Black.copy(alpha = 0.6f), Offset(lx - 10f, ly - wordSize * 0.7f), Size(total + 20f, wordSize * 1.4f), CornerRadius(wordSize * 0.4f))
            val done = m.word.substring(0, m.typed)
            val rest = m.word.substring(m.typed)
            val doneW = if (done.isEmpty()) 0f else text.width(this, done, wordSize, mono = true)
            if (done.isNotEmpty()) text.draw(this, done, wordSize, Mint, lx, ly, alignX = 0f, mono = true)
            text.draw(this, rest, wordSize, Color.White, lx + doneW, ly, alignX = 0f, mono = true)
        }
        for (b in booms) {
            val p = b.t / 0.45f
            drawCircle(Sunshine.copy(alpha = 1f - p), r * (0.6f + p * 2f), Offset(b.x, b.y))
            drawCircle(Coral.copy(alpha = (1f - p) * 0.8f), r * (0.3f + p * 1.4f), Offset(b.x, b.y))
        }
        val hud = h * 0.055f
        text.draw(this, "Score $score", hud, Color.White, ix, iy + hud, alignX = 0f)
        text.draw(this, "Wave $wave", hud, Sunshine, w - ix, iy + hud, alignX = 1f)
        if (bannerT > 0f) text.draw(this, "Wave $wave", h * 0.11f, Sunshine.copy(alpha = (bannerT / 2f).coerceIn(0f, 1f)), w / 2f, h * 0.4f)
    }

    companion object {
        const val ID = "meteor"
        const val MAX_SHIELDS = 3
        fun waveSize(wave: Int) = 3 + wave * 2
    }
}
