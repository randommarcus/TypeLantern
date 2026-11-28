package com.keyquest.tv.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.keyquest.tv.ui.theme.Sunshine

/** One-line pill for headers of typing screens, where vertical space goes to the keyboard and hands. */
@Composable
fun NoKeyboardChip(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(50))
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = "⌨", style = MaterialTheme.typography.titleLarge, color = Sunshine)
        Text("Connect a keyboard", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

/**
 * Friendly, non-blocking hint shown when no physical keyboard is attached.
 * Deliberately not focusable so it never traps D-pad focus. [compact] is a one-line version.
 */
@Composable
fun KeyboardBanner(modifier: Modifier = Modifier, compact: Boolean = false) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(14.dp))
            .padding(horizontal = 20.dp, vertical = if (compact) 8.dp else 12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = "⌨", style = MaterialTheme.typography.headlineMedium, color = Sunshine)
        Text(
            text = if (compact) {
                "No keyboard found. Connect a USB or Bluetooth keyboard to type."
            } else {
                "No keyboard found. Connect a USB or Bluetooth keyboard to practise typing. You can still browse with your remote."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
