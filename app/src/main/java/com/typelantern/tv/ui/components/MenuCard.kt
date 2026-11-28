package com.typelantern.tv.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.typelantern.tv.ui.theme.Glow
import com.typelantern.tv.ui.theme.Background
import com.typelantern.tv.ui.theme.OnSurfaceMuted
import com.typelantern.tv.ui.theme.Surface2

private val CardShape = RoundedCornerShape(24.dp)

/** Accent tinted towards the background: colourful, but dark enough for white text. */
fun Color.tinted(amount: Float = 0.58f): Color = lerp(this, Background, amount)

/**
 * Big, colourful, D-pad focusable card: accent-tinted gradient with a glow behind an illustration.
 * Focus = scale up + white border. [locked] greys it out and shows a padlock; [progress] (0..1) adds a bar.
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun MenuCard(
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    titleStyle: TextStyle? = null,
    art: Art? = null,
    locked: Boolean = false,
    progress: Float? = null,
    /** Tall cards (narrow columns): picture on top, text underneath. */
    vertical: Boolean = false,
) {
    // Locked cards keep their colour (dimmer) so a locked journey still looks inviting.
    val base = accent
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = ClickableSurfaceDefaults.shape(CardShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = base.tinted(if (locked) 0.8f else 0.62f),
            contentColor = Color.White,
            focusedContainerColor = base.tinted(if (locked) 0.66f else 0.42f),
            focusedContentColor = Color.White,
            pressedContainerColor = base.tinted(0.3f),
            pressedContentColor = Color.White,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.06f),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(2.dp, base.copy(alpha = 0.45f)), shape = CardShape),
            focusedBorder = Border(BorderStroke(4.dp, Glow), shape = CardShape),
        ),
    ) {
        // Plain Box (no BoxWithConstraints): sub-composition per card is measurable on the slowest TVs.
        Box(Modifier.fillMaxSize().cardGlow(if (locked) base.copy(alpha = 0.4f) else base)) {
            val shown = art ?: if (locked) Art.LOCK else null
            val tall = vertical
            val text = @Composable { CardText(title, subtitle, titleStyle, locked, progress, accent) }
            if (tall) {
                // Tall card: picture on top, text underneath.
                Column(Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (shown != null) {
                        CardArt(shown, locked, Modifier.fillMaxHeight(0.36f).aspectRatio(1f).align(Alignment.CenterHorizontally))
                    }
                    Box(Modifier.weight(1f), contentAlignment = Alignment.BottomStart) { text() }
                }
            } else {
                Row(
                    Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(Modifier.weight(1f)) { text() }
                    if (shown != null) CardArt(shown, locked, Modifier.fillMaxHeight(0.62f).aspectRatio(1f))
                }
            }
        }
    }
}

@Composable
private fun CardText(title: String, subtitle: String, titleStyle: TextStyle?, locked: Boolean, progress: Float?, accent: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = titleStyle ?: MaterialTheme.typography.headlineMedium,
            color = if (locked) OnSurfaceMuted else Color.White,
        )
        val subColor = Color.White.copy(alpha = if (locked) 0.6f else 0.85f)
        if (progress != null) {
            // Bar and a short label ("3 / 9") share one line, so two-line titles still fit.
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ProgressBar(progress, if (locked) OnSurfaceMuted else accent, Modifier.weight(1f))
                Text(subtitle, maxLines = 1, style = MaterialTheme.typography.bodyMedium, color = subColor)
            }
        } else {
            Text(text = subtitle, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium, color = subColor)
        }
    }
}

@Composable
private fun CardArt(art: Art, locked: Boolean, modifier: Modifier) {
    Box(modifier) {
        ArtIcon(art, Modifier.fillMaxSize().graphicsLayer { if (locked) alpha = 0.45f })
        if (locked && art != Art.LOCK) ArtIcon(Art.LOCK, Modifier.fillMaxSize(0.55f).align(Alignment.BottomEnd))
    }
}

/** Soft radial glow in the top-right corner (behind the illustration). Cached per size. */
private fun Modifier.cardGlow(accent: Color): Modifier = drawWithCache {
    val center = Offset(size.width * 0.86f, size.height * 0.3f)
    val radius = size.height * 0.95f
    val brush = Brush.radialGradient(listOf(accent.copy(alpha = 0.55f), Color.Transparent), center, radius)
    onDrawBehind { drawCircle(brush, radius, center) }
}

/** Non-focusable pill with a small illustration, e.g. "3 day streak". */
@Composable
fun InfoPill(art: Art, text: String, color: Color, modifier: Modifier = Modifier) {
    Row(
        modifier
            .background(color.tinted(0.68f), RoundedCornerShape(50))
            .padding(start = 8.dp, end = 18.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ArtIcon(art, Modifier.height(34.dp).aspectRatio(1f))
        Text(text, style = MaterialTheme.typography.labelLarge, color = Color.White, maxLines = 1)
    }
}

@Composable
fun ProgressBar(fraction: Float, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(10.dp)
            .background(Color.White.copy(alpha = 0.18f), RoundedCornerShape(5.dp)),
    ) {
        if (fraction > 0f) {
            Box(
                Modifier
                    .fillMaxWidth(fraction.coerceIn(0.04f, 1f))
                    .height(10.dp)
                    .background(color, RoundedCornerShape(5.dp)),
            )
        }
    }
}
