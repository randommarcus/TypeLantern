package com.typelantern.tv.ui.screens

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.utf16CodePoint
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.typelantern.tv.ui.components.LanternButton
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.typelantern.tv.audio.Sfx
import com.typelantern.tv.games.GameText
import com.typelantern.tv.games.MeteorDefense
import com.typelantern.tv.games.SkyPop
import com.typelantern.tv.games.TypingGame
import com.typelantern.tv.games.WordRacer
import com.typelantern.tv.games.WordSource
import com.typelantern.tv.rememberContainer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import com.typelantern.tv.ui.components.Art
import com.typelantern.tv.ui.components.Confetti
import com.typelantern.tv.ui.components.Mascot
import com.typelantern.tv.ui.components.MenuCard
import com.typelantern.tv.ui.components.Mood
import com.typelantern.tv.ui.components.NoKeyboardChip
import com.typelantern.tv.ui.components.ProgressBar
import com.typelantern.tv.ui.components.TvScaffold
import com.typelantern.tv.ui.components.tinted
import com.typelantern.tv.ui.rememberJourney
import com.typelantern.tv.ui.theme.Coral
import com.typelantern.tv.ui.theme.Mint
import com.typelantern.tv.ui.theme.Sky
import com.typelantern.tv.ui.theme.Sunshine
import com.typelantern.tv.ui.theme.TvDimens
import kotlin.random.Random

private class GameInfo(val id: String, val title: String, val blurb: String, val accent: Color, val art: Art)

private val games = listOf(
    GameInfo(SkyPop.ID, "Sky Pop", "Pop the letter balloons", Sky, Art.BALLOON),
    GameInfo(WordRacer.ID, "Word Racer", "Beat the pace car", Sunshine, Art.ROCKET),
    GameInfo(MeteorDefense.ID, "Meteor Defense", "Zap the falling words", Coral, Art.METEOR),
)

@Composable
fun GamesScreen(onPlay: (gameId: String, allKeys: Boolean) -> Unit, onLearn: () -> Unit) {
    val container = rememberContainer()
    val profile by container.profiles.active.collectAsStateWithLifecycle()
    val journey = rememberJourney()
    var allKeys by rememberSaveable { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    val unlocked = journey?.gamesUnlocked == true
    LaunchedEffect(journey != null) { if (journey != null) focus.requestFocus() }

    TvScaffold(
        title = "Games",
        subtitle = if (unlocked) "Type to play!" else "Finish your typing journey to unlock the games",
        art = Art.GAMES,
        trailing = {
            if (unlocked) {
                LanternButton(onClick = { allKeys = !allKeys }) {
                    Text(if (allKeys) "Letters: all of them" else "Letters: the ones I know")
                }
            }
        },
    ) {
        if (journey == null) return@TvScaffold
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            if (!unlocked) GamesLocked(journey.done, journey.total, onLearn, focus)
            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                games.forEachIndexed { i, g ->
                    val best = profile?.let { container.settings.bestScore(it.id, g.id) } ?: 0
                    MenuCard(
                        vertical = true,
                        title = g.title,
                        subtitle = when {
                            !unlocked -> g.blurb
                            best > 0 -> "${g.blurb}\nBest: $best"
                            else -> g.blurb
                        },
                        accent = g.accent,
                        art = g.art,
                        locked = !unlocked,
                        onClick = { if (unlocked) onPlay(g.id, allKeys) },
                        modifier = Modifier.weight(1f).fillMaxSize().let { if (i == 0 && unlocked) it.focusRequester(focus) else it },
                    )
                }
            }
        }
    }
}

