package com.typelantern.tv.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import com.typelantern.tv.ui.components.Mascot
import com.typelantern.tv.ui.components.SpeechBubble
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
import com.typelantern.tv.ui.components.LanternButton
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.typelantern.tv.curriculum.ReviewGenerator
import com.typelantern.tv.curriculum.ReviewPlan
import com.typelantern.tv.rememberContainer
import com.typelantern.tv.typing.TypingMetrics
import com.typelantern.tv.typing.UsQwertyLayout
import com.typelantern.tv.ui.components.Art
import com.typelantern.tv.ui.components.KeyChip
import com.typelantern.tv.ui.components.MenuCard
import com.typelantern.tv.ui.components.ResultLayout
import com.typelantern.tv.ui.components.color
import com.typelantern.tv.ui.components.TvScaffold
import com.typelantern.tv.ui.theme.Mint
import com.typelantern.tv.ui.theme.Violet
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

    TvScaffold(title = "Review", subtitle = "Practise the keys that need it most", art = Art.REVIEW) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterVertically)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Mascot(Modifier.size(110.dp))
            SpeechBubble(
                when {
                    weak == null -> "Let me look at your typing..."
                    weak!!.isEmpty() -> "Do a few lessons, then I'll find your tricky keys!"
                    else -> "These keys need a little extra light: " + weak!!.joinToString(" ")
                },
            )
        }
        Row(Modifier.fillMaxWidth().height(230.dp), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            MenuCard(
                art = Art.BULB,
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
                art = Art.KEYBOARD,
                title = "Custom Review",
                subtitle = "Pick up to ${ReviewGenerator.MAX_CUSTOM_KEYS} keys",
                accent = Violet,
                onClick = onCustom,
                modifier = Modifier.weight(1f).fillMaxSize(),
            )
        }
        }
    }
}

private val pickerRows = listOf("1234567890", "qwertyuiop", "asdfghjkl;", "zxcvbnm,./")
private val pickerStagger = listOf(0.dp, 30.dp, 48.dp, 78.dp)

@Composable
fun CustomReviewPickerScreen(onStart: (List<Char>) -> Unit) {
    val selected: SnapshotStateList<Char> = remember { mutableStateListOf() }
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { first.requestFocus() }

    TvScaffold(title = "Custom Review", subtitle = "Choose up to ${ReviewGenerator.MAX_CUSTOM_KEYS} keys to drill", art = Art.KEYBOARD) {
        // Centred and staggered like a real keyboard, so children recognise the shape.
        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
        ) {
            pickerRows.forEachIndexed { r, row ->
                Row(Modifier.padding(start = pickerStagger[r]), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEachIndexed { c, ch ->
                        KeyChip(
                            label = ch.toString(),
                            color = UsQwertyLayout.locate(ch)?.let { UsQwertyLayout.keys[it.keyId].finger.color() } ?: Violet,
                            selected = ch in selected,
                            onClick = {
                                if (ch in selected) selected.remove(ch)
                                else if (selected.size < ReviewGenerator.MAX_CUSTOM_KEYS) selected.add(ch)
                            },
                            modifier = if (r == 2 && c == 3) Modifier.focusRequester(first) else Modifier, // start on F
                        )
                    }
                }
            }
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                LanternButton(onClick = { if (selected.isNotEmpty()) onStart(selected.toList()) }) {
                    Text("Start (${selected.size}/${ReviewGenerator.MAX_CUSTOM_KEYS})")
                }
                LanternButton(onClick = { selected.clear() }) { Text("Clear") }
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
    ResultLayout(
        title = "Review done!",
        m = m,
        celebrate = m.accuracy >= 90,
        message = "Keys practised: " + plan.keys.joinToString("  "),
    ) {
        LanternButton(onClick = onAgain, modifier = Modifier.focusRequester(primary)) { Text("Another round") }
        LanternButton(onClick = onBack) { Text("Back") }
    }
}
