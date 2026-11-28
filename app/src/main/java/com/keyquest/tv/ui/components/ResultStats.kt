package com.keyquest.tv.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.keyquest.tv.typing.TypingMetrics

@Composable
fun ResultStats(m: TypingMetrics) {
    Row(horizontalArrangement = Arrangement.spacedBy(40.dp)) {
        Stat("Net WPM", "%.0f".format(m.netWpm))
        Stat("Gross WPM", "%.0f".format(m.grossWpm))
        Stat("KPM", "%.0f".format(m.kpm))
        Stat("Accuracy", "%.0f%%".format(m.accuracy))
        // Consistency needs a few correct keystrokes to mean anything.
        Stat("Consistency", if (m.typed - m.errors >= 3) "%.0f%%".format(m.consistency) else "-")
        Stat("Errors", "${m.errors}")
    }
}

@Composable
private fun Stat(label: String, value: String) {
    Column {
        Text(value, style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
