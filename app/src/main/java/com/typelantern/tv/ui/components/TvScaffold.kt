package com.typelantern.tv.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.typelantern.tv.ui.theme.TvDimens

/**
 * Standard screen frame: overscan-safe padding, title block (with an optional illustration), optional trailing
 * header slot and banner, content area. Every screen should be built on this so the safe zones are enforced in
 * one place. [compact] uses a smaller title and no subtitle, for screens that need the vertical space.
 * [header] replaces the title block entirely (Home uses it for the logo).
 */
@Composable
fun TvScaffold(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    compact: Boolean = false,
    art: Art? = null,
    trailing: (@Composable () -> Unit)? = null,
    banner: (@Composable () -> Unit)? = null,
    header: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = TvDimens.SafeHorizontal, vertical = TvDimens.SafeVertical),
        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (header != null) {
                header()
            } else {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    if (art != null) ArtIcon(art, Modifier.size(if (compact) 40.dp else 60.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = title,
                            style = if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                        )
                        if (subtitle != null && !compact) {
                            Text(text = subtitle, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            if (trailing != null) trailing()
        }
        if (banner != null) banner()
        Box(modifier = Modifier.weight(1f).fillMaxSize()) { content() }
    }
}
