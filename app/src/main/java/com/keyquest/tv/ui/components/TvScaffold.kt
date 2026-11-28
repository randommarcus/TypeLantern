package com.keyquest.tv.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.keyquest.tv.ui.theme.TvDimens

/**
 * Standard screen frame: overscan-safe padding, title block, optional banner slot, content area.
 * Every screen should be built on this so the safe zones are enforced in one place.
 */
@Composable
fun TvScaffold(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    banner: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = TvDimens.SafeHorizontal, vertical = TvDimens.SafeVertical),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = title, style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
            if (subtitle != null) {
                Text(text = subtitle, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (banner != null) banner()
        Box(modifier = Modifier.weight(1f).fillMaxSize()) { content() }
    }
}
