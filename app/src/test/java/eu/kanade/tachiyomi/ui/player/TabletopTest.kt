package eu.kanade.tachiyomi.ui.player

import android.app.Application
import android.graphics.Rect
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.window.layout.FoldingFeature
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.presentation.effects.PixelChecks
import eu.kanade.presentation.effects.PixelChecks.drawn
import eu.kanade.presentation.theme.TachiyomiTheme
import eu.kanade.tachiyomi.ui.player.controls.BackToControlsButton
import eu.kanade.tachiyomi.ui.player.controls.BottomRightPlayerControls
import eu.kanade.tachiyomi.ui.player.controls.SplitLights
import eu.kanade.tachiyomi.ui.player.controls.TabletopActions
import eu.kanade.tachiyomi.ui.player.controls.TabletopControls
import eu.kanade.tachiyomi.ui.player.controls.TabletopState
import eu.kanade.tachiyomi.ui.player.controls.components.SeekbarWithTimers
import eu.kanade.tachiyomi.ui.player.controls.rememberSplitLights
import eu.kanade.tachiyomi.ui.player.settings.PlayerPreferences
import kotlinx.collections.immutable.persistentListOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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
import tachiyomi.presentation.core.util.collectAsState
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.addSingleton

/**
 * Half folded like a laptop: the video on the top half, the controls on the bottom half. The screen
 * is a book-style foldable's inner screen held sideways, so the fold runs across the middle.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// The app ships Conscrypt for Android, which can't load on the JVM; nothing here needs TLS.
@ConscryptMode(ConscryptMode.Mode.OFF)
@Config(sdk = [34], application = Application::class, qualifiers = "w832dp-h750dp-land-xhdpi")
class TabletopTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun preferences() {
        // The theme reads the app's look; the player's own buttons, the player's preferences.
        Injekt.addSingleton(UiPreferences(InMemoryPreferenceStore()))
        Injekt.addSingleton(PlayerPreferences(InMemoryPreferenceStore()))
    }

    private fun fold(
        state: FoldingFeature.State,
        orientation: FoldingFeature.Orientation,
        bounds: Rect,
    ) = object : FoldingFeature {
        override val bounds = bounds
        override val isSeparating = state == FoldingFeature.State.HALF_OPENED
        override val occlusionType = FoldingFeature.OcclusionType.NONE
        override val orientation = orientation
        override val state = state
    }

    @Test
    fun `half open with the fold across splits at it`() {
        val split = tabletopSplit(
            listOf(
                fold(FoldingFeature.State.HALF_OPENED, FoldingFeature.Orientation.HORIZONTAL, Rect(0, 750, 1664, 760)),
            ),
        )
        assertEquals(TabletopSplit(hingeTop = 750, hingeBottom = 760), split)
    }

    @Test
    fun `flat, folded like a book, or no fold at all - no split`() {
        val flat = fold(FoldingFeature.State.FLAT, FoldingFeature.Orientation.HORIZONTAL, Rect(0, 750, 1664, 750))
        val book = fold(FoldingFeature.State.HALF_OPENED, FoldingFeature.Orientation.VERTICAL, Rect(832, 0, 832, 1500))
        val offTop = fold(FoldingFeature.State.HALF_OPENED, FoldingFeature.Orientation.HORIZONTAL, Rect(0, 0, 1664, 0))
        assertNull(tabletopSplit(listOf(flat)))
        assertNull(tabletopSplit(listOf(book)))
        assertNull(tabletopSplit(listOf(offTop)))
        assertNull(tabletopSplit(emptyList()))
    }

    @Test
    fun `the bottom half works the player, and the video gets the top half`() {
        val calls = mutableListOf<String>()
        compose.setContent {
            TachiyomiTheme {
                HalfFolded(hasPrevious = false, onCall = { calls += it })
            }
        }
        compose.onNodeWithText("Frieren: Beyond Journey's End").assertExists()
        compose.onNodeWithTag("tabletop_play_pause").performClick()
        compose.onNodeWithTag("tabletop_skip_back").performClick()
        compose.onNodeWithTag("tabletop_skip_ahead").performClick()
        compose.onNodeWithTag("tabletop_next").assertIsEnabled().performClick()
        compose.onNodeWithTag("tabletop_previous").assertIsNotEnabled()
        compose.onNodeWithTag("tabletop_subtitles").performClick()
        compose.onNodeWithTag("tabletop_speed").performClick()
        compose.onNodeWithTag("tabletop_lights").performClick()
        // Back, in tabletop mode: the library, below - the show playing on.
        compose.onNodeWithTag("tabletop_library").performClick()
        assertEquals(
            listOf("play", "skip back", "skip ahead", "next", "subtitles", "speed", "lights", "library"),
            calls,
        )

        // The controls start where the fold ends: none over the video.
        val video = compose.onNodeWithTag("video").fetchSemanticsNode().boundsInWindow
        val deck = compose.onNodeWithTag("tabletop_controls").fetchSemanticsNode().boundsInWindow
        assertTrue("controls under the video", deck.top >= video.bottom)
        assertEquals(750f, video.bottom, 1f)

        compose.drawn("tabletop_screen", saveAs = "tabletop-half-folded")
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp-port-xhdpi")
    fun `split by hand on a narrow screen, the rows split and all fit`() {
        val calls = mutableListOf<String>()
        compose.setContent {
            TachiyomiTheme {
                // The outer screen held upright, split in the middle.
                HalfFolded(hingePx = 891, controller = true, onCall = { calls += it })
            }
        }
        val deck = compose.onNodeWithTag("tabletop_controls").fetchSemanticsNode().boundsInWindow
        val tags = listOf(
            "tabletop_library", "tabletop_previous", "tabletop_play_pause", "tabletop_next", "tabletop_full_screen",
            "tabletop_subtitles", "tabletop_quality", "tabletop_speed", "tabletop_more", "tabletop_lights",
        )
        for (tag in tags) {
            val button = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInWindow
            assertTrue("$tag inside the bottom half", button.left >= deck.left && button.right <= deck.right)
            assertTrue("$tag inside the bottom half", button.top >= deck.top && button.bottom <= deck.bottom)
        }
        // Narrow, the controller's button is down in the strip with speed - and full size there too.
        val pad = compose.onNodeWithTag("tabletop_controller").fetchSemanticsNode().boundsInWindow
        val more = compose.onNodeWithTag("tabletop_more").fetchSemanticsNode().boundsInWindow
        assertEquals(more.width, pad.width, 1f)
        assertTrue("in the bottom half", pad.top >= deck.top && pad.bottom <= deck.bottom && pad.right <= deck.right)
        // Split by hand, full screen's the way back.
        compose.onNodeWithTag("tabletop_full_screen").performClick()
        assertEquals(listOf("full screen"), calls)

        compose.drawn("tabletop_screen", saveAs = "tabletop-split-narrow")
    }

    @Test
    fun `the split button sits with the player's buttons, and splits`() {
        var split = 0
        compose.setContent {
            TachiyomiTheme {
                BottomRightPlayerControls(
                    customButton = null,
                    customButtonTitle = "",
                    skipIntroButton = null,
                    onPressSkipIntroButton = {},
                    isPipAvailable = true,
                    onAspectClick = {},
                    onPipClick = {},
                    onSplitClick = { split++ },
                )
            }
        }
        compose.onNodeWithTag("player_split").performClick()
        assertEquals(1, split)
    }

    @Test
    fun `frosted off, the controls sit on plain black`() {
        compose.setContent {
            TachiyomiTheme {
                HalfFolded(frosted = false, onCall = {})
            }
        }
        compose.drawn("tabletop_screen", saveAs = "tabletop-black")
        // The corner of the bottom half, outside the glass: black.
        val corner = compose.drawn("tabletop_controls")[2, 2]
        assertTrue("plain black", corner.red < 0.02f && corner.green < 0.02f && corner.blue < 0.02f)
    }

    @Test
    fun `browsing below the player, the little remote goes back to its controls`() {
        var back = 0
        compose.setContent {
            TachiyomiTheme {
                BackToControlsButton(onClick = { back++ })
            }
        }
        compose.onNodeWithTag("back_to_controls").performClick()
        assertEquals(1, back)
    }

    @Test
    fun `the light switch changes this viewing, not the setting`() {
        val preferences = PlayerPreferences(InMemoryPreferenceStore())
        lateinit var lights: SplitLights
        compose.setContent {
            val byDefault by preferences.tabletopFrosted().collectAsState()
            lights = rememberSplitLights(byDefault)
        }
        assertTrue("frosted, as Settings has it", lights.frosted)
        compose.runOnIdle { lights.flip() }
        assertFalse("dark, switched", lights.frosted)
        assertTrue("Settings untouched", preferences.tabletopFrosted().get())
        compose.runOnIdle { lights.flip() }
        assertTrue("frosted again", lights.frosted)
    }

    @Test
    fun `the lights stay below the fold - none on the video`() {
        compose.setContent {
            TachiyomiTheme {
                HalfFolded(videoColor = Color.Black, onCall = {})
            }
        }
        compose.drawn("tabletop_screen", saveAs = "tabletop-lights-contained")
        // Right above the controls, where the glows reached up over the video: still the video's black.
        val video = compose.drawn("video")
        val edge = PixelChecks.run { video.meanBrightness(top = video.height - 40) }
        assertTrue("no glow on the video ($edge)", edge < 0.01f)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `a controller gets around the controls - and past the seek bar`() {
        val play = FocusRequester()
        lateinit var inputMode: InputModeManager
        compose.setContent {
            inputMode = LocalInputModeManager.current
            TachiyomiTheme {
                HalfFolded(onCall = {}, playFocus = play, controller = true)
            }
        }
        // A controller's buttons put the app in keyboard mode - where buttons take focus - as here.
        compose.runOnIdle {
            inputMode.requestInputMode(InputMode.Keyboard)
            play.requestFocus()
        }
        compose.onNodeWithTag("tabletop_play_pause").assertIsFocused()
        compose.onRoot().performKeyInput { pressKey(Key.DirectionRight) }
        compose.onNodeWithTag("tabletop_skip_ahead").assertIsFocused()
        compose.onRoot().performKeyInput { pressKey(Key.DirectionLeft) }
        compose.onRoot().performKeyInput { pressKey(Key.DirectionLeft) }
        compose.onNodeWithTag("tabletop_skip_back").assertIsFocused()
        // Up, from the buttons along the bottom: over the seek bar to the row at the top.
        compose.onRoot().performKeyInput { pressKey(Key.DirectionUp) }
        val top =
            listOf("tabletop_library", "tabletop_title", "tabletop_lights", "tabletop_pip", "tabletop_full_screen")
        assertTrue(
            "up lands on the top row",
            top.any { tag ->
                compose.onNodeWithTag(tag).fetchSemanticsNode().config.getOrNull(SemanticsProperties.Focused) ==
                    true
            },
        )
        // The controller's own button is there, for what its buttons do - as big as the others.
        val pad = compose.onNodeWithTag("tabletop_controller").fetchSemanticsNode().boundsInWindow
        val lights = compose.onNodeWithTag("tabletop_lights").fetchSemanticsNode().boundsInWindow
        assertEquals(lights.width, pad.width, 1f)
        assertEquals(lights.height, pad.height, 1f)
        compose.drawn("tabletop_screen", saveAs = "tabletop-controller")
    }

    @Test
    @Config(qualifiers = "w656dp-h868dp-port-xhdpi")
    fun `on the inner screen held upright, nothing's squeezed - the controller's button included`() {
        compose.setContent {
            TachiyomiTheme {
                HalfFolded(hingePx = 868, controller = true, onCall = {})
            }
        }
        val full = compose.onNodeWithTag("tabletop_lights").fetchSemanticsNode().boundsInWindow.width
        for (tag in listOf("tabletop_controller", "tabletop_aspect", "tabletop_more", "tabletop_subtitles")) {
            val width = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInWindow.width
            assertEquals("$tag full size", full, width, 1f)
        }
        compose.drawn("tabletop_screen", saveAs = "tabletop-inner-upright")
    }

    @Test
    fun `locked, the bottom half only unlocks`() {
        var unlocked = false
        compose.setContent {
            TachiyomiTheme {
                HalfFolded(locked = true, onCall = { if (it == "unlock") unlocked = true })
            }
        }
        compose.onNodeWithTag("tabletop_play_pause").assertDoesNotExist()
        compose.onNodeWithTag("tabletop_unlock").performClick()
        assertTrue(unlocked)
    }

    /** The whole screen half folded: a stand-in for the video above the fold, the controls below it. */
    @androidx.compose.runtime.Composable
    private fun HalfFolded(
        paused: Boolean = true,
        hasPrevious: Boolean = true,
        locked: Boolean = false,
        frosted: Boolean = true,
        hingePx: Int = 750,
        videoColor: Color? = null,
        playFocus: FocusRequester? = null,
        controller: Boolean = false,
        onCall: (String) -> Unit,
    ) {
        val hinge = with(LocalDensity.current) { hingePx.toDp() }
        CompositionLocalProvider(LocalContentColor provides Color.White) {
            Column(Modifier.fillMaxSize().background(Color.Black).testTag("tabletop_screen")) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(hinge)
                        .then(
                            if (videoColor != null) {
                                Modifier.background(videoColor)
                            } else {
                                Modifier.background(Brush.linearGradient(listOf(Color(0xFF2E5E4E), Color(0xFF6A8F5A))))
                            },
                        )
                        .testTag("video"),
                ) {
                    if (videoColor == null) Text("Video", color = Color.White.copy(alpha = 0.6f))
                }
                TabletopControls(
                    state = TabletopState(
                        animeTitle = "Frieren: Beyond Journey's End",
                        mediaTitle = "Episode 8: Frieren the Slayer",
                        paused = paused,
                        hasPrevious = hasPrevious,
                        hasNext = true,
                        locked = locked,
                        pipAvailable = true,
                        frosted = frosted,
                        controller = controller,
                    ),
                    actions = TabletopActions(
                        onBack = { onCall("library") },
                        onTitleClick = { onCall("episodes") },
                        onPlayPause = { onCall("play") },
                        onSkipBack = { onCall("skip back") },
                        onSkipAhead = { onCall("skip ahead") },
                        onPrevious = { onCall("previous") },
                        onNext = { onCall("next") },
                        onUnlock = { onCall("unlock") },
                        onSubtitles = { onCall("subtitles") },
                        onSpeed = { onCall("speed") },
                        onFullScreen = { onCall("full screen") },
                        onLightSwitch = { onCall("lights") },
                    ),
                    seekbar = {
                        SeekbarWithTimers(
                            playerPosition = 664f,
                            seekPosition = 664f,
                            isGestureSeeking = false,
                            isSeeking = false,
                            duration = 1469f,
                            readAheadValue = 760f,
                            onValueChange = {},
                            onValueChangeFinished = {},
                            timersInverted = Pair(false, false),
                            positionTimerOnClick = {},
                            durationTimerOnCLick = {},
                            chapters = persistentListOf(),
                        )
                    },
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    playFocus = playFocus,
                )
            }
        }
    }
}
