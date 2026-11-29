package eu.kanade.presentation.effects

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.dp
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.presentation.effects.PixelChecks.drawn
import eu.kanade.presentation.effects.PixelChecks.meanBrightness
import eu.kanade.presentation.library.components.EntryCompactGridItem
import eu.kanade.presentation.library.components.LazyLibraryGrid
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
import tachiyomi.domain.entries.EntryCover
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.addSingleton

/**
 * 3D cover tilt on the library's real grid and items, inside a pager like the library's category
 * tabs - rendered for real, and touched like a finger would: the cover pressed tilts, a slide after
 * a hold carries the tilt across to the next cover, and none of it gets in the way of tapping,
 * long-press selection or swiping between categories.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// The app ships Conscrypt for Android, which can't load on the JVM; nothing here needs TLS.
@ConscryptMode(ConscryptMode.Mode.OFF)
@Config(sdk = [34], application = Application::class)
class CoverTiltTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val cover = object : EntryCover {}
    private lateinit var pager: PagerState
    private var clicks = 0
    private var longClicks = 0

    @Before
    fun setUp() {
        // A fresh install: cover tilt on by default.
        Injekt.addSingleton(UiPreferences(InMemoryPreferenceStore()))
        compose.setContent {
            TachiyomiTheme {
                pager = rememberPagerState { 2 }
                HorizontalPager(state = pager, modifier = Modifier.size(360.dp, 640.dp)) { page ->
                    LazyLibraryGrid(modifier = Modifier.fillMaxSize(), columns = 3, contentPadding = PaddingValues()) {
                        items((0 until 9).toList()) { index ->
                            Box(Modifier.testTag("cover-$page-$index")) {
                                EntryCompactGridItem(
                                    coverData = cover,
                                    title = "Series $index",
                                    onClick = { clicks++ },
                                    onLongClick = { longClicks++ },
                                )
                            }
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
    }

    private fun capture(index: Int, saveAs: String? = null): PixelMap = compose.drawn("cover-0-$index", saveAs)

    private fun advance(millis: Long) {
        compose.mainClock.advanceTimeBy(millis)
        compose.waitForIdle()
    }

    @Test
    fun `pressing a cover tilts it, and letting go sets it flat again`() {
        val flat = capture(0, saveAs = "cover-flat")
        compose.onNodeWithTag("cover-0-0").performTouchInput { down(Offset(width * 0.9f, height * 0.15f)) }
        advance(300)
        val pressed = capture(0, saveAs = "cover-tilted")
        val changed = PixelChecks.changedFraction(flat, pressed)
        println("Tilt: ${"%.1f".format(changed * 100)}% of the cover changed under the finger")
        assertTrue("The pressed cover should tilt (only ${changed * 100}% changed)", changed > 0.2f)
        assertTrue(
            "The glint should brighten the pressed cover",
            pressed.meanBrightness() > flat.meanBrightness() + 0.01f,
        )

        compose.onNodeWithTag("cover-0-0").performTouchInput { up() }
        advance(2_000)
        val released = PixelChecks.changedFraction(flat, capture(0))
        assertTrue("The cover should spring back flat (${released * 100}% still changed)", released < 0.02f)
        assertEquals("A quick press is still a tap", 1, clicks)
    }

    @Test
    fun `sliding after a hold carries the tilt from cover to cover`() {
        val flat0 = capture(0)
        val flat1 = capture(1)
        val node = compose.onNodeWithTag("cover-0-0")
        node.performTouchInput { down(center) }
        advance(250)
        // Slide right and up, onto the next cover's top right (the middle of a cover barely tilts).
        node.performTouchInput {
            repeat(12) { step ->
                val along = (step + 1) / 12f
                moveTo(center + Offset(width * 1.35f * along, -height * 0.35f * along))
            }
        }
        advance(400)

        val first = PixelChecks.changedFraction(flat0, capture(0))
        val second = PixelChecks.changedFraction(flat1, capture(1, saveAs = "cover-slid-onto"))
        println("Slide: first cover ${"%.1f".format(first * 100)}% changed, second ${"%.1f".format(second * 100)}%")
        assertTrue("The cover the finger left should settle flat ($first)", first < 0.05f)
        assertTrue("The cover the finger slid onto should tilt ($second)", second > 0.2f)
        assertEquals("The slide is the tilt's: the category pager stays put", 0, pager.currentPage)

        advance(800)
        node.performTouchInput { up() }
        advance(2_000)
        assertEquals("A slide is not a long press", 0, longClicks)
        assertEquals("A slide is not a tap", 0, clicks)
    }

    @Test
    fun `a press held still is still a long press`() {
        compose.onNodeWithTag("cover-0-4").performTouchInput { down(center) }
        advance(1_000)
        compose.onNodeWithTag("cover-0-4").performTouchInput { up() }
        advance(500)
        assertEquals(1, longClicks)
    }

    @Test
    fun `a quick swipe still changes category`() {
        compose.mainClock.autoAdvance = true
        compose.onNodeWithTag("cover-0-4").performTouchInput { swipeLeft(durationMillis = 120) }
        compose.waitForIdle()
        assertEquals(1, pager.currentPage)
        assertEquals(0, longClicks)
    }
}
