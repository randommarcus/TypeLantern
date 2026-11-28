package com.keyquest.tv.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.keyquest.tv.audio.Sfx
import com.keyquest.tv.data.HintMode
import com.keyquest.tv.rememberContainer
import com.keyquest.tv.typing.UsQwertyLayout
import androidx.compose.ui.graphics.Color
import com.keyquest.tv.ui.components.Art
import com.keyquest.tv.ui.components.MenuCard
import com.keyquest.tv.ui.components.TvScaffold
import com.keyquest.tv.ui.theme.Mint
import com.keyquest.tv.ui.theme.Pink
import com.keyquest.tv.ui.theme.Sky
import com.keyquest.tv.ui.theme.Violet
import com.keyquest.tv.ui.theme.Surface2

private class HintOption(val mode: HintMode, val title: String, val sub: String, val accent: Color, val art: Art)

private val hintOptions = listOf(
    HintOption(HintMode.IMMEDIATE, "Always", "Best for beginners", Mint, Art.BULB),
    HintOption(HintMode.DELAYED, "After 2 seconds", "Hint if you pause", Sky, Art.TESTS),
    HintOption(HintMode.OFF, "Off", "For mastery", Violet, Art.CROWN),
)

@Composable
fun SettingsScreen(hasKeyboard: Boolean) {
    val container = rememberContainer()
    val settings = container.settings
    val mode by settings.hintMode.collectAsStateWithLifecycle()
    val soundOn by settings.soundOn.collectAsStateWithLifecycle()
    val clicksOn by settings.clicksOn.collectAsStateWithLifecycle()
    val initialFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { initialFocus.requestFocus() }

    TvScaffold(title = "Settings", compact = true, art = Art.SETTINGS) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Section("Key hint: when to highlight the next key and finger")
            Row(Modifier.fillMaxWidth().height(124.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                hintOptions.forEach { o ->
                    val selected = o.mode == mode
                    MenuCard(
                        title = o.title,
                        subtitle = if (selected) "Selected" else o.sub,
                        accent = o.accent,
                        art = if (selected) Art.CHECK else o.art,
                        onClick = { settings.setHintMode(o.mode) },
                        modifier = Modifier.weight(1f).let { if (selected) it.focusRequester(initialFocus) else it },
                        titleStyle = MaterialTheme.typography.titleLarge,
                    )
                }
            }
            Section("Sound")
            Row(Modifier.fillMaxWidth().height(124.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                MenuCard(
                    title = "Sound effects",
                    subtitle = if (soundOn) "On" else "Off",
                    art = Art.SPEAKER,
                    accent = if (soundOn) Sky else Surface2,
                    onClick = {
                        settings.setSoundOn(!soundOn)
                        container.sound.play(Sfx.CHIME)
                    },
                    modifier = Modifier.weight(1f),
                    titleStyle = MaterialTheme.typography.titleLarge,
                )
                MenuCard(
                    title = "Key clicks",
                    subtitle = when {
                        !soundOn -> "Needs sound effects"
                        clicksOn -> "On"
                        else -> "Off"
                    },
                    accent = if (clicksOn && soundOn) Pink else Surface2,
                    art = Art.KEYBOARD,
                    onClick = {
                        settings.setClicksOn(!clicksOn)
                        container.sound.play(Sfx.CLICK)
                    },
                    modifier = Modifier.weight(1f),
                    titleStyle = MaterialTheme.typography.titleLarge,
                )
                Spacer(Modifier.weight(1f))
            }
            Text(
                "Keyboard: " + (if (hasKeyboard) "physical keyboard connected" else "no physical keyboard detected") +
                    "   •   Layout: ${UsQwertyLayout.name}",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Section(text: String) {
    Text(text, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
}
