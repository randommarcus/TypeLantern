package com.typelantern.tv.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.typelantern.tv.ui.theme.Coral
import com.typelantern.tv.ui.theme.Sunshine

/** One-line pill for headers of typing screens, where vertical space goes to the keyboard and hands. */
@Composable
fun NoKeyboardChip(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .background(Sunshine.tinted(0.7f), RoundedCornerShape(50))
            .padding(horizontal = 14.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ArtIcon(Art.KEYBOARD, Modifier.size(32.dp))
        Text("Connect a keyboard", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

/** Shown on typing screens while Caps Lock is on (letters typed only in the wrong case are not counted as oops). */
@Composable
fun CapsLockChip(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .background(Coral.tinted(0.55f), RoundedCornerShape(50))
            .padding(horizontal = 14.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ArtIcon(Art.KEYBOARD, Modifier.size(32.dp))
        Text("Caps Lock is on", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

/**
 * Friendly, non-blocking hint shown when no physical keyboard is attached.
 * Deliberately not focusable so it never traps D-pad focus. [compact] is a one-line version.
 */
@Composable
fun KeyboardBanner(modifier: Modifier = Modifier, compact: Boolean = false, text: String? = null, art: Art = Art.KEYBOARD) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(Sunshine.tinted(0.72f), RoundedCornerShape(16.dp))
            .padding(horizontal = 18.dp, vertical = if (compact) 4.dp else 8.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ArtIcon(art, Modifier.size(if (compact) 36.dp else 48.dp))
        Text(
            text = text ?: if (compact) {
                "No keyboard found. Connect a USB or Bluetooth keyboard to type."
            } else {
                "No keyboard found. Connect a USB or Bluetooth keyboard to practise typing. You can still browse with your remote."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
