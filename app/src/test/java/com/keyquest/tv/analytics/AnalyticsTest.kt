package com.keyquest.tv.analytics

import com.keyquest.tv.curriculum.DrillGenerator
import com.keyquest.tv.typing.UsQwertyLayout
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
    fun qrPayloadIsReadableText() {
        val p = qrPayload(DiplomaData("Mia", Milestones.all[1], 24.4, 96.2, 18, Streak(3, 5), "29 Nov 2026"))
        assertTrue(p.startsWith("KeyQuest Certificate"))
        assertTrue(p.contains("Name: Mia"))
        assertTrue(p.contains("Silver Keys"))
        assertTrue(p.contains("24 WPM, 96% accuracy"))
    }

    @Test
    fun qrPayloadRoundTripsThroughAQrCode() {
        val text = qrPayload(DiplomaData("Mia", Milestones.all[2], 31.0, 97.0, 40, Streak(6, 9), "29 Nov 2026"))
        // Same settings as ui/components/QrCode.
        val hints = mapOf(
            com.google.zxing.EncodeHintType.MARGIN to 1,
            com.google.zxing.EncodeHintType.ERROR_CORRECTION to com.google.zxing.qrcode.decoder.ErrorCorrectionLevel.M,
            com.google.zxing.EncodeHintType.CHARACTER_SET to "UTF-8",
        )
        val m = com.google.zxing.qrcode.QRCodeWriter().encode(text, com.google.zxing.BarcodeFormat.QR_CODE, 0, 0, hints)
        val scale = 4
        val size = m.width * scale
        val pixels = IntArray(size * size) { i -> if (m.get((i % size) / scale, (i / size) / scale)) 0xFF000000.toInt() else -1 }
        val bitmap = com.google.zxing.BinaryBitmap(
            com.google.zxing.common.HybridBinarizer(com.google.zxing.RGBLuminanceSource(size, size, pixels)),
        )
        assertEquals(text, com.google.zxing.qrcode.QRCodeReader().decode(bitmap).text)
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
