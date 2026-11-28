package com.typelantern.tv.games

import com.typelantern.tv.audio.Sfx
import com.typelantern.tv.audio.Synth
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GamesTest {
    private val words = listOf("sad", "dad", "ask", "fall", "lad", "flask", "salad", "jak", "kids", "the", "zoo")
    private val homeRow = "asdfjkl".toSet()
    private fun source(seed: Int = 1) = WordSource(words, homeRow, Random(seed))

    private fun step(g: TypingGame, seconds: Float) {
        var t = 0f
        while (t < seconds && !g.isOver) { g.update(0.016f); t += 0.016f }
    }

    @Test
    fun wordSourceStaysInsideTheKnownLetters() {
        val s = source()
        repeat(200) {
            assertTrue(s.word(7).all { it in homeRow })
            assertTrue(s.letter() in homeRow)
        }
    }

    @Test
    fun skyPopPopsTypedLettersAndLosesLivesForEscapes() {
        val g = SkyPop(source(), Random(2))
        g.resize(1920f, 1080f, 96f, 54f)
        step(g, 0.5f)
        val c = g.visibleLetters().first()
        g.onChar(c)
        assertEquals(1, g.score)
        assertEquals(1, g.stats.hits)
        g.onChar('?') // nothing to pop
        assertEquals(1, g.stats.errors)
        step(g, 120f) // stop typing: balloons escape until game over
        assertTrue(g.isOver)
        assertEquals(0, g.lives)
    }

    @Test
    fun racerWinsWhenTypedFastAndLosesToThePaceCarWhenIdle() {
        val fast = WordRacer(source(), Random(3), paceWpm = 10)
        fast.resize(1920f, 1080f, 96f, 54f)
        fast.text.forEach { fast.onChar(it) }
        assertEquals(true, fast.won)
        assertTrue(fast.score > fast.text.length * 10)

        val idle = WordRacer(source(), Random(3), paceWpm = 30)
        idle.resize(1920f, 1080f, 96f, 54f)
        idle.onChar(idle.text[0]) // starts the pace car
        idle.onChar('#') // a mistake
        assertEquals(1, idle.stats.errors)
        step(idle, 600f)
        assertEquals(false, idle.won)
    }

    @Test
    fun meteorDefenseLocksOnAndDestroysTypedWords() {
        val g = MeteorDefense(source(), Random(4))
        g.resize(1920f, 1080f, 96f, 54f)
        step(g, 1.2f)
        val word = g.meteorWords().first()
        word.forEach { g.onChar(it) }
        assertTrue(g.score > 0)
        step(g, 600f) // idle: meteors hit the base
        assertTrue(g.isOver)
        assertEquals(0, g.shields)
    }

    @Test
    fun gameStatsMetrics() {
        val s = GameStats()
        repeat(9) { s.hit('a') }
        s.miss('s')
        val m = s.metrics(60_000)
        assertEquals(90.0, m.accuracy, 0.001)
        assertEquals(2.0, m.grossWpm, 0.001)
        assertEquals(1, s.keyDeltas().single { it.code == 's'.code }.errors)
    }

    @Test
    fun synthProducesShortNonSilentSounds() {
        for (s in Sfx.entries) {
            val pcm = Synth.render(s)
            assertTrue("$s length", pcm.size in 200..Synth.RATE)
            assertTrue("$s silent", pcm.any { kotlin.math.abs(it.toInt()) > 1000 })
        }
    }
}
