package eu.kanade.tachiyomi.ui.player.cast

import android.app.Application
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.presentation.theme.TachiyomiTheme
import eu.kanade.tachiyomi.util.system.GamepadKeys.PlayerAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import tachiyomi.core.common.preference.InMemoryPreferenceStore
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.addSingleton

/** While casting, the phone's the remote. */
@RunWith(RobolectricTestRunner::class)
// The app ships Conscrypt for Android, which can't load on the JVM; nothing here needs TLS.
@ConscryptMode(ConscryptMode.Mode.OFF)
@Config(sdk = [34], application = Application::class)
class CastingScreenTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `it says where it's playing and how far in, and stops`() {
        Injekt.addSingleton(UiPreferences(InMemoryPreferenceStore()))
        var stopped = false
        compose.setContent {
            TachiyomiTheme {
                CastingScreen(
                    CastState.Casting(
                        "Living Room TV",
                        "Episode 3",
                        playing = true,
                        positionMs = 65_000,
                        durationMs = 1_440_000,
                        loading = false,
                    ),
                    onStop = { stopped = true },
                )
            }
        }
        compose.onNodeWithText("Playing on Living Room TV").assertExists()
        compose.onNodeWithText("Episode 3").assertExists()
        compose.onNodeWithText("1:05").assertExists()
        compose.onNodeWithText("24:00").assertExists()
        compose.onNodeWithText("Stop casting").performClick()
        assertTrue(stopped)
    }

    @Test
    fun `when the TV can't play it, it says why, with another go`() {
        Injekt.addSingleton(UiPreferences(InMemoryPreferenceStore()))
        compose.setContent {
            TachiyomiTheme {
                CastingScreen(
                    CastState.Casting(
                        "Vizio",
                        "Episode 3",
                        false,
                        0,
                        0,
                        loading = false,
                        error = "The TV couldn't reach your phone.",
                    ),
                    onStop = {},
                )
            }
        }
        compose.onNodeWithText("The TV couldn't reach your phone.").assertExists()
        compose.onNodeWithText("Try again").assertExists()
    }

    @Test
    fun `subtitles, quality and source, and the episodes either side, from the phone`() {
        Injekt.addSingleton(UiPreferences(InMemoryPreferenceStore()))
        var picked: CastQuality? = null
        var next = 0
        val qualities = listOf(
            CastQuality(0, 0, "Vidstream · 1080p", selected = true),
            CastQuality(1, 0, "Backup · 720p", selected = false),
        )
        compose.setContent {
            TachiyomiTheme {
                CastingScreen(
                    CastState.Casting(
                        "Vizio",
                        "Episode 3",
                        playing = true,
                        positionMs = 0,
                        durationMs = 1_000,
                        loading = false,
                        subtitles = listOf(CastTrack(1, "Arabic"), CastTrack(2, "English")),
                        activeTracks = setOf(2),
                    ),
                    onStop = {},
                    extras = CastExtras(qualities = qualities, onQuality = {
                        picked = it
                    }, hasNext = true, onNext = { next++ }),
                )
            }
        }
        compose.onNodeWithContentDescription("Subtitles").performScrollTo().performClick()
        compose.onNodeWithText("Arabic").assertExists()
        compose.onNodeWithText("English").assertExists()
        compose.onNodeWithText("Cancel").performClick()
        compose.onNodeWithContentDescription("Quality").performScrollTo().performClick()
        compose.onNodeWithText("Backup · 720p").performClick()
        assertEquals(qualities[1], picked)
        compose.onNodeWithContentDescription("Next episode").performScrollTo().performClick()
        assertEquals(1, next)
    }

    @Test
    fun `the subtitles' style on the TV, changed from the phone with a preview`() {
        Injekt.addSingleton(UiPreferences(InMemoryPreferenceStore()))
        var style by mutableStateOf(CastSubtitleStyle())
        compose.setContent {
            TachiyomiTheme {
                CastingScreen(
                    CastState.Casting("Vizio", "Episode 3", true, 0, 1_000, loading = false, subtitleStyle = style),
                    onStop = {},
                    extras = CastExtras(onSubtitleStyle = { style = it }),
                )
            }
        }
        compose.onNodeWithContentDescription("Subtitle style").performScrollTo().performClick()
        compose.onNodeWithTag("cast_subtitle_preview").assertExists()
        compose.onNodeWithText("Serif").performScrollTo().performClick()
        assertEquals(CastSubtitleStyle.Font.SERIF, style.font)
        compose.onNodeWithContentDescription("Yellow").performScrollTo().performClick()
        assertEquals(CastSubtitleStyle.TextColor.YELLOW, style.textColor)
        compose.onNodeWithText("Drop shadow").performScrollTo().performClick()
        assertEquals(CastSubtitleStyle.Edge.SHADOW, style.edge)
        // Each change kept the others.
        assertEquals(CastSubtitleStyle.Font.SERIF, style.font)
        // No box behind them, unless asked for.
        assertEquals(0, style.backgroundOpacity)
    }

    @Test
    fun `the remote turns with the phone, or locks in portrait`() {
        Injekt.addSingleton(UiPreferences(InMemoryPreferenceStore()))
        var locked = false
        compose.setContent {
            TachiyomiTheme {
                CastingScreen(
                    CastState.Casting("Vizio", "Episode 3", true, 0, 1_000, loading = false),
                    onStop = {},
                    extras = CastExtras(portraitLocked = locked, onPortraitLock = { locked = it }),
                )
            }
        }
        compose.onNodeWithContentDescription("Lock in portrait").performClick()
        assertTrue(locked)
    }

    @Test
    fun `back goes out to the episodes, the TV still playing`() {
        Injekt.addSingleton(UiPreferences(InMemoryPreferenceStore()))
        var back = false
        compose.setContent {
            TachiyomiTheme {
                CastingScreen(
                    CastState.Casting("Vizio", "Episode 3", true, 0, 1_000, loading = false),
                    onStop = {},
                    extras = CastExtras(onBack = { back = true }, seriesTitle = "Frieren"),
                )
            }
        }
        compose.onNodeWithText("Frieren").assertExists()
        compose.onNodeWithTag("cast_remote").assertExists()
        compose.onNodeWithContentDescription("Back to the episodes. The TV keeps playing").performClick()
        assertTrue(back)
    }

    @Test
    fun `sideways on a small phone, stop casting is still in reach`() {
        Injekt.addSingleton(UiPreferences(InMemoryPreferenceStore()))
        compose.setContent {
            TachiyomiTheme {
                androidx.compose.foundation.layout.Box(
                    androidx.compose.ui.Modifier.size(width = 640.dp, height = 320.dp),
                ) {
                    CastingScreen(
                        CastState.Casting("Vizio", "Episode 3", true, 0, 1_000, loading = false),
                        onStop = {},
                    )
                }
            }
        }
        compose.onNodeWithText("Stop casting").assertIsDisplayed()
    }

    @Test
    fun `the lights take their colors from the cover - bright enough to glow`() {
        // A cover dark red at the top, dull green in the middle, near-black blue at the bottom.
        val width = 4
        val height = 6
        val pixels = IntArray(width * height) { i ->
            when (i / width / 2) {
                0 -> 0xFF400000.toInt()
                1 -> 0xFF304030.toInt()
                else -> 0xFF000010.toInt()
            }
        }
        val colors = ambientColors(pixels, width, height)
        assertEquals(3, colors.size)
        val hsl = colors.map { c ->
            FloatArray(3).also { androidx.core.graphics.ColorUtils.colorToHSL(c, it) }
        }
        assertEquals("Red stays red", 0f, hsl[0][0], 1f)
        assertEquals("Green stays green", 120f, hsl[1][0], 1f)
        assertEquals("Blue stays blue", 240f, hsl[2][0], 1f)
        assertTrue("Lit enough to glow", hsl.all { it[2] >= 0.41f })
    }

    @Test
    fun `a controller is the TV's remote`() {
        fun key(code: Int, navigating: Boolean = false, bound: PlayerAction? = null) =
            castKeyFor(code, navigating, bound)
        assertEquals(CastKey.PlayPause, key(KeyEvent.KEYCODE_BUTTON_A, bound = PlayerAction.PlayPause))
        assertEquals(CastKey.SeekBack, key(KeyEvent.KEYCODE_DPAD_LEFT))
        assertEquals(CastKey.SeekForward, key(KeyEvent.KEYCODE_DPAD_RIGHT))
        assertEquals(CastKey.VolumeUp, key(KeyEvent.KEYCODE_DPAD_UP))
        assertEquals(CastKey.VolumeDown, key(KeyEvent.KEYCODE_DPAD_DOWN))
        assertEquals(CastKey.NextEpisode, key(KeyEvent.KEYCODE_BUTTON_R1, bound = PlayerAction.NextEpisode))
        assertEquals(CastKey.StartNavigating, key(KeyEvent.KEYCODE_BUTTON_SELECT, bound = PlayerAction.StartNavigating))
        // B, and any button not for the TV, is taken and does nothing: nothing's backed out of.
        assertEquals(CastKey.Ignore, key(KeyEvent.KEYCODE_BUTTON_B))
        assertEquals(CastKey.Ignore, key(KeyEvent.KEYCODE_BUTTON_Y))
        assertEquals(CastKey.PlayPause, key(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE))
        // On the remote's buttons, the d-pad and A are theirs; B steps off them.
        assertEquals(null, key(KeyEvent.KEYCODE_DPAD_LEFT, navigating = true))
        assertEquals(CastKey.StopNavigating, key(KeyEvent.KEYCODE_BUTTON_B, navigating = true))
        assertEquals(
            CastKey.StopNavigating,
            key(KeyEvent.KEYCODE_BUTTON_SELECT, navigating = true, bound = PlayerAction.StopNavigating),
        )
        assertTrue(CastKey.SeekForward.repeats())
        assertTrue(!CastKey.PlayPause.repeats())
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `on the buttons with a controller, the back button can be reached`() {
        Injekt.addSingleton(UiPreferences(InMemoryPreferenceStore()))
        var back = false
        compose.setContent {
            TachiyomiTheme {
                CastingScreen(
                    CastState.Casting("Vizio", "Episode 3", true, 60_000, 1_440_000, loading = false),
                    onStop = {},
                    extras = CastExtras(onBack = { back = true }, navigating = true),
                )
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("cast_play").assertIsFocused()
        // Up, out of the remote, past the seek bar to the top bar; then along it to the left.
        repeat(4) { compose.onRoot().performKeyInput { pressKey(Key.DirectionUp) } }
        repeat(4) { compose.onRoot().performKeyInput { pressKey(Key.DirectionLeft) } }
        compose.onNodeWithTag("cast_back").assertIsFocused()
        compose.onRoot().performKeyInput { pressKey(Key.DirectionCenter) }
        assertTrue(back)
    }
}
