package com.typelantern.tv.analytics

import com.typelantern.tv.curriculum.DrillGenerator
import com.typelantern.tv.typing.UsQwertyLayout
import java.io.File
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AnalyticsTest {
    @Test
    fun streaks() {
        assertEquals(Streak(0, 0), Streaks.compute(emptyList(), 100))
        assertEquals(Streak(3, 3), Streaks.compute(listOf(100, 99, 98, 98), 100))
        // Practised yesterday but not yet today: streak still alive.
        assertEquals(Streak(2, 2), Streaks.compute(listOf(99, 98), 100))
        // Gap: current streak broken, best kept.
        assertEquals(Streak(0, 4), Streaks.compute(listOf(90, 89, 88, 87, 80), 100))
        assertEquals(Streak(1, 3), Streaks.compute(listOf(100, 95, 94, 93), 100))
    }

    @Test
    fun milestones() {
        assertNull(Milestones.earned(9.9))
        assertEquals("Bronze Keys", Milestones.earned(10.0)!!.title)
        assertEquals("Gold Keys", Milestones.earned(35.0)!!.title)
        assertEquals("Rocket Typist", Milestones.next(35.0)!!.title)
        assertNull(Milestones.next(99.0))
    }

    @Test
    fun testTextIsLongEnoughFitsLinesAndIsTypable() {
        val passages = TestText.passages(File("src/main/assets/curriculum/passages.txt").readText())
        assertTrue(passages.size >= 10)
        val lines = TestText.build(passages, 5, Random(7))
        assertTrue(lines.sumOf { it.length + 1 } >= 5 * TestText.CHARS_PER_MINUTE)
        for (line in lines) {
            assertTrue("too long: $line", line.length <= DrillGenerator.MAX_LEN)
            line.forEach { assertNotNull("'$it' not typable", UsQwertyLayout.locate(it)) }
        }
    }
}
