package com.keyquest.tv.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Button
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.keyquest.tv.curriculum.ReviewGenerator
import com.keyquest.tv.curriculum.ReviewPlan
import com.keyquest.tv.rememberContainer
import com.keyquest.tv.typing.TypingMetrics
import com.keyquest.tv.typing.UsQwertyLayout
import com.keyquest.tv.ui.components.KeyChip
import com.keyquest.tv.ui.components.MenuCard
import com.keyquest.tv.ui.components.ResultStats
import com.keyquest.tv.ui.components.TvScaffold
import com.keyquest.tv.ui.theme.Mint
import com.keyquest.tv.ui.theme.Violet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.random.Random

/** Review hub: Smart Review (auto-picked weak keys) or Custom Review (you pick up to 6 keys). */
@Composable
fun ReviewHubScreen(onSmart: () -> Unit, onCustom: () -> Unit) {
    val container = rememberContainer()
    val profile by container.profiles.active.collectAsStateWithLifecycle()
    val weak by produceState<List<Char>?>(null, profile?.id) {
        val p = profile ?: return@produceState
        value = withContext(Dispatchers.Default) { ReviewGenerator.weakKeys(container.stats.keyPerf(p.id)) }
    }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    TvScaffold(title = "Review", subtitle = "Practise the keys that need it most") {
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            MenuCard(
                title = "Smart Review",
                subtitle = when {
                    weak == null -> "Checking your stats..."
                    weak!!.isEmpty() -> "Do a few lessons first"
                    else -> "Focus: " + weak!!.joinToString(" ")
                },
                accent = Mint,
                onClick = onSmart,
                modifier = Modifier.weight(1f).fillMaxSize().focusRequester(focus),
            )
            MenuCard(
                title = "Custom Review",
                subtitle = "Pick up to ${ReviewGenerator.MAX_CUSTOM_KEYS} keys",
                accent = Violet,
                onClick = onCustom,
                modifier = Modifier.weight(1f).fillMaxSize(),
            )
        }
    }
}

private val pickerRows = listOf("1234567890", "qwertyuiop", "asdfghjkl;", "zxcvbnm,./")

@Composable
fun CustomReviewPickerScreen(onStart: (List<Char>) -> Unit) {
    val selected: SnapshotStateList<Char> = remember { mutableStateListOf() }
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { first.requestFocus() }

    TvScaffold(title = "Custom Review", subtitle = "Choose up to ${ReviewGenerator.MAX_CUSTOM_KEYS} keys to drill") {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            pickerRows.forEachIndexed { r, row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEachIndexed { c, ch ->
                        KeyChip(
                            label = ch.toString(),
                            selected = ch in selected,
                            onClick = {
                                if (ch in selected) selected.remove(ch)
                                else if (selected.size < ReviewGenerator.MAX_CUSTOM_KEYS) selected.add(ch)
                            },
                            modifier = if (r == 0 && c == 0) Modifier.focusRequester(first) else Modifier,
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Button(onClick = { if (selected.isNotEmpty()) onStart(selected.toList()) }) {
                    Text("Start (${selected.size}/${ReviewGenerator.MAX_CUSTOM_KEYS})")
                }
                Button(onClick = { selected.clear() }) { Text("Clear") }
            }
        }
    }
}

/** mode = "smart" or "custom"; [customKeys] are the chosen characters for custom mode. */
@Composable
fun ReviewPlayScreen(mode: String, customKeys: List<Char>, hasKeyboard: Boolean, onBack: () -> Unit) {
    val container = rememberContainer()
    val profile by container.profiles.active.collectAsStateWithLifecycle()
    var plan by remember { mutableStateOf<ReviewPlan?>(null) }
    var noData by remember { mutableStateOf(false) }
    var round by remember { mutableIntStateOf(0) }

    LaunchedEffect(round, profile?.id) {
        val p = profile ?: return@LaunchedEffect
        val words = container.curriculum.words
        val result = withContext(Dispatchers.Default) {
            if (mode == "smart") {
                ReviewGenerator.smart(container.stats.keyPerf(p.id), container.stats.pairPerf(p.id), words, Random(System.nanoTime()))
            } else {
                ReviewGenerator.custom(customKeys, words, Random(System.nanoTime()))
            }
        }
        noData = result == null
        plan = result
    }

    val current = plan
    when {
        noData -> PlaceholderScreen(
            "Smart Review",
            "Do a few lessons first so we can learn which keys are tricky.",
            onBack,
        )
        current == null -> TvScaffold(title = "Review") {}
        else -> TypingPlayer(
            title = if (mode == "smart") "Smart Review" else "Custom Review",
            lines = current.lines,
            layout = UsQwertyLayout,
            hasKeyboard = hasKeyboard,
            onSave = { profileId, startedAt, m, engine ->
                container.stats.saveSession(profileId, "review", mode, startedAt, m, engine)
            },
            result = { m, _ ->
                ReviewResult(m, current, onAgain = { plan = null; round++ }, onBack = onBack)
            },
        )
    }
}

@Composable
private fun ReviewResult(m: TypingMetrics, plan: ReviewPlan, onAgain: () -> Unit, onBack: () -> Unit) {
    val primary = remember { FocusRequester() }
    LaunchedEffect(Unit) { primary.requestFocus() }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Review done!", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
        Text(
            "Keys practised: " + plan.keys.joinToString(" "),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        ResultStats(m)
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Button(onClick = onAgain, modifier = Modifier.focusRequester(primary)) { Text("Another round") }
            Button(onClick = onBack) { Text("Back") }
        }
    }
}
