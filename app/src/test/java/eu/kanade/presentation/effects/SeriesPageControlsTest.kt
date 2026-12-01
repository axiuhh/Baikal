package eu.kanade.presentation.effects

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.dp
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.presentation.effects.PixelChecks.drawn
import eu.kanade.presentation.entries.components.downIntoEntries
import eu.kanade.presentation.entries.manga.components.MangaInfoBox
import eu.kanade.presentation.theme.TachiyomiTheme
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
import tachiyomi.domain.entries.manga.model.Manga
import tachiyomi.presentation.core.components.material.ExtendedFloatingActionButton
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.addSingleton

/** A series' page, by finger and by controller. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// The app ships Conscrypt for Android, which can't load on the JVM; nothing here needs TLS.
@ConscryptMode(ConscryptMode.Mode.OFF)
@Config(sdk = [34], application = Application::class)
class SeriesPageControlsTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun setUp() {
        Injekt.addSingleton(UiPreferences(InMemoryPreferenceStore()))
    }

    @Test
    fun `the series' big cover tilts under a finger, as in the library`() {
        compose.setContent {
            // Dark: the placeholder cover and its glint stand apart there, as real covers do.
            TachiyomiTheme(darkPreview = true) {
                CompositionLocalProvider(LocalInspectionMode provides true, LocalIndication provides NoIndication) {
                    MangaInfoBox(
                        isTabletUi = true,
                        appBarPadding = 0.dp,
                        manga = Manga.create().copy(title = "Absolute Batman"),
                        sourceName = "BatCave",
                        isStubSource = false,
                        onCoverClick = {},
                        doSearch = { _, _ -> },
                    )
                }
            }
        }
        compose.mainClock.autoAdvance = false
        val cover = compose.onNodeWithContentDescription("Cover")
        // Where it rests: lifting, it grows a little past it.
        val rest = cover.fetchSemanticsNode().boundsInWindow
        val flat = compose.drawn("Cover", byDescription = true, at = rest)
        cover.performTouchInput { down(Offset(width * 0.9f, height * 0.12f)) }
        compose.mainClock.advanceTimeBy(300)
        val pressed = compose.drawn("Cover", byDescription = true, saveAs = "series-cover-tilted", at = rest)
        // The test's cover is a plain, pale placeholder: a fine tolerance sees its tilt and glint.
        val changed = PixelChecks.changedFraction(flat, pressed, tolerance = 0.01f)
        println("Series cover: ${"%.1f".format(changed * 100)}% changed under the finger")
        assertTrue("The cover should tilt under the finger (${changed * 100}%)", changed > 0.1f)

        cover.performTouchInput { up() }
        compose.mainClock.advanceTimeBy(2_000)
        val released = PixelChecks.changedFraction(
            flat,
            compose.drawn("Cover", byDescription = true, at = rest),
            tolerance = 0.01f,
        )
        assertTrue("It should spring back flat (${released * 100}%)", released < 0.02f)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `down from Start goes into the episodes, and on down them`() {
        lateinit var inputMode: InputModeManager
        compose.setContent {
            TachiyomiTheme {
                inputMode = LocalInputModeManager.current
                val list = rememberLazyListState()
                val firstEntry = remember { FocusRequester() }
                Box(Modifier.size(360.dp, 640.dp)) {
                    LazyColumn(state = list) {
                        // The series' details first - more than fits on the screen.
                        items(20) { Text("Detail $it", Modifier.height(60.dp)) }
                        items(10) { episode ->
                            Box(
                                Modifier
                                    .then(if (episode == 0) Modifier.focusRequester(firstEntry) else Modifier)
                                    .fillMaxWidth()
                                    .height(60.dp)
                                    .testTag("episode-$episode")
                                    .clickable {},
                            ) { Text("Episode ${episode + 1}") }
                        }
                    }
                    ExtendedFloatingActionButton(
                        text = { Text("Start") },
                        icon = {},
                        onClick = {},
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .testTag("start")
                            .downIntoEntries(
                                firstEntryIndex = { 20 },
                                scrollTo = { list.scrollToItem(it) },
                                firstEntry = firstEntry,
                            ),
                    )
                }
            }
        }
        // A controller's first press takes the app out of touch mode.
        compose.runOnUiThread { inputMode.requestInputMode(InputMode.Keyboard) }
        compose.onNodeWithTag("start").requestFocus()
        compose.onNodeWithTag("start").performKeyInput { pressKey(Key.DirectionDown) }
        compose.waitForIdle()
        compose.onNodeWithTag("episode-0").assertIsFocused()

        compose.onNodeWithTag("episode-0").performKeyInput { pressKey(Key.DirectionDown) }
        compose.waitForIdle()
        compose.onNodeWithTag("episode-1").assertIsFocused()
    }
}
