package eu.kanade.presentation.effects

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.domain.ui.model.BaikalEffects
import eu.kanade.domain.ui.model.LocalBaikalEffects
import eu.kanade.presentation.effects.PixelChecks.meanBrightness
import eu.kanade.presentation.effects.PixelChecks.pixels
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
import tachiyomi.core.common.preference.InMemoryPreferenceStore
import tachiyomi.presentation.core.components.material.FrostOverlay
import tachiyomi.presentation.core.components.material.LocalFrostedIce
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
    val compose = createComposeRule()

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

        val image = compose.onNodeWithTag("screen").captureToImage().pixels()
        val plain = PixelChecks.brightness(background)
        val band = image.width / 30
        val corner = image.meanBrightness(0, 0, band * 2, band * 2)
        val topEdge = image.meanBrightness(image.width / 3, 0, image.width * 2 / 3, band)
        val middle = image.meanBrightness(image.width / 3, image.height / 3, image.width * 2 / 3, image.height * 2 / 3)

        println("Frost: background=$plain corner=$corner topEdge=$topEdge middle=$middle")
        assertTrue("The corners should be frosted white (was $corner over $plain)", corner > plain + 0.15f)
        assertTrue("The edges should be frosted (was $topEdge over $plain)", topEdge > plain + 0.05f)
        assertEquals("The middle of the screen should be left clear", plain, middle, 0.02f)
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
