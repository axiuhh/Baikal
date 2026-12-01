package eu.kanade.presentation.effects

import android.app.Application
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.domain.ui.model.LocalBaikalEffects
import eu.kanade.presentation.effects.PixelChecks.drawn
import eu.kanade.presentation.library.components.BAIKAL_SEAL
import eu.kanade.presentation.library.components.BAIKAL_SEAL_DELIGHTED
import eu.kanade.presentation.library.components.LibraryToolbar
import eu.kanade.presentation.library.components.LibraryToolbarTitle
import eu.kanade.presentation.library.components.LocalNerpaToday
import eu.kanade.presentation.library.components.NERPA_ASLEEP
import eu.kanade.presentation.library.components.NERPA_NAP_AFTER_MS
import eu.kanade.presentation.library.components.NERPA_STARRY
import eu.kanade.presentation.library.components.NerpaHat
import eu.kanade.presentation.library.components.NerpaRefreshIndicator
import eu.kanade.presentation.library.components.NerpaSadFaces
import eu.kanade.presentation.library.components.NerpaWatch
import eu.kanade.presentation.library.components.easterSunday
import eu.kanade.presentation.library.components.nerpaFeeding
import eu.kanade.presentation.library.components.nerpaHatOn
import eu.kanade.presentation.more.settings.screen.about.AboutScreen
import eu.kanade.presentation.more.settings.screen.about.SealWave
import eu.kanade.presentation.reader.PageIndicatorText
import eu.kanade.presentation.theme.TachiyomiTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import org.robolectric.annotation.GraphicsMode
import tachiyomi.core.common.preference.InMemoryPreferenceStore
import tachiyomi.presentation.core.components.material.PullRefresh
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.addSingleton
import uy.kohesive.injekt.api.get
import java.time.Duration
import java.time.LocalDate
import kotlin.math.abs

