package com.keyquest.tv.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.keyquest.tv.ui.theme.Coral
import com.keyquest.tv.ui.theme.Mint
import com.keyquest.tv.ui.theme.OnBackground
import com.keyquest.tv.ui.theme.TypingMono
import com.keyquest.tv.ui.theme.Violet

val TYPING_LINE_HEIGHT = 68.dp

/**
 * Shows the line of the drill that contains the cursor, in monospace. [lines] are joined by single spaces
 * to form the engine target. [position] and [errorFlash] are read in the draw phase only, so keystrokes redraw
 * but do not recompose; only a line change recomposes.
 */
@Composable
fun TypingText(
    lines: List<String>,
    position: () -> Int,
    errorFlash: () -> Boolean,
    modifier: Modifier = Modifier,
) {
    val starts = remember(lines) {
        IntArray(lines.size).also { s ->
            var acc = 0
            lines.forEachIndexed { i, l -> s[i] = acc; acc += l.length + 1 }
        }
    }
    val lineIdx by remember(starts) {
        derivedStateOf {
            // Binary search: timed tests can have well over a thousand lines.
            val p = position()
            var lo = 0
            var hi = starts.lastIndex
            while (lo < hi) {
                val mid = (lo + hi + 1) ushr 1
                if (starts[mid] <= p) lo = mid else hi = mid - 1
            }
            lo
        }
    }
    val line = lines[lineIdx]
    val start = starts[lineIdx]
    val measurer = rememberTextMeasurer()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(TYPING_LINE_HEIGHT)
            .drawWithCache {
                val glyphs = line.map { measurer.measure(it.toString(), TypingMono) }
                val ref = measurer.measure("M", TypingMono)
                val adv = ref.size.width.toFloat()
                val lineH = ref.size.height.toFloat()
                val left = (size.width - adv * line.length) / 2f
                val top = (size.height - lineH) / 2f
                onDrawBehind {
                    val cur = position() - start
                    drawRoundRect(
                        color = if (errorFlash()) Coral.copy(alpha = 0.6f) else Violet.copy(alpha = 0.45f),
                        topLeft = Offset(left + cur * adv - 4f, top - 4f),
                        size = Size(adv + 8f, lineH + 8f),
                        cornerRadius = CornerRadius(12f),
                    )
                    for (i in glyphs.indices) {
                        drawText(glyphs[i], color = if (i < cur) Mint else OnBackground, topLeft = Offset(left + i * adv, top))
                    }
                }
            },
    )
}
