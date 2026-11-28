package com.typelantern.tv.typing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TypingEngineTest {
    @Test
    fun correctKeysAdvanceAndComplete() {
        val e = TypingEngine("ab")
        assertEquals(KeyResult.CORRECT, e.onChar('a', 1000))
        assertEquals(KeyResult.COMPLETE, e.onChar('b', 1200))
        assertTrue(e.isComplete)
        assertEquals(KeyResult.IGNORED, e.onChar('c', 1300))
    }

    @Test
    fun wrongKeyCountsAgainstExpectedAndDoesNotAdvance() {
        val e = TypingEngine("ab")
        assertEquals(KeyResult.WRONG, e.onChar('x', 0))
        assertEquals(0, e.position)
        assertEquals(1, e.errors)
        val a = e.keyDeltas().single { it.code == 'a'.code }
        assertEquals(1, a.attempts)
        assertEquals(1, a.errors)
    }

    @Test
    fun metricsForSteadyTyping() {
        // 60 chars in 60s after the first key => ~12 WPM gross, no errors.
        val target = "a".repeat(61)
        val e = TypingEngine(target)
        for (i in 0 until 61) e.onChar('a', i * 1000L)
        val m = e.metrics(60_000)
        assertEquals(60_000L, m.elapsedMs)
        assertEquals(12.2, m.grossWpm, 0.1)
        assertEquals(m.grossWpm, m.netWpm, 0.001)
        assertEquals(100.0, m.accuracy, 0.001)
        assertEquals(100.0, m.consistency, 0.001)
    }

    @Test
    fun errorsReduceNetWpmAndAccuracy() {
        val e = TypingEngine("aaaa")
        e.onChar('a', 0); e.onChar('x', 500); e.onChar('a', 1000); e.onChar('a', 1500); e.onChar('a', 2000)
        val m = e.metrics(2000)
        assertEquals(1, m.errors)
        assertTrue(m.netWpm < m.grossWpm)
        assertEquals(80.0, m.accuracy, 0.001)
    }

    @Test
    fun recordsKeyAndBigramLatency() {
        val e = TypingEngine("abc")
        e.onChar('a', 0); e.onChar('b', 300); e.onChar('c', 800)
        val b = e.keyDeltas().single { it.code == 'b'.code }
        assertEquals(300L, b.latencySumMs)
        val bigram = e.bigramDeltas().single { it.pair == ('b'.code * 128 + 'c'.code) }
        assertEquals(500L, bigram.latencySumMs)
    }

    @Test
    fun longPausesAreCapped() {
        val e = TypingEngine("ab")
        e.onChar('a', 0); e.onChar('b', 60_000)
        assertEquals(TypingEngine.MAX_LATENCY_MS, e.keyDeltas().single { it.code == 'b'.code }.latencySumMs)
    }
}

class UsQwertyLayoutTest {
    private val l = UsQwertyLayout

    @Test
    fun homeRowFingers() {
        val expected = mapOf(
            'a' to Finger.LeftPinky, 's' to Finger.LeftRing, 'd' to Finger.LeftMiddle, 'f' to Finger.LeftIndex,
            'j' to Finger.RightIndex, 'k' to Finger.RightMiddle, 'l' to Finger.RightRing, ';' to Finger.RightPinky,
        )
        for ((c, f) in expected) assertEquals("$c", f, l.keys[l.locate(c)!!.keyId].finger)
    }

    @Test
    fun capitalsHoldShiftWithOppositeHand() {
        val t = l.locate('F')!! // left index => right shift
        assertEquals(l.keys[l.locate('f')!!.keyId].id, t.keyId)
        assertEquals(Finger.RightPinky, l.keys[t.shiftKeyId].finger)
        assertEquals(Finger.LeftPinky, l.keys[l.locate('J')!!.shiftKeyId].finger)
        assertEquals(-1, l.locate('f')!!.shiftKeyId)
    }

    @Test
    fun coversPrintableAscii() {
        for (c in ' '..'~') assertNotNull("missing '$c'", l.locate(c))
        assertNull(l.locate('é'))
    }
}
