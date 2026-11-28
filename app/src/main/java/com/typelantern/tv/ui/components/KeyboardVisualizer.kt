package com.typelantern.tv.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import com.typelantern.tv.typing.Finger
import com.typelantern.tv.typing.KeySpec
import com.typelantern.tv.typing.KeyTarget
import com.typelantern.tv.typing.KeyboardLayout
import com.typelantern.tv.ui.theme.Background
import com.typelantern.tv.ui.theme.FingerColors
import com.typelantern.tv.ui.theme.OnBackground

fun Finger.color(): Color = when (this) {
    Finger.LeftPinky -> FingerColors.LeftPinky
    Finger.LeftRing -> FingerColors.LeftRing
    Finger.LeftMiddle -> FingerColors.LeftMiddle
    Finger.LeftIndex -> FingerColors.LeftIndex
    Finger.RightIndex -> FingerColors.RightIndex
    Finger.RightMiddle -> FingerColors.RightMiddle
    Finger.RightRing -> FingerColors.RightRing
    Finger.RightPinky -> FingerColors.RightPinky
    Finger.Thumb -> FingerColors.Thumbs
}

private class KeyCell(
    val id: Int,
    val topLeft: Offset,
    val size: Size,
    val color: Color,
    /** Unlit face and keycap edge: opaque tints (cheaper than alpha blending, and less muddy). */
    val dim: Color,
    val edge: Color,
    val label: TextLayoutResult,
    val labelPos: Offset,
    val bump: Boolean,
)

/**
 * Vector keyboard drawn on a Canvas. Geometry and text are laid out once per size ([drawWithCache]);
 * [highlight] is read only in the draw phase, so changing the target key redraws without recomposing.
 */
@Composable
fun KeyboardVisualizer(
    layout: KeyboardLayout,
    highlight: () -> KeyTarget?,
    modifier: Modifier = Modifier,
    /** Heatmap mode: a solid fill per key instead of the finger zones (e.g. accuracy colours). */
    heat: ((KeySpec) -> Color)? = null,
) {
    val measurer = rememberTextMeasurer()
    Box(
        modifier = modifier
            .aspectRatio(layout.unitsWide / layout.rows.size)
            .graphicsLayer() // own layer: a key change re-records only the keyboard
            .drawWithCache {
                val u = size.width / layout.unitsWide
                val gap = u * 0.06f
                val corner = CornerRadius(u * 0.14f)
                val edgeH = u * 0.05f
                val big = TextStyle(fontSize = (u * 0.42f).toSp(), fontWeight = FontWeight.Bold)
                val small = TextStyle(fontSize = (u * 0.24f).toSp(), fontWeight = FontWeight.Bold)
                val cells = ArrayList<KeyCell>(layout.keys.size)
                layout.rows.forEachIndexed { r, row ->
                    var x = row.offset
                    for (k in row.keys) {
                        val tl = Offset(x * u + gap, r * u + gap)
                        val sz = Size(k.width * u - 2 * gap, u - 2 * gap)
                        val lr = measurer.measure(k.label, if (k.label.length > 1) small else big)
                        val pos = Offset(
                            tl.x + (sz.width - lr.size.width) / 2f,
                            tl.y + (sz.height - lr.size.height) / 2f,
                        )
                        val col = heat?.invoke(k) ?: k.finger.color()
                        cells += KeyCell(k.id, tl, sz, col, col.tinted(0.52f), col.tinted(0.75f), lr, pos, k.homeBump)
                        x += k.width
                    }
                }
                onDrawBehind {
                    val hl = highlight()
                    for (c in cells) {
                        val target = hl != null && (c.id == hl.keyId || c.id == hl.shiftKeyId)
                        val solid = target || heat != null
                        // Keycap edge peeking out below the face (only the lower half, to keep overdraw low).
                        drawRoundRect(
                            color = if (solid) c.color.tinted(0.35f) else c.edge,
                            topLeft = Offset(c.topLeft.x, c.topLeft.y + c.size.height * 0.5f + edgeH),
                            size = Size(c.size.width, c.size.height * 0.5f), cornerRadius = corner,
                        )
                        drawRoundRect(
                            color = if (solid) c.color else c.dim,
                            topLeft = c.topLeft, size = c.size, cornerRadius = corner,
                        )
                        if (target) {
                            drawRoundRect(
                                color = Color.White, topLeft = c.topLeft, size = c.size,
                                cornerRadius = corner, style = Stroke(u * 0.07f),
                            )
                        }
                        if (c.bump) {
                            drawRoundRect(
                                color = (if (target) Background else OnBackground).copy(alpha = 0.7f),
                                topLeft = Offset(c.topLeft.x + c.size.width * 0.3f, c.topLeft.y + c.size.height * 0.84f),
                                size = Size(c.size.width * 0.4f, c.size.height * 0.05f),
                                cornerRadius = CornerRadius(u * 0.03f),
                            )
                        }
                        drawText(c.label, color = if (solid) Background else OnBackground, topLeft = c.labelPos)
                    }
                }
            },
    )
}
