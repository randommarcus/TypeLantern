package com.typelantern.tv.store

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.tv.material3.Text
import com.typelantern.tv.ui.components.Art
import com.typelantern.tv.ui.components.ArtIcon
import com.typelantern.tv.ui.components.Backdrop
import com.typelantern.tv.ui.components.Logo
import com.typelantern.tv.ui.components.Mascot
import com.typelantern.tv.ui.theme.Background
import com.typelantern.tv.ui.theme.Glow
import com.typelantern.tv.ui.theme.OnBackground
import com.typelantern.tv.ui.theme.TypeLanternTheme
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Renders the Google Play graphics from the app's own vector art (not part of the normal test run).
 * See docs/RELEASING.md: run with `-e storeAssets true`, then pull files/store from the app's external dir.
 */
@RunWith(AndroidJUnit4::class)
class StoreAssetsTest {
    @get:Rule
    val rule = createComposeRule()

    private fun render(name: String, w: Int, h: Int, content: @Composable (wDp: Dp, hDp: Dp) -> Unit) {
        assumeTrue(InstrumentationRegistry.getArguments().getString("storeAssets") == "true")
        // Draw into an offscreen GraphicsLayer and export it (window capture is black on some emulators).
        var layer: GraphicsLayer? = null
        rule.setContent {
            val wDp = with(LocalDensity.current) { w.toDp() }
            val hDp = with(LocalDensity.current) { h.toDp() }
            val l = rememberGraphicsLayer()
            layer = l
            TypeLanternTheme {
                Box(
                    Modifier.size(wDp, hDp).drawWithContent {
                        l.record { this@drawWithContent.drawContent() }
                        drawLayer(l)
                    },
                ) { content(wDp, hDp) }
            }
        }
        rule.waitForIdle()
        val shot = runBlocking(Dispatchers.Main) { layer!!.toImageBitmap() }.asAndroidBitmap()
        val exact = if (shot.width == w && shot.height == h) shot else Bitmap.createScaledBitmap(shot, w, h, true)
        val dir = File(InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null), "store")
        dir.mkdirs()
        File(dir, "$name.png").outputStream().use { exact.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private val night = Brush.verticalGradient(listOf(Color(0xFF0A0C27), Background, Color(0xFF1E1648)))

    /** Play icon: 512 x 512, Play rounds the corners itself. */
    @Test
    fun icon() = render("icon-512", 512, 512) { w, _ ->
        Box(Modifier.fillMaxSize().background(night), contentAlignment = Alignment.Center) {
            ArtIcon(Art.LANTERN, Modifier.size(w * 0.82f))
        }
    }

    /** Android TV banner: 1280 x 720. */
    @Test
    fun tvBanner() = render("tv-banner-1280x720", 1280, 720) { _, h ->
        Backdrop()
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Logo(height = h * 0.17f)
            Text(
                "Touch typing for kids",
                color = Glow, fontSize = (h.value * 0.065f).sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = h * 0.04f),
            )
        }
    }

    /** Feature graphic: 1024 x 500. */
    @Test
    fun featureGraphic() = render("feature-1024x500", 1024, 500) { w, h ->
        Backdrop()
        Row(
            Modifier.fillMaxSize().padding(horizontal = w * 0.06f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(w * 0.04f),
        ) {
            Mascot(Modifier.size(h * 0.7f), bob = false)
            Column {
                Logo(height = h * 0.15f)
                Text(
                    "Learn to touch-type on your TV",
                    color = OnBackground, fontSize = (h.value * 0.07f).sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = h * 0.04f),
                )
                Text(
                    "Lessons, finger guide, tests and games",
                    color = Glow, fontSize = (h.value * 0.055f).sp,
                    modifier = Modifier.padding(top = h * 0.02f),
                )
            }
        }
    }
}
