package com.typelantern.tv.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.typelantern.tv.ui.components.LanternButton
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.typelantern.tv.analytics.Streak
import com.typelantern.tv.analytics.daysText
import com.typelantern.tv.curriculum.KeyPerf
import com.typelantern.tv.data.SessionEntity
import com.typelantern.tv.data.Totals
import com.typelantern.tv.rememberContainer
import com.typelantern.tv.typing.KeySpec
import com.typelantern.tv.typing.UsQwertyLayout
import com.typelantern.tv.ui.components.Art
import com.typelantern.tv.ui.components.ArtIcon
import com.typelantern.tv.ui.components.KeyboardVisualizer
import com.typelantern.tv.ui.components.tinted
import com.typelantern.tv.ui.components.LineChart
import com.typelantern.tv.ui.components.TvScaffold
import com.typelantern.tv.ui.theme.Coral
import com.typelantern.tv.ui.theme.Mint
import com.typelantern.tv.ui.theme.Pink
import com.typelantern.tv.ui.theme.Sky
import com.typelantern.tv.ui.theme.Sunshine
import com.typelantern.tv.ui.theme.Surface2
import com.typelantern.tv.ui.theme.Violet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private class Dashboard(
    val recent: List<SessionEntity>,
    val keys: List<KeyPerf>,
    val streak: Streak,
    val totals: Totals,
    val bestTest: SessionEntity?,
)

private const val HEAT_MIN_ATTEMPTS = 5

/** Heatmap colour for a key: combines the stats of both characters it types (e.g. 'a' and 'A'). */
private fun heatColor(stats: Map<Int, KeyPerf>, k: KeySpec): Color {
    val codes = listOfNotNull(k.base, k.shifted).map { it.code }
    val attempts = codes.sumOf { stats[it]?.attempts ?: 0 }
    if (attempts < HEAT_MIN_ATTEMPTS) return Surface2
    val accuracy = 1.0 - codes.sumOf { stats[it]?.errors ?: 0 }.toDouble() / attempts
    return when {
        accuracy >= 0.95 -> Mint
        accuracy >= 0.85 -> Sunshine
        else -> Coral
    }
}

@Composable
fun ProgressScreen(onCertificate: () -> Unit) {
    val container = rememberContainer()
    val profile by container.profiles.active.collectAsStateWithLifecycle()
    val dash by produceState<Dashboard?>(null, profile?.id) {
        val p = profile ?: return@produceState
        value = withContext(Dispatchers.IO) {
            val s = container.stats
            Dashboard(s.recent(p.id, 20).reversed(), s.keyPerf(p.id), s.streak(p.id), s.totals(p.id), s.bestTest(p.id))
        }
    }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    TvScaffold(
        title = "Progress" + (profile?.let { " • ${it.name}" } ?: ""),
        compact = true,
        art = Art.PROGRESS,
        trailing = { LanternButton(onClick = onCertificate, modifier = Modifier.focusRequester(focus)) { Text("My certificate") } },
    ) {
        val d = dash ?: return@TvScaffold
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(Modifier.fillMaxWidth().height(84.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                val mod = Modifier.weight(1f).fillMaxSize()
                StatTile(daysText(d.streak.current), "Streak", Coral, Art.FLAME, mod)
                StatTile(daysText(d.streak.best), "Best streak", Sunshine, Art.STAR, mod)
                StatTile(d.bestTest?.let { "%.0f WPM".format(it.netWpm) } ?: "-", "Best test", Mint, Art.TROPHY, mod)
                StatTile("${d.totals.totalMs / 60_000} min", "Practice", Sky, Art.TESTS, mod)
                StatTile("${d.totals.sessions}", "Sessions", Pink, Art.KEYBOARD, mod)
            }
            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Column(Modifier.weight(1f).fillMaxSize(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    LineChart("Speed (net WPM)", d.recent.map { it.netWpm }, Mint, Modifier.weight(1f).fillMaxWidth())
                    LineChart("Accuracy", d.recent.map { it.accuracy }, Violet, Modifier.weight(1f).fillMaxWidth(), fixedMax = 100f, suffix = "%")
                }
                Column(
                    Modifier.weight(1.25f).fillMaxSize()
                        .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("Key accuracy", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                    val stats = remember(d) { d.keys.associateBy { it.code } }
                    KeyboardVisualizer(UsQwertyLayout, highlight = { null }, modifier = Modifier.fillMaxWidth(), heat = { heatColor(stats, it) })
                    Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                        Legend(Mint, "95%+")
                        Legend(Sunshine, "85-95%")
                        Legend(Coral, "Below 85%")
                        Legend(Surface2, "No data")
                    }
                }
            }
        }
    }
}

@Composable
private fun StatTile(value: String, label: String, accent: Color, art: Art, modifier: Modifier) {
    Row(
        modifier.background(accent.tinted(0.62f), RoundedCornerShape(18.dp)).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ArtIcon(art, Modifier.size(44.dp))
        Column(verticalArrangement = Arrangement.Center) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = Color.White, maxLines = 1)
            Text(label, style = MaterialTheme.typography.bodyMedium, color = accent, maxLines = 1)
        }
    }
}

@Composable
private fun Legend(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(14.dp).background(color, CircleShape))
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
