package com.keyquest.tv.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import com.keyquest.tv.data.HintMode
import com.keyquest.tv.rememberContainer
import com.keyquest.tv.typing.UsQwertyLayout
import com.keyquest.tv.ui.components.MenuCard
import com.keyquest.tv.ui.components.TvScaffold
import com.keyquest.tv.ui.theme.Mint
import com.keyquest.tv.ui.theme.Surface2

private val hintOptions = listOf(
    Triple(HintMode.IMMEDIATE, "Immediate", "Best for beginners"),
    Triple(HintMode.DELAYED, "After 2 seconds", "Hint if you pause"),
    Triple(HintMode.OFF, "Off", "For mastery"),
)

@Composable
fun SettingsScreen(hasKeyboard: Boolean) {
    val settings = rememberContainer().settings
    val mode by settings.hintMode.collectAsStateWithLifecycle()
    val initialFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { initialFocus.requestFocus() }

    TvScaffold(title = "Settings") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Key hint", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
            Text(
                "When to highlight the next key and finger on the on-screen keyboard.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth().height(120.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                hintOptions.forEach { (value, title, sub) ->
                    val selected = value == mode
                    MenuCard(
                        title = title,
                        subtitle = if (selected) "Selected" else sub,
                        accent = if (selected) Mint else Surface2,
                        onClick = { settings.setHintMode(value) },
                        modifier = Modifier.weight(1f).let { if (selected) it.focusRequester(initialFocus) else it },
                    )
                }
            }
            Text(
                "Keyboard: " + if (hasKeyboard) "physical keyboard connected" else "no physical keyboard detected",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                "Layout: ${UsQwertyLayout.name}",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
