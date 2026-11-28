package com.keyquest.tv.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.sp
import com.keyquest.tv.analytics.DiplomaData
import com.keyquest.tv.analytics.daysText
import com.keyquest.tv.analytics.Milestones
import com.keyquest.tv.analytics.qrPayload
import com.keyquest.tv.rememberContainer
import com.keyquest.tv.ui.components.Art
import com.keyquest.tv.ui.components.ArtIcon
import com.keyquest.tv.ui.components.Mascot
import com.keyquest.tv.ui.components.Mood
import com.keyquest.tv.ui.components.QrCode
import com.keyquest.tv.ui.components.tinted
import com.keyquest.tv.ui.components.TvScaffold
import com.keyquest.tv.ui.rememberProgress
import com.keyquest.tv.ui.theme.Background
import com.keyquest.tv.ui.theme.Pink
import com.keyquest.tv.ui.theme.Sky
import com.keyquest.tv.ui.theme.Sunshine
import com.keyquest.tv.ui.theme.Surface2
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Badge colours, index-aligned with [Milestones.all]. */
private val milestoneColors = listOf(Color(0xFFCD7F32), Color(0xFFC9D1E3), Sunshine, Sky, Pink)

/**
 * On-screen certificate with a QR code holding a plain-text summary, so a parent can scan it with a phone camera
 * and keep it, without a printer, an account or internet.
 */
@Composable
fun DiplomaScreen() {
    val container = rememberContainer()
    val profile by container.profiles.active.collectAsStateWithLifecycle()
    val progress by rememberProgress()
    val data by produceState<DiplomaData?>(null, profile?.id, progress) {
        val p = profile ?: return@produceState
        // Only lessons in the current curriculum (progress rows for retired lesson ids are ignored).
        val ids = container.curriculum.courses.flatMap { c -> c.lessons.map { it.id } }.toSet()
        val passed = progress?.values?.count { it.passed && it.lessonId in ids } ?: return@produceState
        value = withContext(Dispatchers.IO) {
            val best = container.stats.bestTest(p.id, Milestones.MIN_ACCURACY)
            val wpm = best?.netWpm?.toDouble() ?: 0.0
            DiplomaData(
                name = p.name,
                milestone = Milestones.earned(wpm),
                bestWpm = wpm,
                bestAccuracy = best?.accuracy?.toDouble() ?: 0.0,
                lessonsPassed = passed,
                streak = container.stats.streak(p.id),
                dateText = SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date()),
            )
        }
    }
    val focus = remember { FocusRequester() }

    TvScaffold(title = "Certificate", compact = true, art = Art.MEDAL) {
        val d = data ?: return@TvScaffold
        LaunchedEffect(Unit) { focus.requestFocus() }
        val payload = remember(d) { qrPayload(d) }
        val levelIndex = d.milestone?.let { Milestones.all.indexOf(it) } ?: -1
        val levelColor = milestoneColors.getOrElse(levelIndex) { Sunshine }

        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            // Focusable so Esc/Back and the D-pad have a target on this otherwise static screen.
            Row(
                Modifier.fillMaxWidth().weight(1f)
                    .focusRequester(focus).focusable()
                    .border(BorderStroke(4.dp, levelColor), RoundedCornerShape(24.dp))
                    .background(levelColor.tinted(0.82f), RoundedCornerShape(24.dp))
                    .padding(28.dp),
                horizontalArrangement = Arrangement.spacedBy(28.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    ArtIcon(if (d.milestone != null) Art.TROPHY else Art.MEDAL, Modifier.size(130.dp))
                    Mascot(Modifier.size(110.dp), mood = if (d.milestone != null) Mood.CHEER else Mood.HAPPY)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("CERTIFICATE OF ACHIEVEMENT", style = MaterialTheme.typography.labelLarge, color = levelColor)
                    Text(d.name, style = MaterialTheme.typography.displayMedium, color = MaterialTheme.colorScheme.onBackground)
                    if (d.milestone != null) {
                        Text("has earned the level", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(d.milestone.title, style = MaterialTheme.typography.headlineLarge, color = levelColor)
                    } else {
                        val first = Milestones.all.first()
                        Text(
                            "is in training! Score ${first.wpm} WPM with ${Milestones.MIN_ACCURACY.toInt()}% accuracy in a typing test to earn ${first.title}.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    val details = buildList {
                        if (d.bestWpm > 0) add("Best test: %.0f WPM at %.0f%% accuracy".format(d.bestWpm, d.bestAccuracy))
                        add("Lessons passed: ${d.lessonsPassed}")
                        add("Practice streak: ${daysText(d.streak.current)} (best ${d.streak.best})")
                        add(d.dateText)
                    }
                    details.forEach {
                        Text(it, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    QrCode(payload, Modifier.size(210.dp))
                    Text("Scan with a phone to save", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row(Modifier.fillMaxWidth().height(64.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Milestones.all.forEachIndexed { i, m ->
                    val earned = i <= levelIndex
                    Row(
                        Modifier.weight(1f).fillMaxSize()
                            .background(milestoneColors[i].tinted(if (earned) 0.55f else 0.8f), RoundedCornerShape(50))
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        // The circle shows the WPM goal (a star once earned), so the title can use two lines.
                        Box(
                            Modifier.size(38.dp).background(if (earned) milestoneColors[i] else Surface2, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                if (earned) "★" else "${m.wpm}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (earned) Background else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            m.title,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 17.sp, lineHeight = 19.sp),
                            color = if (earned) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                        )
                    }
                }
            }
        }
    }
}
