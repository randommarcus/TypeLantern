package com.typelantern.tv.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.typelantern.tv.analytics.daysText
import com.typelantern.tv.rememberContainer
import com.typelantern.tv.ui.Journey
import com.typelantern.tv.ui.components.Art
import com.typelantern.tv.ui.components.InfoPill
import com.typelantern.tv.ui.components.Logo
import com.typelantern.tv.ui.components.MASCOT_NAME
import com.typelantern.tv.ui.components.Mascot
import com.typelantern.tv.ui.components.MenuCard
import com.typelantern.tv.ui.components.ProfileChip
import com.typelantern.tv.ui.components.ProgressBar
import com.typelantern.tv.ui.components.SpeechBubble
import com.typelantern.tv.ui.components.TvScaffold
import com.typelantern.tv.ui.navigation.Routes
import com.typelantern.tv.ui.rememberJourney
import com.typelantern.tv.ui.theme.Amber
import com.typelantern.tv.ui.theme.Coral
import com.typelantern.tv.ui.theme.Mint
import com.typelantern.tv.ui.theme.Pink
import com.typelantern.tv.ui.theme.ProfilePalette
import com.typelantern.tv.ui.theme.Sky
import com.typelantern.tv.ui.theme.Sunshine

@Composable
fun HomeScreen(
    hasKeyboard: Boolean,
    onNavigate: (String) -> Unit,
) {
    val firstCard = remember { FocusRequester() }
    LaunchedEffect(Unit) { firstCard.requestFocus() }

    val container = rememberContainer()
    val profile by container.profiles.active.collectAsStateWithLifecycle()
    val journey = rememberJourney()
    val streak by produceState(0, profile?.id) {
        val p = profile ?: return@produceState
        value = container.stats.streak(p.id).current
    }

    TvScaffold(
        title = "TypeLantern",
        header = { Logo() },
        trailing = {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                if (streak > 0) InfoPill(Art.FLAME, daysText(streak), Coral)
                profile?.let {
                    ProfileChip(
                        name = it.name,
                        color = ProfilePalette[it.colorIndex % ProfilePalette.size],
                        onClick = { onNavigate(Routes.PROFILES) },
                    )
                }
            }
        },
    ) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Greeting(profile?.name, journey, hasKeyboard)
            HomeGrid(journey, firstCard, onNavigate, Modifier.weight(1f))
        }
    }
}

@Composable
private fun Greeting(name: String?, journey: Journey?, hasKeyboard: Boolean) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Mascot(Modifier.size(84.dp))
        Spacer(Modifier.width(8.dp))
        val who = name ?: "friend"
        val message = when {
            !hasKeyboard -> "Hi $who! Plug in a keyboard and let's type!"
            journey == null -> "Hi $who! Ready to type?"
            journey.done == 0 -> "Hi $who! I'm $MASCOT_NAME. Let's light up the keys!"
            journey.gamesUnlocked -> "Wow, $who! You finished every course!"
            else -> "Welcome back, $who! Let's keep going!"
        }
        SpeechBubble(message, Modifier.weight(1f, fill = false))
        Spacer(Modifier.width(16.dp).weight(0.05f))
        if (journey != null) {
            Column(Modifier.width(230.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "Lanterns lit: ${journey.done} / ${journey.total}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                ProgressBar(journey.fraction, Mint)
            }
        }
    }
}

private class Tile(val route: String, val title: String, val subtitle: String, val accent: Color, val art: Art,
                   val locked: Boolean = false, val progress: Float? = null)

@Composable
private fun HomeGrid(journey: Journey?, firstCard: FocusRequester, onNavigate: (String) -> Unit, modifier: Modifier) {
    val gamesLocked = journey?.gamesUnlocked != true
    val tiles = listOf(
        Tile(Routes.LEARN, "Learn", journey?.next?.let { "Next: ${it.second.title}" } ?: "Typing courses", Amber, Art.LEARN),
        Tile(Routes.REVIEW, "Review", "Fix tricky keys", Mint, Art.REVIEW),
        Tile(Routes.TESTS, "Tests", "Speed and accuracy", Sunshine, Art.TESTS),
        Tile(
            Routes.GAMES, "Games",
            if (gamesLocked) "${journey?.done ?: 0} / ${journey?.total ?: 0}" else "Type to play!",
            Coral, Art.GAMES, locked = gamesLocked, progress = if (gamesLocked) journey?.fraction else null,
        ),
        Tile(Routes.PROGRESS, "Progress", "Charts and streaks", Sky, Art.PROGRESS),
        Tile(Routes.SETTINGS, "Settings", "Hints and sound", Pink, Art.SETTINGS),
    )
    Column(modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        tiles.chunked(3).forEachIndexed { r, row ->
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                row.forEachIndexed { c, t ->
                    MenuCard(
                        title = t.title,
                        subtitle = t.subtitle,
                        accent = t.accent,
                        art = t.art,
                        locked = t.locked,
                        progress = t.progress,
                        titleStyle = MaterialTheme.typography.headlineSmall,
                        onClick = { onNavigate(t.route) },
                        modifier = Modifier.weight(1f).fillMaxSize()
                            .let { if (r == 0 && c == 0) it.focusRequester(firstCard) else it },
                    )
                }
            }
        }
    }
}
