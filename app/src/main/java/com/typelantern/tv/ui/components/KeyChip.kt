package com.typelantern.tv.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.typelantern.tv.ui.theme.Glow
import com.typelantern.tv.ui.theme.Background

/** Square focusable key toggle used by the Custom Review picker, coloured by the key's finger. */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun KeyChip(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = Color.White) {
    Surface(
        onClick = onClick,
        modifier = modifier.size(60.dp),
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(12.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (selected) color else color.tinted(0.7f),
            contentColor = if (selected) Background else Color.White,
            focusedContainerColor = if (selected) color else color.tinted(0.45f),
            focusedContentColor = if (selected) Background else Color.White,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.15f),
        border = ClickableSurfaceDefaults.border(
            focusedBorder = Border(BorderStroke(3.dp, Glow), shape = RoundedCornerShape(12.dp)),
        ),
    ) {
        Box(Modifier.size(60.dp), contentAlignment = Alignment.Center) {
            Text(label, style = MaterialTheme.typography.titleLarge)
        }
    }
}

/** A big, non-focusable keycap (coloured top, darker edge) for showing which keys a lesson teaches. */
@Composable
fun Keycap(label: String, color: Color, size: Dp = 72.dp, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(size)
            .background(color.tinted(0.35f), RoundedCornerShape(size * 0.2f))
            .padding(start = size * 0.06f, end = size * 0.06f, top = size * 0.04f, bottom = size * 0.12f)
            .background(color, RoundedCornerShape(size * 0.16f)),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = Background, fontSize = (size.value * 0.48f).sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}
