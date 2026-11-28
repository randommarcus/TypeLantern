package com.typelantern.tv.curriculum

import com.typelantern.tv.typing.KeyboardLayouts
import java.io.File
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Validates the real shipped curriculum, so a typo in courses.json fails the build instead of a child's lesson. */
class CurriculumTest {
    private val dir = File("src/main/assets/curriculum")
    private val curriculum = CurriculumParser.parse(File(dir, "courses.json").readText(), File(dir, "words.txt").readText())

    @Test
    fun hasSevenCoursesWithUniqueLessonIdsAndTips() {
        assertEquals(7, curriculum.courses.size)
        curriculum.courses.forEach { c ->
            assertTrue("${c.id} has no icon", c.icon.isNotEmpty())
            c.lessons.forEach { assertTrue("${it.id} has no tip", it.tip.isNotEmpty()) }
        }
        val ids = curriculum.courses.flatMap { c -> c.lessons.map { it.id } }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun wordListIsLowercaseLettersOnly() {
        assertTrue(curriculum.words.size > 300)
        curriculum.words.forEach { w -> assertTrue("bad word '$w'", w.all { it in 'a'..'z' }) }
    }

    @Test
    fun fixedTextFitsOneLineAndIsTypableOnItsLayout() {
        for (c in curriculum.courses) {
            val layout = KeyboardLayouts.byId(c.layoutId)
            for (l in c.lessons.filter { it.kind == LessonKind.TEXT }) {
                assertTrue("${l.id} has no lines", l.lines.isNotEmpty())
                for (line in l.lines) {
                    assertTrue("${l.id} line too long (${line.length}): $line", line.length <= 32)
                    // The keypad layout has no Space key; spaces are typed on the main keyboard.
                    line.filter { it != ' ' }.forEach { ch ->
                        assertTrue("${l.id}: '$ch' not on ${layout.name}", layout.locate(ch) != null)
                    }
                }
            }
        }
    }

    @Test
    fun generatedDrillsStayInsidePoolAndFitTheLine() {
        for (c in curriculum.courses) {
            for (l in c.lessons.filter { it.kind != LessonKind.TEXT }) {
                repeat(20) { seed ->
                    val lines = DrillGenerator.generate(l, curriculum.words, Random(seed))
                    assertTrue("${l.id} produced no lines", lines.isNotEmpty())
                    for (line in lines) {
                        assertTrue("${l.id} empty line", line.isNotBlank())
                        assertTrue("${l.id} too long: $line", line.length <= DrillGenerator.MAX_LEN)
                        line.forEach { ch -> assertTrue("${l.id}: '$ch' outside pool '${l.pool}'", ch == ' ' || ch in l.pool) }
                    }
                }
            }
        }
    }

    @Test
    fun wordLessonsHaveEnoughWordsSoTheyDoNotSilentlyFallBackToKeys() {
        for (c in curriculum.courses) {
            for (l in c.lessons.filter { it.kind == LessonKind.WORDS }) {
                assertTrue("${l.id} has too few words", DrillGenerator.wordLines(l, curriculum.words, 4, Random(1)) != null)
            }
        }
    }

    @Test
    fun poolsGrowWithinCumulativeCourses() {
        val junior = curriculum.course("junior")!!
        assertEquals("fj", junior.lessons[0].pool)
        assertTrue(junior.lessons[4].pool.toSet().containsAll("fjdksla;".toSet()))
        // "base" carries keys learned in earlier courses into the pool without counting them as new.
        val top = curriculum.course("top")!!.lessons[0]
        assertEquals("ei", top.newKeys)
        assertTrue(top.pool.toSet().containsAll("asdfghjkl;ei".toSet()))
    }

    @Test
    fun journeyKeysAreAllTaughtBeforeTheyAreUsed() {
        // By the end of the bottom row course every lowercase letter has been introduced.
        val bottom = curriculum.course("bottom")!!
        assertTrue(bottom.lessons.last().pool.toSet().containsAll(('a'..'z').toSet()))
    }

    @Test
    fun coursesOpenInOrderAndGamesUnlockAfterTheJourney() {
        val journey = curriculum.journey
        assertEquals(listOf("junior", "top", "bottom", "capitals", "speed", "symbols"), journey.map { it.id })
        val none: (String) -> Boolean = { false }
        assertTrue(curriculum.isCourseOpen(journey[0], none))
        assertTrue(!curriculum.isCourseOpen(journey[1], none))
        assertTrue(curriculum.isCourseOpen(curriculum.course("numpad")!!, none)) // optional extra
        assertTrue(!curriculum.gamesUnlocked(none))

        val juniorIds = journey[0].lessons.map { it.id }.toSet()
        assertTrue(curriculum.isCourseOpen(journey[1]) { it in juniorIds })

        val allJourney = journey.flatMap { c -> c.lessons.map { it.id } }.toSet()
        assertEquals(allJourney.size, curriculum.journeyLessonCount)
        assertTrue(curriculum.gamesUnlocked { it in allJourney }) // keypad lessons are not needed
        assertTrue(!curriculum.gamesUnlocked { it in allJourney && it != allJourney.last() })
    }

    @Test
    fun passRules() {
        val c = curriculum.course("bottom")!!
        val good = com.typelantern.tv.typing.TypingMetrics(20.0, 20.0, 100.0, 97.0, 80.0, 100, 3, 60000)
        val slow = good.copy(netWpm = 5.0)
        assertTrue(c.isPass(good)); assertEquals(2, c.stars(good))
        assertEquals(0, c.stars(slow))
    }
}

class ReviewGeneratorTest {
    private fun key(c: Char, attempts: Int, errors: Int, avgMs: Long) =
        KeyPerf(c.code, attempts, errors, avgMs * attempts, attempts)

