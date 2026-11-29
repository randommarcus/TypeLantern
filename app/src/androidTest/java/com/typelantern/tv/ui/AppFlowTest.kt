package com.typelantern.tv.ui

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import android.view.KeyEvent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.typelantern.tv.MainActivity
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * End-to-end walk through the real app (real database, real navigation): every Home tile opens its screen and
 * Back returns Home; a profile is renamed; a lesson, a review and a test accept keystrokes; settings toggle.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class AppFlowTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val timeout = 15_000L

    private fun waitFor(text: String, substring: Boolean = false) =
        rule.waitUntilAtLeastOneExists(hasText(text, substring = substring), timeout)

    /** The clickable card or button that contains [text]. */
    private fun clickable(text: String, substring: Boolean = false): SemanticsNodeInteraction {
        val matcher = hasText(text, substring = substring) and hasClickAction()
        rule.waitUntilAtLeastOneExists(matcher, timeout)
        return rule.onNode(matcher)
    }

    // tv-material cards react to the remote (Select), not touch: invoke the click action directly.
    private fun SemanticsNodeInteraction.click() {
        performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
    }

    private fun back() {
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        rule.waitForIdle()
    }

    private fun typeKeys(text: String) {
        InstrumentationRegistry.getInstrumentation().sendStringSync(text)
        rule.waitForIdle()
    }

    @Before
    fun home() = waitFor("Lanterns lit", substring = true)

    @Test
    fun everyHomeTileOpensAndReturns() {
        val screens = listOf(
            "Learn" to "Your typing journey, one course at a time",
            "Review" to "Practise the keys that need it most",
            "Tests" to "The timer starts on your first key",
            "Games" to "Finish your typing journey to unlock the games",
            "Progress" to "My certificate",
            "Settings" to "Sound effects",
        )
        for ((tile, marker) in screens) {
            clickable(tile).click()
            waitFor(marker)
            back()
            waitFor("Lanterns lit", substring = true)
        }
    }

    @Test
    fun renameProfile() {
        clickable("Player", substring = true).click()
        waitFor("Choose who is typing")
        clickable("Rename", substring = true).click()
        waitFor("What's your name?", substring = true)
        rule.onNode(hasSetTextAction()).performTextReplacement("  Mia  ")
        clickable("Save").click()
        waitFor("Rename Mia")
        // Put the default name back so the other tests keep finding "Player".
        clickable("Rename Mia").click()
        rule.onNode(hasSetTextAction()).performTextReplacement("Player 1")
        clickable("Save").click()
        waitFor("Rename Player 1")
    }

    @Test
    fun lessonAcceptsTyping() {
        clickable("Learn").click()
        clickable("Home Row Heroes").click()
        clickable("Meet F and J").click()
        waitFor("Start  (press Space)")
        typeKeys(" ")
        typeKeys("fjfj fj jf")
        back()
        waitFor("Meet F and J")
    }

    @Test
    fun customReviewAcceptsTyping() {
        clickable("Review").click()
        clickable("Custom Review").click()
        clickable("f").click()
        clickable("j").click()
        clickable("Start (2/", substring = true).click()
        typeKeys("fj jf")
        back()
        waitFor("Practise the keys that need it most")
    }

    @Test
    fun timedTestAndCertificate() {
        clickable("Tests").click()
        clickable("1 min").click()
        typeKeys("the cat")
        back()
        waitFor("The timer starts on your first key")
        back()
        clickable("Progress").click()
        clickable("My certificate").click()
        waitFor("CERTIFICATE OF ACHIEVEMENT")
    }

    @Test
    fun settingsToggle() {
        clickable("Settings").click()
        val sound = clickable("Sound effects")
        sound.click()
        waitFor("Off")
        sound.click()
        waitFor("On")
    }
}
