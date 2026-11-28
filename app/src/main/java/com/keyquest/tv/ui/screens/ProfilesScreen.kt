package com.keyquest.tv.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.keyquest.tv.data.ProfileRepository
import com.keyquest.tv.rememberContainer
import com.keyquest.tv.ui.components.Art
import com.keyquest.tv.ui.components.MenuCard
import com.keyquest.tv.ui.components.TvScaffold
import com.keyquest.tv.ui.theme.Mint
import com.keyquest.tv.ui.theme.ProfilePalette

private sealed interface Slot {
    data class Existing(val id: Long, val name: String, val color: Int, val active: Boolean) : Slot
    data object Add : Slot
}

/** Who is typing? Pick a profile with the D-pad, or add one (names are auto-generated; renaming comes later). */
@Composable
fun ProfilesScreen() {
    val container = rememberContainer()
    val profiles by container.profiles.all.collectAsStateWithLifecycle()
    val active by container.profiles.active.collectAsStateWithLifecycle()
    val focus = remember { FocusRequester() }
    LaunchedEffect(profiles.isNotEmpty()) { if (profiles.isNotEmpty()) focus.requestFocus() }

    val slots: List<Slot> = profiles.map { Slot.Existing(it.id, it.name, it.colorIndex, it.id == active?.id) } +
        if (profiles.size < ProfileRepository.MAX_PROFILES) listOf(Slot.Add) else emptyList()

    TvScaffold(title = "Profiles", subtitle = "Choose who is typing", art = Art.PERSON) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            slots.chunked(4).forEach { rowSlots ->
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    for (i in 0 until 4) {
                        val slot = rowSlots.getOrNull(i)
                        val cardModifier = Modifier.weight(1f).fillMaxSize()
                        when (slot) {
                            is Slot.Existing -> MenuCard(
                                art = if (slot.active) Art.CHECK else Art.PERSON,
                                title = slot.name,
                                subtitle = if (slot.active) "Active" else "Tap to switch",
                                accent = ProfilePalette[slot.color % ProfilePalette.size],
                                onClick = { container.profiles.select(slot.id) },
                                modifier = if (slot.active) cardModifier.focusRequester(focus) else cardModifier,
                            )
                            Slot.Add -> MenuCard(
                                art = Art.PLUS,
                                title = "Add",
                                subtitle = "New profile",
                                accent = Mint,
                                onClick = { container.profiles.add() },
                                modifier = cardModifier,
                            )
                            null -> androidx.compose.foundation.layout.Spacer(cardModifier)
                        }
                    }
                }
            }
        }
    }
}
