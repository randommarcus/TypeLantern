package com.keyquest.tv.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.keyquest.tv.ui.theme.Background
import com.keyquest.tv.ui.theme.Mint
import com.keyquest.tv.ui.theme.Violet

/** Square focusable key toggle used by the Custom Review picker. */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun KeyChip(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier.size(60.dp),
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(12.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (selected) Violet else MaterialTheme.colorScheme.surface,
            contentColor = if (selected) Background else MaterialTheme.colorScheme.onSurface,
            focusedContainerColor = if (selected) Violet else MaterialTheme.colorScheme.surfaceVariant,
            focusedContentColor = if (selected) Background else MaterialTheme.colorScheme.onSurface,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.12f),
        border = ClickableSurfaceDefaults.border(
            focusedBorder = Border(BorderStroke(3.dp, Mint), shape = RoundedCornerShape(12.dp)),
        ),
    ) {
        Box(Modifier.size(60.dp), contentAlignment = Alignment.Center) {
            Text(label, style = MaterialTheme.typography.titleLarge)
        }
    }
}
