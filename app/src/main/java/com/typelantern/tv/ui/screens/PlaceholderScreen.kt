package com.typelantern.tv.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import com.typelantern.tv.ui.components.LanternButton
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.typelantern.tv.ui.components.TvScaffold

/** Stand-in for screens that arrive in later phases. Keeps the nav graph and focus flow testable now. */
@Composable
fun PlaceholderScreen(
    title: String,
    note: String,
    onBack: () -> Unit,
    details: List<String> = emptyList(),
) {
    val backButton = remember { FocusRequester() }
    LaunchedEffect(Unit) { backButton.requestFocus() }

    TvScaffold(title = title) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(
                text = note,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            details.forEach {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            LanternButton(onClick = onBack, modifier = Modifier.focusRequester(backButton)) {
                Text("Back")
            }
        }
    }
}