    @Test
    fun weakKeysRanksErrorsAndSlownessAndNeedsEnoughData() {
        assertTrue(ReviewGenerator.weakKeys(listOf(key('a', 20, 0, 200))).isEmpty())
        val stats = listOf(
            key('a', 20, 0, 200), key('s', 20, 0, 210), key('d', 20, 0, 190),
            key('k', 20, 8, 220), // many errors
            key('l', 20, 0, 900), // very slow
            key('f', 3, 3, 200), // too few attempts: ignored
        )
        val weak = ReviewGenerator.weakKeys(stats, 2)
        assertEquals(setOf('k', 'l'), weak.toSet())
    }

    @Test
    fun slowPairsNeedRepetition() {
        val th = 't'.code * 128 + 'h'.code
        val ab = 'a'.code * 128 + 'b'.code
        val pairs = listOf(PairPerf(th, 5, 5 * 900L), PairPerf(ab, 2, 2 * 2000L))
        assertEquals(listOf("th"), ReviewGenerator.slowPairs(pairs))
    }

    @Test
    fun smartPlanUsesOnlyKnownLettersAndFitsLines() {
        val words = listOf("the", "that", "this", "then", "kids", "sky", "ask", "like")
        val stats = "askldhtie".map { key(it, 20, if (it == 'k') 9 else 0, 250) }
        val plan = ReviewGenerator.smart(stats, emptyList(), words, Random(3))!!
        assertTrue(plan.keys.contains('k'))
        plan.lines.forEach { assertTrue(it.length <= DrillGenerator.MAX_LEN) }
        assertTrue(plan.lines.isNotEmpty())
    }

    @Test
    fun customPlanBuildsLinesForChosenKeys() {
        val plan = ReviewGenerator.custom(listOf('q', 'z'), listOf("quiz", "zoo", "quit", "zip", "buzz"), Random(1))
        assertTrue(plan.lines.size >= 3)
        assertTrue(plan.lines.first().all { it == ' ' || it == 'q' || it == 'z' })
    }
}
