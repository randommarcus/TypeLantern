package com.keyquest.tv.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.keyquest.tv.ui.theme.OnSurfaceMuted
import kotlin.math.ceil

/** Small trend chart (oldest -> newest). Geometry is cached per size; the data is static while shown. */
@Composable
fun LineChart(
    title: String,
    values: List<Float>,
    color: Color,
    modifier: Modifier = Modifier,
    fixedMax: Float? = null,
    suffix: String = "",
) {
    val measurer = rememberTextMeasurer()
    Column(
        modifier.background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
            values.lastOrNull()?.let {
                Text("Last: %.0f%s".format(it, suffix), style = MaterialTheme.typography.labelLarge, color = color)
            }
        }
        if (values.size < 2) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    "Play a few sessions to see your trend",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            return@Column
        }
        Box(
            Modifier.fillMaxSize().drawWithCache {
                val top = fixedMax ?: (ceil((values.max() * 1.15f) / 10f) * 10f).coerceAtLeast(10f)
                val labelStyle = TextStyle(fontSize = 12.sp)
                val labels = listOf(top, top / 2, 0f).map { measurer.measure("%.0f".format(it), labelStyle) }
                val left = labels.maxOf { it.size.width } + 8f
                val w = size.width - left
                val h = size.height
                val step = w / (values.size - 1)
                val pts = values.mapIndexed { i, v -> Offset(left + i * step, h - (v / top).coerceIn(0f, 1f) * h) }
                val path = Path().apply { pts.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) } }
                onDrawBehind {
                    labels.forEachIndexed { i, l ->
                        val y = h * i / 2f
                        drawLine(OnSurfaceMuted.copy(alpha = 0.18f), Offset(left, y), Offset(size.width, y), 1.5f)
                        drawText(l, OnSurfaceMuted, Offset(0f, (y - l.size.height / 2f).coerceIn(0f, h - l.size.height)))
                    }
                    drawPath(path, color, style = Stroke(4f, cap = StrokeCap.Round))
                    pts.forEach { drawCircle(color, 5f, it) }
                }
            },
        )
    }
}

/** QR code drawn as vector squares (no bitmap). [text] is encoded once per value. */
@Composable
fun QrCode(text: String, modifier: Modifier = Modifier) {
    val matrix = remember(text) {
        QRCodeWriter().encode(
            text, BarcodeFormat.QR_CODE, 0, 0,
            mapOf(
                EncodeHintType.MARGIN to 1,
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
                EncodeHintType.CHARACTER_SET to "UTF-8",
            ),
        )
    }
    Box(
        modifier
            .aspectRatio(1f)
            .background(Color.White, RoundedCornerShape(12.dp))
            .padding(10.dp)
            .drawWithCache {
                val n = matrix.width
                val cell = size.minDimension / n
                val path = Path()
                for (y in 0 until n) for (x in 0 until n) {
                    if (matrix.get(x, y)) path.addRect(Rect(x * cell, y * cell, (x + 1) * cell, (y + 1) * cell))
                }
                onDrawBehind { drawPath(path, Color.Black) }
            },
    )
}
