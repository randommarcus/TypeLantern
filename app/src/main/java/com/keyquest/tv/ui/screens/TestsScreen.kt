package com.keyquest.tv.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Button
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.keyquest.tv.analytics.TestText
import com.keyquest.tv.rememberContainer
import com.keyquest.tv.typing.TypingMetrics
import com.keyquest.tv.typing.UsQwertyLayout
import com.keyquest.tv.ui.components.MenuCard
import com.keyquest.tv.ui.components.ResultStats
import com.keyquest.tv.ui.components.TvScaffold
import com.keyquest.tv.ui.theme.Coral
import com.keyquest.tv.ui.theme.Mint
import com.keyquest.tv.ui.theme.Pink
import com.keyquest.tv.ui.theme.Sky
import com.keyquest.tv.ui.theme.Sunshine
import com.keyquest.tv.ui.theme.Violet
import kotlin.random.Random

private val durations = listOf(
    1 to "Quick check", 2 to "Warm up", 5 to "Classic test", 10 to "Focus",
    15 to "Stamina", 30 to "Challenge", 60 to "Marathon",
)
private val accents = listOf(Mint, Sky, Violet, Sunshine, Coral, Pink, Sunshine)

fun testRefId(minutes: Int) = "${minutes}m"

@Composable
fun TestsScreen(onStart: (Int) -> Unit) {
    val container = rememberContainer()
    val profile by container.profiles.active.collectAsStateWithLifecycle()
    val bests by produceState(emptyMap<String, Float>(), profile?.id) {
        val p = profile ?: return@produceState
        value = container.stats.bestByRef(p.id, "test").associate { (it.refId ?: "") to it.best }
    }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    TvScaffold(title = "Typing Tests", subtitle = "The timer starts on your first key") {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(24.dp)) {
            durations.chunked(4).forEachIndexed { r, row ->
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    row.forEachIndexed { c, (minutes, label) ->
                        val i = r * 4 + c
                        MenuCard(
                            title = "$minutes min",
                            subtitle = bests[testRefId(minutes)]?.let { "Best %.0f WPM".format(it) } ?: label,
                            accent = accents[i],
                            onClick = { onStart(minutes) },
                            modifier = Modifier.weight(1f).fillMaxSize().let { if (i == 0) it.focusRequester(focus) else it },
                        )
                    }
                    repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
fun TestPlayScreen(minutes: Int, hasKeyboard: Boolean, onCertificate: () -> Unit, onBack: () -> Unit) {
    val container = rememberContainer()
    val lines = remember(minutes) { TestText.build(container.passages, minutes, Random(System.nanoTime())) }
    var tricky by remember { mutableStateOf<List<Pair<Char, Int>>>(emptyList()) }

    TypingPlayer(
        title = "$minutes-minute test",
        lines = lines,
        layout = UsQwertyLayout,
        hasKeyboard = hasKeyboard,
        timeLimitMs = minutes * 60_000L,
        onSave = { profileId, startedAt, m, engine ->
            val deltas = engine.keyDeltas()
            tricky = deltas.filter { it.errors > 0 }.sortedByDescending { it.errors }.take(5).map { it.code.toChar() to it.errors }
            container.stats.saveSession(profileId, "test", testRefId(minutes), startedAt, m, deltas, engine.bigramDeltas())
        },
        result = { m, retry -> TestResult(m, tricky, onRetry = retry, onCertificate = onCertificate, onBack = onBack) },
    )
}

@Composable
private fun TestResult(
    m: TypingMetrics,
    tricky: List<Pair<Char, Int>>,
    onRetry: () -> Unit,
    onCertificate: () -> Unit,
    onBack: () -> Unit,
) {
    val primary = remember { FocusRequester() }
    LaunchedEffect(Unit) { primary.requestFocus() }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Time's up!", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
        ResultStats(m)
        Text(
            text = if (tricky.isEmpty()) "No mistakes. Amazing!" else
                "Tricky keys: " + tricky.joinToString("   ") { (c, n) -> "${if (c == ' ') "Space" else c.toString()} ($n)" },
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Button(onClick = onRetry, modifier = Modifier.focusRequester(primary)) { Text("Try again") }
            Button(onClick = onCertificate) { Text("My certificate") }
            Button(onClick = onBack) { Text("Back") }
        }
    }
}
