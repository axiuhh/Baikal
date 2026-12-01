package eu.kanade.presentation.effects

import android.app.Application
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.domain.ui.model.BaikalEffects
import eu.kanade.domain.ui.model.FrostLevel
import eu.kanade.domain.ui.model.LocalBaikalEffects
import eu.kanade.presentation.effects.PixelChecks.drawn
import eu.kanade.presentation.effects.PixelChecks.meanBrightness
import eu.kanade.presentation.theme.TachiyomiTheme
import kotlinx.coroutines.runBlocking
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
import tachiyomi.presentation.core.components.material.ExtendedFloatingActionButton
import tachiyomi.presentation.core.components.material.FrostDraws
import tachiyomi.presentation.core.components.material.FrostEmphasis
import tachiyomi.presentation.core.components.material.LocalFrostedIce
import tachiyomi.presentation.core.components.material.NavigationRail
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.components.material.frostBackdrop
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.addSingleton
import kotlin.math.abs

/**
 * Frosted Ice, rendered for real (Robolectric's native graphics, on the GPU path): on out of the
 * box, a subtle frost around the screen's edges that stays strictly behind what's on screen, and
 * frosted bars that keep to themselves - nothing drawn over the content.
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

    /** Stands in for an icon or a line of text: anything on screen. */
    private val content = Color(0xFFE53935)

    private var clicks = 0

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
    fun `the frost is subtle, at the edges and behind everything - with the rime shader`() = checkBackdrop()

    @Test
    @Config(sdk = [30])
    fun `the frost is subtle, at the edges and behind everything - without the shader`() = checkBackdrop()

    @Test
    fun `the frost shows on a light background too, and stays behind`() {
        val snow = Color(0xFFF7FBFD)
        compose.setContent {
            MaterialTheme(colorScheme = lightColorScheme(surface = snow)) {
                Box(Modifier.fillMaxSize().background(snow).frostBackdrop().testTag("screen")) {
                    Box(
                        Modifier.align(Alignment.TopStart).padding(4.dp).size(24.dp)
                            .background(content).testTag("icon"),
                    )
                }
            }
        }
        val image = compose.drawn("screen", saveAs = "frost-light")
        val band = image.width / 30
        val clear = image[image.width / 2, image.height / 2]
        val corner = image[image.width - band / 2, band / 2]
        println("Frost (light): clear=$clear corner=$corner")
        // On white, frost shows as a cool tint: less red than the clear middle.
        assertTrue("The corners should be tinted with ice", corner.red < clear.red - 0.03f)
        assertUntouched("The icon should sit on top of the frost", compose.drawn("icon"))
    }

    private fun checkBackdrop() {
        compose.setContent {
            MaterialTheme(colorScheme = darkColorScheme(surface = background)) {
                Box(Modifier.fillMaxSize().background(background).frostBackdrop().testTag("screen")) {
                    // An icon tucked into the corner, where the frost is heaviest.
                    Box(
                        Modifier.align(Alignment.TopStart).padding(4.dp).size(24.dp)
                            .background(content).testTag("icon"),
                    )
                }
            }
        }
        val image = compose.drawn("screen", saveAs = "frost-sdk${Build.VERSION.SDK_INT}")
        val icon = compose.drawn("icon")

        val plain = PixelChecks.brightness(background)
        val band = image.width / 30
        val corner = image.meanBrightness(image.width - band * 2, 0, image.width, band * 2)
        val edge = image.meanBrightness(0, image.height / 3, band, image.height * 2 / 3)
        val middle = image.meanBrightness(image.width / 3, image.height / 3, image.width * 2 / 3, image.height * 2 / 3)
        println(
            "Frost (Android API ${Build.VERSION.SDK_INT}): background=$plain corner=$corner edge=$edge middle=$middle",
        )

        assertTrue("The corners should be frosted (was $corner over $plain)", corner > plain + 0.03f)
        assertTrue("The corners' frost should be subtle (was $corner over $plain)", corner < plain + 0.25f)
        assertTrue("The edges should be touched by frost (was $edge over $plain)", edge > plain + 0.005f)
        assertTrue("The edges' frost should be faint (was $edge over $plain)", edge < plain + 0.12f)
        assertEquals("The middle of the screen should be left clear", plain, middle, 0.01f)
        assertUntouched("The icon should sit on top of the frost", icon)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val fellBack = ShadowLog.getLogsForTag("FrostBackdrop").any { it.msg.contains("unavailable") }
            assertTrue("The rime shader should compile, not fall back", !fellBack)
        }
    }

    @Test
    fun `frosted bars keep to themselves - nothing is drawn over the content`() {
        var frosted by mutableStateOf(false)
        compose.setContent {
            MaterialTheme(colorScheme = darkColorScheme(surface = background, background = background)) {
                CompositionLocalProvider(LocalFrostedIce provides frosted) {
                    Box(Modifier.fillMaxSize().testTag("scaffold")) {
                        Scaffold(
                            topBar = { Box(Modifier.fillMaxWidth().height(64.dp)) },
                            bottomBar = { Box(Modifier.fillMaxWidth().height(80.dp)) },
                            contentWindowInsets = WindowInsets(0),
                        ) { padding ->
                            Box(Modifier.fillMaxSize().padding(padding)) {
                                // A line of text right under the top bar, and another right above
                                // the navigation bar: where icicles used to hang.
                                Box(Modifier.fillMaxWidth().height(16.dp).background(content).testTag("first"))
                                Box(
                                    Modifier.align(Alignment.BottomStart).fillMaxWidth().height(16.dp)
                                        .background(content).testTag("last").clickable { clicks++ },
                                )
                            }
                        }
                    }
                }
            }
        }

        val plain = compose.drawn("scaffold", saveAs = "bars-plain")
        frosted = true
        val frost = compose.drawn("scaffold", saveAs = "bars-frosted")
        assertUntouched("Nothing should hang off the top bar over the content", compose.drawn("first"))
        assertUntouched("Nothing should hang off the navigation bar over the content", compose.drawn("last"))

        val changed = PixelChecks.changedFraction(plain, frost)
        println("Bars: ${"%.1f".format(changed * 100)}% of the screen changed with Frosted Ice")
        assertTrue("Frosted Ice should show (only ${changed * 100}% changed)", changed > 0.02f)

        compose.onNodeWithTag("last").performClick()
        compose.waitForIdle()
        assertEquals("Touches reach the content through the frost", 1, clicks)
    }

    @Test
    fun `the navigation rail is clear frosted glass - the frost behind it shows through`() {
        var frosted by mutableStateOf(false)
        compose.setContent {
            MaterialTheme(colorScheme = darkColorScheme(surface = background, background = background)) {
                CompositionLocalProvider(LocalFrostedIce provides frosted) {
                    Box(Modifier.fillMaxSize().testTag("scaffold")) {
                        Scaffold(
                            startBar = {
                                NavigationRail(Modifier.testTag("rail")) {
                                    Box(Modifier.size(24.dp).background(content))
                                }
                            },
                            contentWindowInsets = WindowInsets(0),
                        ) { padding ->
                            Box(Modifier.fillMaxSize().padding(padding)) {
                                // Right beside the rail.
                                Box(Modifier.size(16.dp).background(content).testTag("beside"))
                            }
                        }
                    }
                }
            }
        }
        val plain = compose.drawn("rail", saveAs = "rail-plain")
        frosted = true
        val glass = compose.drawn("rail", saveAs = "rail-frosted")
        val changed = PixelChecks.changedFraction(plain, glass)
        // Clear glass, not filled in: the frost at the screen's edge, behind it, shows through -
        // brighter along the rail's outer side than across its middle.
        val outer = glass.meanBrightness(0, glass.height / 3, 6, glass.height * 2 / 3)
        val middle = glass.meanBrightness(
            glass.width / 2 - 3,
            glass.height / 3,
            glass.width / 2 + 3,
            glass.height * 2 / 3,
        )
        val page = PixelChecks.brightness(background)
        println("Rail: ${"%.1f".format(changed * 100)}% changed; outer side $outer, middle $middle, page $page")
        assertTrue("The frost behind the rail should show through ($outer vs $middle)", outer > middle + 0.01f)
        assertTrue("The rail should be clear glass, not milky ($middle on $page)", middle < page + 0.08f)
        // Its icy edge runs down the side facing the content.
        val edge = glass.meanBrightness(glass.width - 1, 0, glass.width, glass.height)
        val inside = glass.meanBrightness(glass.width / 2, 0, glass.width / 2 + 1, glass.height)
        assertTrue("The rail's content side should have its icy edge ($edge vs $inside)", edge > inside + 0.05f)
        assertUntouched("Nothing should be drawn over the content beside the rail", compose.drawn("beside"))
    }

    @Test
    fun `the start button is clear frosted glass - what's behind it shows through`() {
        val stripe = Color(0xFF00C853)
        compose.setContent {
            MaterialTheme(colorScheme = darkColorScheme(surface = background, background = background)) {
                CompositionLocalProvider(LocalFrostedIce provides true) {
                    Box(Modifier.fillMaxSize()) {
                        Scaffold(
                            floatingActionButton = {
                                ExtendedFloatingActionButton(
                                    text = { Text("Start") },
                                    icon = { Box(Modifier.size(24.dp)) },
                                    onClick = {},
                                    modifier = Modifier.testTag("start"),
                                )
                            },
                            contentWindowInsets = WindowInsets(0),
                        ) {
                            // A bright stripe running behind where the button floats.
                            Box(Modifier.fillMaxSize()) {
                                Box(
                                    Modifier.align(Alignment.BottomEnd).fillMaxWidth().height(40.dp)
                                        .padding(bottom = 22.dp).background(stripe),
                                )
                            }
                        }
                    }
                }
            }
        }
        val button = compose.drawn("start", saveAs = "start-frosted")
        // Through frosted glass the stripe still shows, softened: where it runs behind the button
        // (its lower part), the button is greener than where it doesn't (its top).
        val dp = compose.density.density
        val behindStripe = button.meanChannel(top = (34 * dp).toInt(), bottom = (48 * dp).toInt()) { it.green }
        val clear = button.meanChannel(top = (4 * dp).toInt(), bottom = (16 * dp).toInt()) { it.green }
        println("Start button: green $clear where clear, $behindStripe over the stripe")
        assertTrue(
            "What's behind the button should show through its glass ($clear vs $behindStripe)",
            behindStripe > clear + 0.05f,
        )
        // Clear glass: no milky fill of its own over the dark page.
        val milk = button.meanBrightness(button.width / 4, (4 * dp).toInt(), button.width * 3 / 4, (16 * dp).toInt())
        val page = PixelChecks.brightness(background)
        println("Start button: brightness $page -> $milk over the dark page")
        assertTrue("The button should be clear glass, not milky ($milk on $page)", milk < page + 0.12f)
    }

    /** The average of [channel] over the button's rows from [top] to [bottom], away from its rim. */
    private fun PixelMap.meanChannel(top: Int, bottom: Int, channel: (Color) -> Float): Float {
        var sum = 0f
        var count = 0
        for (y in top until bottom.coerceAtMost(height)) {
            for (x in width / 4 until width * 3 / 4) {
                sum += channel(this[x, y])
                count++
            }
        }
        return sum / count
    }

    @Test
    fun `the library's frost is stronger, with frost along the bottom of its top bar - elsewhere stays subtle`() {
        var emphasis by mutableStateOf<FrostEmphasis?>(null)
        compose.setContent {
            MaterialTheme(colorScheme = darkColorScheme(surface = background, background = background)) {
                CompositionLocalProvider(LocalFrostedIce provides true) {
                    Box(Modifier.fillMaxSize().testTag("screen")) {
                        Scaffold(
                            topBar = { Box(Modifier.fillMaxWidth().height(64.dp)) },
                            contentWindowInsets = WindowInsets(0),
                            frostEmphasis = emphasis,
                        ) {
                            // Like the library's grid: no background of its own, the frost behind it.
                            Box(Modifier.fillMaxSize())
                        }
                    }
                }
            }
        }
        fun measure(name: String): Pair<Float, Float> {
            val image = compose.drawn("screen", saveAs = name)
            val dp = compose.density.density
            // Along the bottom of the top bar, away from the corners; and below it, at the side.
            val bar = image.meanBrightness(image.width / 3, (54 * dp).toInt(), image.width * 2 / 3, (63 * dp).toInt())
            val below = image.meanBrightness(0, (80 * dp).toInt(), (6 * dp).toInt(), (120 * dp).toInt())
            return bar to below
        }
        val (usualBar, usualBelow) = measure("frost-usual")
        emphasis = FrostEmphasis(FrostLevel.NORMAL.strength)
        val (libraryBar, libraryBelow) = measure("frost-library")
        println("Library frost: bar $usualBar -> $libraryBar, below it $usualBelow -> $libraryBelow")
        assertTrue("The library's top bar should have frost along its bottom", libraryBar > usualBar + 0.02f)
        assertTrue("The library's frost should be stronger at its edges", libraryBelow > usualBelow + 0.02f)
        val page = PixelChecks.brightness(background)
        assertTrue("Elsewhere the frost stays subtle ($usualBelow on $page)", usualBelow < page + 0.12f)
    }

    @Test
    fun `the frost is drawn once, not again for every frame the content scrolls`() {
        lateinit var list: LazyListState
        compose.setContent {
            MaterialTheme(colorScheme = darkColorScheme(surface = background, background = background)) {
                CompositionLocalProvider(LocalFrostedIce provides true) {
                    list = rememberLazyListState()
                    Box(Modifier.fillMaxSize().testTag("screen")) {
                        Scaffold(
                            topBar = { Box(Modifier.fillMaxWidth().height(64.dp)) },
                            contentWindowInsets = WindowInsets(0),
                        ) { padding ->
                            LazyColumn(state = list, contentPadding = padding) {
                                items(200) { Text("Row $it", Modifier.fillMaxWidth().height(48.dp)) }
                            }
                        }
                    }
                }
            }
        }
        compose.drawn("screen")
        val before = FrostDraws.count
        // Twenty frames of scrolling, each one rendered.
        repeat(20) {
            compose.runOnIdle { runBlocking { list.scrollBy(40f) } }
            compose.drawn("screen")
        }
        val redrawn = FrostDraws.count - before
        println("Frost: drawn $redrawn more times over 20 frames of scrolling")
        assertTrue("The frost shouldn't be drawn again as the content scrolls ($redrawn times)", redrawn == 0)
        assertTrue("The list should have scrolled", list.firstVisibleItemIndex > 5)
    }

    /** Every pixel of [image] is [content]'s colour: nothing was drawn over it. */
    private fun assertUntouched(message: String, image: PixelMap) {
        val inset = 1 // the anti-aliased rim of the shape aside
        for (y in inset until image.height - inset) {
            for (x in inset until image.width - inset) {
                val pixel = image[x, y]
                val off = maxOf(
                    abs(pixel.red - content.red),
                    abs(pixel.green - content.green),
                    abs(pixel.blue - content.blue),
                )
                assertTrue("$message (pixel $x,$y is $pixel)", off < 0.02f)
            }
        }
    }
}
