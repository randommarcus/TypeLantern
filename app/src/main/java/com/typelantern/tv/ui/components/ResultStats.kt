package com.typelantern.tv.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.typelantern.tv.typing.TypingMetrics
import com.typelantern.tv.ui.theme.Coral
import com.typelantern.tv.ui.theme.Mint
import com.typelantern.tv.ui.theme.Pink
import com.typelantern.tv.ui.theme.Sky
import com.typelantern.tv.ui.theme.Sunshine
import com.typelantern.tv.ui.theme.Violet

@Composable
fun ResultStats(m: TypingMetrics, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        val mod = Modifier.weight(1f)
        // Short labels so they fit six tiles across: WPM = net words per minute, Raw = gross WPM, KPM = keys per minute.
        StatTile("%.0f".format(m.netWpm), "WPM", Sky, mod)
        StatTile("%.0f%%".format(m.accuracy), "Right", Mint, mod)
        StatTile("%.0f".format(m.grossWpm), "Raw", Violet, mod)
        StatTile("%.0f".format(m.kpm), "KPM", Pink, mod)
        // Consistency needs a few correct keystrokes to mean anything.
        StatTile(if (m.typed - m.errors >= 3) "%.0f%%".format(m.consistency) else "-", "Steady", Sunshine, mod)
        StatTile("${m.errors}", "Oops", Coral, mod)
    }
}

/** Coloured number tile used on result screens and the progress dashboard. */
@Composable
fun StatTile(value: String, label: String, accent: Color, modifier: Modifier = Modifier) {
    Column(
        modifier
            .background(accent.tinted(0.62f), RoundedCornerShape(18.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, style = MaterialTheme.typography.headlineMedium, color = Color.White, maxLines = 1)
        Text(label, style = MaterialTheme.typography.bodyMedium, color = accent, maxLines = 1)
    }
}

/**
 * Shared result screen: mascot (cheering when [celebrate], with a confetti burst), headline, optional stars,
 * message, the stat tiles, [extra] content and the [buttons] row.
 */
@Composable
fun ResultLayout(
    title: String,
    m: TypingMetrics,
    celebrate: Boolean,
    stars: Int? = null,
    message: String? = null,
    extra: @Composable () -> Unit = {},
    buttons: @Composable RowScope.() -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(28.dp)) {
            Mascot(Modifier.size(170.dp), mood = if (celebrate) Mood.CHEER else Mood.THINK)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    Text(title, style = MaterialTheme.typography.headlineLarge, color = Color.White)
                    if (stars != null) StarRow(stars, Modifier.width(150.dp).height(48.dp))
                }
                if (message != null) {
                    Text(message, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                ResultStats(m)
                extra()
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), content = buttons)
            }
        }
        if (celebrate) Confetti()
    }
}