@Composable
private fun GamesLocked(done: Int, total: Int, onLearn: () -> Unit, focus: FocusRequester) {
    Row(
        Modifier.fillMaxWidth().background(Coral.tinted(0.7f), RoundedCornerShape(24.dp)).padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Mascot(Modifier.size(96.dp), mood = Mood.THINK)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Finish the courses to unlock the games!", style = MaterialTheme.typography.titleLarge, color = Color.White)
            ProgressBar(if (total == 0) 0f else done.toFloat() / total, Sunshine)
            Text(
                "$done of $total lanterns lit. (The keypad course is a bonus.)",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        LanternButton(onClick = onLearn, modifier = Modifier.focusRequester(focus)) { Text("Keep learning") }
    }
}

/** Keys a child has actually practised (plus the home row), or every letter. */
private suspend fun gameLetters(keyCodes: List<Int>, allKeys: Boolean): Set<Char> {
    if (allKeys) return ('a'..'z').toSet()
    val known = keyCodes.map { it.toChar().lowercaseChar() }.filter { it in 'a'..'z' }
    return (known + WordSource.HOME_ROW.toList()).toSet()
}

@Composable
fun GamePlayScreen(gameId: String, allKeys: Boolean, hasKeyboard: Boolean, onBack: () -> Unit) {
    val container = rememberContainer()
    val profile by container.profiles.active.collectAsStateWithLifecycle()
    val letters by produceState<Set<Char>?>(null, profile?.id, allKeys) {
        val p = profile ?: return@produceState
        value = gameLetters(container.stats.keyPerf(p.id).filter { it.attempts >= 3 }.map { it.code }, allKeys)
    }
    var round by remember { mutableIntStateOf(0) }
    var racerLevel by remember { mutableIntStateOf(0) }
    val set = letters ?: return
    val game = remember(set, round) {
        val random = Random(System.nanoTime())
        val source = WordSource(container.curriculum.words, set, random)
        when (gameId) {
            WordRacer.ID -> WordRacer(source, random, paceWpm = 10 + racerLevel * 5)
            MeteorDefense.ID -> MeteorDefense(source, random)
            else -> SkyPop(source, random)
        }.also { g -> g.onSound = { container.sound.play(it) } }
    }
    GameHost(
        game = game,
        hasKeyboard = hasKeyboard,
        onAgain = { levelUp ->
            if (levelUp) racerLevel++
            round++
        },
        onBack = onBack,
    )
}

@Composable
private fun GameHost(game: TypingGame, hasKeyboard: Boolean, onAgain: (levelUp: Boolean) -> Unit, onBack: () -> Unit) {
    val container = rememberContainer()
    val profile by container.profiles.active.collectAsStateWithLifecycle()
    val measurer = rememberTextMeasurer()
    val text = remember(measurer) { GameText(measurer) }
    val frame = remember(game) { mutableLongStateOf(0L) }
    var over by remember(game) { mutableStateOf(false) }
    var previousBest by remember(game) { mutableIntStateOf(0) }
    val focus = remember { FocusRequester() }
    val density = LocalDensity.current
    val insetX = with(density) { TvDimens.SafeHorizontal.toPx() }
    val insetY = with(density) { TvDimens.SafeVertical.toPx() }

    // Game loop on the display's frame clock. Only the draw phase reads `frame`, so nothing recomposes per frame.
    LaunchedEffect(game) {
        focus.requestFocus()
        val startUptime = SystemClock.uptimeMillis()
        val startWall = System.currentTimeMillis()
        var last = withFrameNanos { it }
        while (!game.isOver) {
            withFrameNanos { now ->
                game.update(((now - last) / 1e9f).coerceIn(0f, 0.05f))
                last = now
                frame.longValue = now
            }
        }
        over = true
        val p = profile ?: return@LaunchedEffect
        previousBest = container.settings.recordScore(p.id, game.id, game.score)
        val elapsed = SystemClock.uptimeMillis() - startUptime
        container.stats.saveSession(p.id, "game", game.id, startWall, game.stats.metrics(elapsed), game.stats.keyDeltas(), emptyList())
    }

    Box(Modifier.fillMaxSize()) {
        Spacer(
            Modifier
                .fillMaxSize()
                .onSizeChanged { game.resize(it.width.toFloat(), it.height.toFloat(), insetX, insetY) }
                .focusRequester(focus)
                .onPreviewKeyEvent { e ->
                    if (over || e.type != KeyEventType.KeyDown || e.isCtrlPressed || e.isAltPressed || e.isMetaPressed) {
                        return@onPreviewKeyEvent false
                    }
                    val cp = e.utf16CodePoint
                    if (cp < 32 || cp > 0xFFFF) return@onPreviewKeyEvent false
                    if (e.nativeKeyEvent.repeatCount == 0) game.onChar(cp.toChar())
                    true
                }
                .focusable()
                .graphicsLayer() // the per-frame redraw stays inside the game's own layer
                .drawBehind {
                    frame.longValue // subscribe: redraw every frame
                    game.draw(this, text)
                },
        )
        if (!hasKeyboard && !over) {
            // Bottom-left: clear of every game's HUD, base and lanes.
            NoKeyboardChip(
                Modifier.align(Alignment.BottomStart)
                    .padding(start = TvDimens.SafeHorizontal, bottom = TvDimens.SafeVertical),
            )
        }
        if (over) GameOver(game, previousBest, onAgain, onBack)
    }
}

@Composable
private fun GameOver(game: TypingGame, previousBest: Int, onAgain: (Boolean) -> Unit, onBack: () -> Unit) {
    val primary = remember { FocusRequester() }
    LaunchedEffect(Unit) { primary.requestFocus() }
    val m = remember(game) { game.stats.metrics(60_000) }
    val wonRace = (game as? WordRacer)?.won == true
    val newBest = game.score > previousBest && game.score > 0
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)), contentAlignment = Alignment.Center) {
        Row(
            Modifier.background(MaterialTheme.colorScheme.surface, RoundedCornerShape(28.dp)).padding(32.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(24.dp),
        ) {
        Mascot(Modifier.size(140.dp), mood = if (newBest || wonRace) Mood.CHEER else Mood.HAPPY)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(game.resultTitle, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
            Text("${game.score}", style = MaterialTheme.typography.displayMedium, color = Sunshine)
            Text(
                if (game.score > previousBest) "New best score!" else "Best: $previousBest",
                style = MaterialTheme.typography.titleLarge,
                color = if (game.score > previousBest) Mint else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                "Accuracy %.0f%%   •   %d keys".format(m.accuracy, m.typed),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                LanternButton(onClick = { onAgain(wonRace) }, modifier = Modifier.focusRequester(primary)) {
                    Text(if (wonRace) "Next race (faster)" else "Play again")
                }
                LanternButton(onClick = onBack) { Text("Back") }
            }
        }
        }
        if (newBest || wonRace) Confetti()
    }
}
