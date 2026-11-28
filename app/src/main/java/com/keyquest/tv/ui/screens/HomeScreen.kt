package com.keyquest.tv.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.keyquest.tv.rememberContainer
import com.keyquest.tv.ui.components.ProfileChip
import com.keyquest.tv.ui.theme.ProfilePalette
import com.keyquest.tv.ui.components.KeyboardBanner
import com.keyquest.tv.ui.components.MenuCard
import com.keyquest.tv.ui.components.TvScaffold
import com.keyquest.tv.ui.navigation.Routes
import com.keyquest.tv.ui.theme.Coral
import com.keyquest.tv.ui.theme.Mint
import com.keyquest.tv.ui.theme.Pink
import com.keyquest.tv.ui.theme.Sky
import com.keyquest.tv.ui.theme.Sunshine
import com.keyquest.tv.ui.theme.Violet

private data class MenuEntry(val route: String, val title: String, val subtitle: String, val accent: Color)

private val entries = listOf(
    MenuEntry(Routes.LEARN, "Learn", "Typing courses", Violet),
    MenuEntry(Routes.REVIEW, "Smart Review", "Fix tricky keys", Mint),
    MenuEntry(Routes.TESTS, "Typing Tests", "Speed and accuracy", Sunshine),
    MenuEntry(Routes.GAMES, "Games", "Type to play", Coral),
    MenuEntry(Routes.PROGRESS, "Progress", "Charts and streaks", Sky),
    MenuEntry(Routes.SETTINGS, "Settings", "Hints, sound, keyboard", Pink),
)

@Composable
fun HomeScreen(
    hasKeyboard: Boolean,
    onNavigate: (String) -> Unit,
) {
    val firstCard = remember { FocusRequester() }
    LaunchedEffect(Unit) { firstCard.requestFocus() }

    val profile by rememberContainer().profiles.active.collectAsStateWithLifecycle()

    TvScaffold(
        title = "KeyQuest",
        subtitle = "Learn to type, one key at a time",
        trailing = {
            profile?.let {
                ProfileChip(
                    name = it.name,
                    color = ProfilePalette[it.colorIndex % ProfilePalette.size],
                    onClick = { onNavigate(Routes.PROFILES) },
                )
            }
        },
        banner = if (hasKeyboard) null else ({ KeyboardBanner() }),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            entries.chunked(3).forEachIndexed { rowIndex, rowEntries ->
                Row(
                    modifier = Modifier.weight(1f).fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    rowEntries.forEachIndexed { colIndex, entry ->
                        val focusModifier =
                            if (rowIndex == 0 && colIndex == 0) Modifier.focusRequester(firstCard) else Modifier
                        MenuCard(
                            title = entry.title,
                            subtitle = entry.subtitle,
                            accent = entry.accent,
                            onClick = { onNavigate(entry.route) },
                            modifier = focusModifier.weight(1f).fillMaxSize(),
                        )
                    }
                }
            }
        }
    }
}
