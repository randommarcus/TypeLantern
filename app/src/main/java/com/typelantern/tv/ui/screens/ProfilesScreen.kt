package com.typelantern.tv.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Surface
import com.typelantern.tv.ui.components.ArtIcon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.typelantern.tv.data.ProfileRepository
import com.typelantern.tv.rememberContainer
import com.typelantern.tv.ui.components.Art
import com.typelantern.tv.ui.components.LanternButton
import com.typelantern.tv.ui.components.Mascot
import com.typelantern.tv.ui.components.SpeechBubble
import com.typelantern.tv.ui.components.TvScaffold
import com.typelantern.tv.ui.components.tinted
import com.typelantern.tv.ui.theme.Amber
import com.typelantern.tv.ui.theme.Glow
import com.typelantern.tv.ui.theme.Mint
import com.typelantern.tv.ui.theme.OnBackground
import com.typelantern.tv.ui.theme.ProfilePalette
import com.typelantern.tv.ui.theme.Surface2

private sealed interface Slot {
    data class Existing(val id: Long, val name: String, val color: Int, val active: Boolean) : Slot
    data object Add : Slot
}

/** Who is typing? Pick a profile with the D-pad, add one, or rename the active one. */
@Composable
fun ProfilesScreen(onRename: (Long) -> Unit) {
    val container = rememberContainer()
    val profiles by container.profiles.all.collectAsStateWithLifecycle()
    val active by container.profiles.active.collectAsStateWithLifecycle()
    val focus = remember { FocusRequester() }
    LaunchedEffect(profiles.isNotEmpty()) { if (profiles.isNotEmpty()) focus.requestFocus() }

    val slots: List<Slot> = profiles.map { Slot.Existing(it.id, it.name, it.colorIndex, it.id == active?.id) } +
        if (profiles.size < ProfileRepository.MAX_PROFILES) listOf(Slot.Add) else emptyList()

    TvScaffold(
        title = "Profiles",
        subtitle = "Choose who is typing",
        art = Art.PERSON,
        trailing = {
            active?.let { a ->
                LanternButton(onClick = { onRename(a.id) }) {
                    Text("Rename ${a.name}", style = MaterialTheme.typography.titleLarge, maxLines = 1)
                }
            }
        },
    ) {
        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
        ) {
            // Avatar tiles, five to a row, centred (like a family profile picker).
            slots.chunked(5).forEach { rowSlots ->
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    rowSlots.forEach { slot ->
                        when (slot) {
                            is Slot.Existing -> ProfileTile(
                                name = slot.name,
                                caption = if (slot.active) "Typing now" else "Switch",
                                color = ProfilePalette[slot.color % ProfilePalette.size],
                                art = Art.PERSON,
                                active = slot.active,
                                onClick = { container.profiles.select(slot.id) },
                                modifier = if (slot.active) Modifier.focusRequester(focus) else Modifier,
                            )
                            Slot.Add -> ProfileTile(
                                name = "Add",
                                caption = "New profile",
                                color = Mint,
                                art = Art.PLUS,
                                active = false,
                                onClick = { container.profiles.add() },
                            )
                        }
                    }
                }
            }
        }
    }
}

private val TileShape = RoundedCornerShape(26.dp)

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun ProfileTile(
    name: String,
    caption: String,
    color: androidx.compose.ui.graphics.Color,
    art: Art,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.size(width = 156.dp, height = 196.dp),
        shape = ClickableSurfaceDefaults.shape(TileShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = color.tinted(0.7f),
            contentColor = OnBackground,
            focusedContainerColor = color.tinted(0.45f),
            focusedContentColor = OnBackground,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.08f),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(if (active) 3.dp else 2.dp, if (active) color else color.copy(alpha = 0.4f)), shape = TileShape),
            focusedBorder = Border(BorderStroke(4.dp, Glow), shape = TileShape),
        ),
    ) {
        Column(
            Modifier.fillMaxSize().padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
        ) {
            Box(Modifier.size(88.dp)) {
                Box(Modifier.fillMaxSize().background(color.tinted(0.35f), CircleShape))
                ArtIcon(art, Modifier.fillMaxSize().padding(14.dp), tint = if (art == Art.PERSON) color else null)
                if (active) ArtIcon(Art.CHECK, Modifier.size(32.dp).align(Alignment.BottomEnd))
            }
            Text(name, style = MaterialTheme.typography.titleLarge, maxLines = 2, textAlign = TextAlign.Center, overflow = TextOverflow.Ellipsis)
            Text(caption, style = MaterialTheme.typography.bodyMedium, color = OnBackground.copy(alpha = 0.75f), maxLines = 1)
        }
    }
}

/**
 * Rename a profile with the keyboard (or the TV's on-screen keyboard when only a remote is connected).
 * Enter saves, Esc/Back cancels. Names are cleaned by [ProfileRepository.cleanName].
 */
@Composable
fun RenameProfileScreen(profileId: Long, onDone: () -> Unit) {
    val container = rememberContainer()
    val profiles by container.profiles.all.collectAsStateWithLifecycle()
    val profile = profiles.firstOrNull { it.id == profileId }
    var value by remember { mutableStateOf<TextFieldValue?>(null) }
    var fieldFocused by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }

    // Start with the current name, cursor at the end, once the profile has loaded.
    LaunchedEffect(profile?.id) {
        if (profile != null && value == null) {
            value = TextFieldValue(profile.name, TextRange(profile.name.length))
            focus.requestFocus()
        }
    }
    val current = value ?: return
    val clean = ProfileRepository.cleanName(current.text)
    val save = {
        if (clean.isNotEmpty()) {
            container.profiles.rename(profileId, clean)
            onDone()
        }
    }
    val color = profile?.let { ProfilePalette[it.colorIndex % ProfilePalette.size] } ?: Amber

    TvScaffold(title = "Rename profile", art = Art.PERSON) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(28.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Mascot(Modifier.size(110.dp))
                SpeechBubble("What's your name? Type it, then press Enter.")
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                BasicTextField(
                    value = current,
                    onValueChange = { v ->
                        // Keep it to one short line.
                        val t = v.text.replace("\n", "").take(ProfileRepository.MAX_NAME)
                        value = v.copy(text = t, selection = TextRange(minOf(v.selection.end, t.length)))
                    },
                    singleLine = true,
                    textStyle = TextStyle(color = OnBackground, fontSize = 44.sp, fontWeight = FontWeight.Bold),
                    cursorBrush = SolidColor(Glow),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { save() }),
                    modifier = Modifier
                        .width(560.dp)
                        .focusRequester(focus)
                        .onFocusChanged { fieldFocused = it.isFocused },
                    decorationBox = { inner ->
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .background(color.tinted(0.7f), RoundedCornerShape(20.dp))
                                .border(BorderStroke(4.dp, if (fieldFocused) Glow else Surface2), RoundedCornerShape(20.dp))
                                .padding(horizontal = 24.dp, vertical = 14.dp),
                        ) { inner() }
                    },
                )
                Text(
                    "${current.text.length} / ${ProfileRepository.MAX_NAME}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                LanternButton(onClick = save) { Text(if (clean.isEmpty()) "Type a name first" else "Save") }
                LanternButton(onClick = onDone) { Text("Cancel") }
            }
        }
    }
}
