package eu.kanade.presentation.effects

import android.app.Application
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.domain.ui.model.BaikalEffects
import eu.kanade.domain.ui.model.LocalBaikalEffects
import eu.kanade.presentation.effects.PixelChecks.drawn
import eu.kanade.presentation.effects.PixelChecks.meanBrightness
import eu.kanade.presentation.theme.TachiyomiTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLog
import tachiyomi.core.common.preference.InMemoryPreferenceStore
import tachiyomi.presentation.core.components.material.FrostOverlay
import tachiyomi.presentation.core.components.material.LocalFrostedIce
import tachiyomi.presentation.core.components.material.Scaffold
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.addSingleton

/**
 * Frosted Ice, rendered for real (Robolectric's native graphics): the app's theme turns it on
 * out of the box, the overlay actually freezes the screen's edges and leaves its middle clear,
 * and touches go straight through it.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// The app ships Conscrypt for Android, which can't load on the JVM; nothing here needs TLS.
@ConscryptMode(ConscryptMode.Mode.OFF)
@Config(sdk = [34], application = Application::class)
class FrostedIceTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val background = Color(0xFF1B2A38)

    @Before
    fun setUp() {
        // A fresh install: every preference at its default.
        Injekt.addSingleton(UiPreferences(InMemoryPreferenceStore()))
    }

    @Test
    fun `a fresh install has every visual effect on`() {
        var frosted = false
        var effects = BaikalEffects()
        compose.setContent {
            TachiyomiTheme {
                frosted = LocalFrostedIce.current
                effects = LocalBaikalEffects.current
            }
        }
        compose.waitForIdle()
        assertTrue("Frosted Ice should be on by default", frosted)
        assertTrue("Frosted Ice should be on by default", effects.frostedIce)
        assertTrue("Cover tilt should be on by default", effects.coverTilt)
    }

    @Test
    fun `frost overlay freezes the edges with the rime shader`() = checkFrostOverlay()

    @Test
    @Config(sdk = [30])
    fun `frost overlay freezes the edges without the shader`() = checkFrostOverlay()

    private fun checkFrostOverlay() {
        compose.setContent {
            MaterialTheme(colorScheme = darkColorScheme(surface = background)) {
                Box(Modifier.size(360.dp, 640.dp).background(background).testTag("screen")) {
                    FrostOverlay(Modifier.fillMaxSize())
                }
            }
        }
        compose.mainClock.advanceTimeBy(2_000)
        compose.waitForIdle()

        val image = compose.drawn("screen", saveAs = "frost-sdk${Build.VERSION.SDK_INT}")
        val plain = PixelChecks.brightness(background)
        val band = image.width / 30
        val corner = image.meanBrightness(0, 0, band * 2, band * 2)
        val topEdge = image.meanBrightness(image.width / 3, 0, image.width * 2 / 3, band)
        val middle = image.meanBrightness(image.width / 3, image.height / 3, image.width * 2 / 3, image.height * 2 / 3)

        println(
            "Frost (Android API ${Build.VERSION.SDK_INT}): background=$plain corner=$corner topEdge=$topEdge middle=$middle",
        )
        assertTrue("The corners should be frosted white (was $corner over $plain)", corner > plain + 0.15f)
        assertTrue("The edges should be frosted (was $topEdge over $plain)", topEdge > plain + 0.05f)
        assertEquals("The middle of the screen should be left clear", plain, middle, 0.02f)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val fellBack = ShadowLog.getLogsForTag("FrostOverlay").any { it.msg.contains("unavailable") }
            assertTrue("The rime shader should compile, not fall back", !fellBack)
        }
    }

    @Test
    fun `frosted bars rim the content with ice`() {
        var frosted by mutableStateOf(false)
        compose.setContent {
            MaterialTheme(colorScheme = darkColorScheme(surface = background, background = background)) {
                CompositionLocalProvider(LocalFrostedIce provides frosted) {
                    Box(Modifier.size(360.dp, 640.dp).testTag("scaffold")) {
                        Scaffold(
                            topBar = { Box(Modifier.fillMaxWidth().height(64.dp)) },
                            bottomBar = { Box(Modifier.fillMaxWidth().height(80.dp)) },
                            contentWindowInsets = WindowInsets(0),
                        ) {
                            Box(Modifier.fillMaxSize().background(background))
                        }
                    }
                }
            }
        }

        fun barEdges(): Pair<Float, Float> {
            compose.mainClock.advanceTimeBy(500)
            val image = compose.drawn("scaffold", saveAs = if (frosted) "bars-frosted" else "bars-plain")
            val dp = compose.density.density
            val top = (64 * dp).toInt()
            val bottom = image.height - (80 * dp).toInt()
            // Just inside each bar's inner edge, and the icicles hanging past it over the content.
            val underTopBar = image.meanBrightness(0, top - (4 * dp).toInt(), image.width, top + (6 * dp).toInt())
            val overBottomBar = image.meanBrightness(
                0,
                bottom - (6 * dp).toInt(),
                image.width,
                bottom + (4 * dp).toInt(),
            )
            return underTopBar to overBottomBar
        }

        val (plainTop, plainBottom) = barEdges()
        frosted = true
        val (frostTop, frostBottom) = barEdges()
        println("Bars: top edge $plainTop -> $frostTop, bottom edge $plainBottom -> $frostBottom")
        assertTrue("The top bar should be rimmed with ice", frostTop > plainTop + 0.03f)
        assertTrue("The navigation bar should be rimmed with ice", frostBottom > plainBottom + 0.03f)
    }

    @Test
    fun `touches go straight through the frost`() {
        var clicks = 0
        compose.setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Box(Modifier.size(360.dp, 640.dp)) {
                    Box(Modifier.fillMaxSize().testTag("beneath").clickable { clicks++ })
                    FrostOverlay(Modifier.fillMaxSize())
                }
            }
        }
        compose.onNodeWithTag("beneath").performClick()
        compose.waitForIdle()
        assertEquals(1, clicks)
    }
}