/** What tells Baikal apart: the seal by the library's name, and its name on the version. */
@RunWith(RobolectricTestRunner::class)
// The app ships Conscrypt for Android, which can't load on the JVM; nothing here needs TLS.
@ConscryptMode(ConscryptMode.Mode.OFF)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class)
class BaikalMarksTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun setUp() {
        // A fresh install: every preference at its default.
        Injekt.addSingleton(UiPreferences(InMemoryPreferenceStore()))
    }

    private var title by mutableStateOf("Anime")
    private var width by mutableStateOf(360.dp)
    private var sealTaps = 0

    private var today by mutableStateOf(LocalDate.of(2026, 11, 29))

    private fun showToolbar() {
        compose.setContent {
            TachiyomiTheme {
                // Room above the bar, as the status bar gives it: for seeing all of a roll.
                Box(Modifier.width(width).padding(top = 60.dp)) {
                    val effects = LocalBaikalEffects.current
                    CompositionLocalProvider(
                        LocalBaikalEffects provides effects,
                        LocalNerpaToday provides today.let { day -> { day } },
                        LocalIndication provides NoIndication,
                    ) {
                        LibraryToolbar(
                            hasActiveFilters = false,
                            selectedCount = 0,
                            title = LibraryToolbarTitle(title, 12),
                            onClickUnselectAll = {},
                            onClickSelectAll = {},
                            onClickInvertSelection = {},
                            onClickFilter = {},
                            onClickRefresh = {},
                            onClickGlobalUpdate = {},
                            onClickOpenRandomEntry = {},
                            searchQuery = null,
                            onSearchQueryChange = {},
                            scrollBehavior = null,
                            onClickSeal = { sealTaps++ },
                        )
                    }
                }
            }
        }
    }

    @Test
    fun `the seal sits beside the library's name by default`() {
        showToolbar()
        compose.onNodeWithText("Anime").assertIsDisplayed()
        compose.onNodeWithText(BAIKAL_SEAL).assertIsDisplayed()
    }

    @Test
    fun `the seal sits right beside search - whatever the name, however wide the screen`() {
        showToolbar()
        fun gap(): Float {
            compose.waitForIdle()
            val seal = compose.onNodeWithTag("library_seal").getBoundsInRoot()
            val search = compose.onNodeWithContentDescription("Search").getBoundsInRoot()
            assertTrue("The seal should be left of search", seal.right <= search.left)
            return (search.left - seal.right).value
        }
        val phone = gap()
        title = "Manga library with a much longer name"
        val longName = gap()
        width = 900.dp
        val unfolded = gap()
        println("Seal gap to search: phone $phone, long name $longName, unfolded $unfolded (dp)")
        assertTrue("The seal should sit just left of search ($phone dp)", phone < 16f)
        assertEquals("A longer name shouldn't move it", phone, longName, 0.5f)
        assertEquals("A wider screen shouldn't move it from search", phone, unfolded, 0.5f)
    }

    @Test
    fun `the about page has the seal waving`() {
        compose.setContent { TachiyomiTheme { SealWave() } }
        compose.waitForIdle()
        compose.onNodeWithTag("seal_wave").assertIsDisplayed()
        // The seal itself, not an empty box: its colours vary across the picture. It loads in the
        // background, so give it a moment.
        fun samples(): Set<Color> {
            val image = compose.drawn("seal_wave", saveAs = "about-seal")
            return (1..9).map { image[image.width * it / 10, image.height / 2] }.toSet()
        }
        var samples = samples()
        repeat(40) {
            if (samples.size > 3) return@repeat
            Thread.sleep(50)
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(50))
            samples = samples()
        }
        println("About seal: ${samples.size} distinct colours across the middle")
        assertTrue("The seal should be drawn (${samples.size} colours)", samples.size > 3)
    }

    @Test
    fun `the version names the app`() {
        val version = AboutScreen.getVersionName(withBuildDate = false)
        println("Version: $version")
        assertTrue("\"$version\" should start with Baikal", version.startsWith("Baikal "))
    }

    @Test
    fun `tapping the seal resumes, and holding it has it roll over delighted`() {
        showToolbar()
        compose.onNodeWithTag("library_seal").performClick()
        compose.waitForIdle()
        assertEquals("A tap picks up where you left off", 1, sealTaps)
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag("library_seal").performTouchInput { longClick() }
        compose.mainClock.advanceTimeBy(300)
        compose.onNodeWithText(BAIKAL_SEAL_DELIGHTED).assertExists()
        assertEquals("A hold isn't a tap", 1, sealTaps)
        compose.mainClock.advanceTimeBy(2_000)
        compose.onNodeWithText(BAIKAL_SEAL).assertExists()
    }

    /** Nerpa's ink: pixels unlike the bar behind it, in a box [reach] around its middle at rest. */
    private fun ink(rest: Rect, reach: Float, saveAs: String? = null): Int {
        val box = Rect(rest.center.x - reach, rest.center.y - reach, rest.center.x + reach, rest.center.y + reach)
        val image = compose.drawn("library_seal", saveAs = saveAs, at = box)
        val background = image[0, image.height - 1]
        var count = 0
        for (x in 0 until image.width) {
            for (y in 0 until image.height) {
                val c = image[x, y]
                val diff = abs(c.red - background.red) + abs(c.green - background.green) + abs(c.blue - background.blue)
                if (diff > 0.25f) count++
            }
        }
        return count
    }

    @Test
    fun `Nerpa's roll shows all of it, all the way round`() {
        showToolbar()
        compose.waitForIdle()
        val rest = compose.onNodeWithTag("library_seal").fetchSemanticsNode().boundsInWindow
        val reach = rest.width * 0.75f
        val still = ink(rest, reach, saveAs = "nerpa-still")
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag("library_seal").performTouchInput { longClick() }
        val fractions = (1..12).map { step ->
            compose.mainClock.advanceTimeBy(50)
            ink(rest, reach, saveAs = if (step == 3) "nerpa-rolling" else null).toFloat() / still
        }
        println("Nerpa's ink while rolling, against still: ${fractions.joinToString { "%.2f".format(it) }}")
        // Turned on its side it's a little smaller, so as not to roll out of the bar - but never cut off.
        assertTrue("All of Nerpa should show as it rolls (${fractions.min()})", fractions.min() > 0.5f)
    }

    @Test
    fun `left alone, Nerpa dozes off - and wakes when touched`() {
        showToolbar()
        compose.mainClock.autoAdvance = false
        compose.runOnUiThread { NerpaWatch.poke() }
        compose.mainClock.advanceTimeBy(5_000)
        compose.onNodeWithText(BAIKAL_SEAL).assertExists()
        val rest = compose.onNodeWithTag("library_seal").fetchSemanticsNode().boundsInWindow
        val awake = ink(rest, rest.width * 0.75f)
        compose.mainClock.advanceTimeBy(NERPA_NAP_AFTER_MS)
        compose.onNodeWithText(NERPA_ASLEEP).assertExists()
        compose.mainClock.advanceTimeBy(600)
        val asleep = ink(rest, rest.width * 0.75f, saveAs = "nerpa-asleep")
        println("Nerpa's ink awake $awake, asleep with its zzz $asleep")
        assertTrue("The zzz should show over a sleeping Nerpa", asleep > awake)
        compose.runOnUiThread { NerpaWatch.poke() }
        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithText(BAIKAL_SEAL).assertExists()
    }

    @Test
    fun `Nerpa wears a Santa hat for Christmas, and none on other days`() {
        showToolbar()
        fun redAbove(day: LocalDate, saveAs: String): Int {
            today = day
            compose.waitForIdle()
            val rest = compose.onNodeWithTag("library_seal").fetchSemanticsNode().boundsInWindow
            val image = compose.drawn(
                "library_seal",
                saveAs = saveAs,
                at = Rect(rest.left, rest.top - rest.height, rest.right, rest.bottom),
            )
            var red = 0
            for (x in 0 until image.width) {
                for (y in 0 until image.height) {
                    val c = image[x, y]
                    if (c.red > 0.6f && c.green < 0.35f && c.blue < 0.35f) red++
                }
            }
            return red
        }
        redAbove(LocalDate.of(2026, 4, 5), "nerpa-bunny")
        val christmas = redAbove(LocalDate.of(2026, 12, 20), "nerpa-santa")
        val ordinary = redAbove(LocalDate.of(2026, 11, 29), "nerpa-plain")
        println("Red over Nerpa: Christmas $christmas, an ordinary day $ordinary")
        assertTrue("A Santa hat at Christmas", christmas > 20)
        assertEquals("No hat on an ordinary day", 0, ordinary)
        assertEquals(NerpaHat.WITCH, nerpaHatOn(LocalDate.of(2026, 10, 31)))
        // Easter moves: bunny ears from Palm Sunday to Easter Monday.
        assertEquals(LocalDate.of(2026, 4, 5), easterSunday(2026))
        assertEquals(LocalDate.of(2027, 3, 28), easterSunday(2027))
        assertEquals(LocalDate.of(2025, 4, 20), easterSunday(2025))
        assertEquals(NerpaHat.BUNNY, nerpaHatOn(LocalDate.of(2026, 4, 5)))
        assertEquals(NerpaHat.BUNNY, nerpaHatOn(LocalDate.of(2026, 3, 29)))
        assertEquals(NerpaHat.BUNNY, nerpaHatOn(LocalDate.of(2026, 4, 6)))
        assertEquals(null, nerpaHatOn(LocalDate.of(2026, 4, 7)))
        assertEquals(NerpaHat.PARTY, nerpaHatOn(LocalDate.of(2027, 1, 1)))
    }

    @Test
    fun `a search that finds nothing has Nerpa sad`() {
        compose.setContent {
            TachiyomiTheme { EmptyScreen(message = "No results found", face = NerpaSadFaces.first()) }
        }
        compose.onNodeWithText(NerpaSadFaces.first()).assertIsDisplayed()
    }

    @Test
    fun `pulling the library down is a fish - let go, it's tossed to Nerpa, who gets stars in its eyes`() {
        var refreshes = 0
        var refreshing by mutableStateOf(false)
        compose.setContent {
            TachiyomiTheme {
                CompositionLocalProvider(LocalIndication provides NoIndication) {
                    Column(Modifier.fillMaxSize().nerpaFeeding()) {
                        LibraryToolbar(
                            hasActiveFilters = false,
                            selectedCount = 0,
                            title = LibraryToolbarTitle("Manga", 12),
                            onClickUnselectAll = {},
                            onClickSelectAll = {},
                            onClickInvertSelection = {},
                            onClickFilter = {},
                            onClickRefresh = {},
                            onClickGlobalUpdate = {},
                            onClickOpenRandomEntry = {},
                            searchQuery = null,
                            onSearchQueryChange = {},
                            scrollBehavior = null,
                        )
                        PullRefresh(
                            refreshing = refreshing,
                            enabled = true,
                            onRefresh = {
                                refreshes++
                                refreshing = true
                            },
                            indicator = { NerpaRefreshIndicator(it, refreshing) },
                        ) {
                            LazyColumn(Modifier.fillMaxSize().testTag("list")) {
                                items(30) { Text("Series $it", Modifier.height(56.dp)) }
                            }
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag("list").performTouchInput {
            down(Offset(centerX, 40f))
            moveBy(Offset(0f, 150f))
            moveBy(Offset(0f, 150f))
        }
        compose.mainClock.advanceTimeBy(100)
        val fish = compose.drawn("nerpa_refresh", saveAs = "fish-pulled")
        val blue = (0 until fish.width).sumOf { x ->
            (0 until fish.height).count { y -> fish[x, y].let { it.blue > 0.7f && it.red < 0.6f } }
        }
        println("Fish in the pill: $blue blue pixels")
        assertTrue("A fish while it's pulled", blue > 20)
        compose.onNodeWithTag("list").performTouchInput { up() }
        compose.mainClock.advanceTimeBy(250)
        val root = compose.onRoot().fetchSemanticsNode().boundsInWindow
        compose.drawn("library_seal", saveAs = "fish-flying", at = root)
        compose.mainClock.advanceTimeBy(600)
        assertEquals("Let go past the line, it refreshes", 1, refreshes)
        compose.onNodeWithText(NERPA_STARRY).assertExists()
        // The refresh done, the pill slides back up - with no fish in it: Nerpa ate it.
        refreshing = false
        val blueAfter = (1..6).maxOf {
            compose.mainClock.advanceTimeBy(50)
            val pill = compose.drawn("nerpa_refresh")
            (0 until pill.width).sumOf { x ->
                (0 until pill.height).count { y -> pill[x, y].let { it.blue > 0.7f && it.red < 0.6f } }
            }
        }
        println("Fish showing as the pill goes back up: $blueAfter blue pixels")
        assertTrue("No fish going back up after it's eaten", blueAfter < 5)
        compose.mainClock.advanceTimeBy(2_000)
        compose.onNodeWithText(BAIKAL_SEAL).assertExists()
    }
}
