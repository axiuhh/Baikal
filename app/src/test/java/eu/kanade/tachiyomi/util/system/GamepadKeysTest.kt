package eu.kanade.tachiyomi.util.system

import android.app.Application
import android.view.KeyEvent
import androidx.test.core.app.ApplicationProvider
import eu.kanade.domain.controller.ControllerAction
import eu.kanade.domain.controller.ControllerBindings
import eu.kanade.domain.controller.ControllerPreferences
import eu.kanade.domain.controller.controllerKeyName
import eu.kanade.domain.controller.isBindableKey
import eu.kanade.tachiyomi.util.system.GamepadKeys.PlayerAction
import eu.kanade.tachiyomi.util.system.GamepadKeys.Shortcut
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import tachiyomi.core.common.preference.AndroidPreferenceStore

/** What a controller's buttons do, screen by screen. */
@RunWith(RobolectricTestRunner::class)
// The app ships Conscrypt for Android, which can't load on the JVM; nothing here needs TLS.
@ConscryptMode(ConscryptMode.Mode.OFF)
@Config(sdk = [34], application = Application::class)
class GamepadKeysTest {

    @After
    fun restoreBindings() {
        GamepadKeys.bindings = { ControllerBindings.Defaults }
    }

    @Before
    fun defaultBindings() {
        GamepadKeys.bindings = { ControllerBindings.Defaults }
    }

    private fun press(keyCode: Int, action: Int = KeyEvent.ACTION_DOWN, repeat: Int = 0) =
        KeyEvent(0L, 0L, action, keyCode, repeat)

    @Test
    fun `the reader reads shoulder buttons as pages and chapters`() {
        assertEquals(KeyEvent.KEYCODE_PAGE_UP, GamepadKeys.readerKeyFor(KeyEvent.KEYCODE_BUTTON_L1))
        assertEquals(KeyEvent.KEYCODE_PAGE_DOWN, GamepadKeys.readerKeyFor(KeyEvent.KEYCODE_BUTTON_R1))
        assertEquals(KeyEvent.KEYCODE_P, GamepadKeys.readerKeyFor(KeyEvent.KEYCODE_BUTTON_L2))
        assertEquals(KeyEvent.KEYCODE_N, GamepadKeys.readerKeyFor(KeyEvent.KEYCODE_BUTTON_R2))
        assertEquals(KeyEvent.KEYCODE_MENU, GamepadKeys.readerKeyFor(KeyEvent.KEYCODE_BUTTON_Y))
        // The d-pad is the reader's already.
        assertNull(GamepadKeys.readerKeyFor(KeyEvent.KEYCODE_DPAD_RIGHT))
    }

    @Test
    fun `a remapped key keeps its press and release`() {
        val up = GamepadKeys.forReader(press(KeyEvent.KEYCODE_BUTTON_R1, KeyEvent.ACTION_UP))
        assertEquals(KeyEvent.KEYCODE_PAGE_DOWN, up.keyCode)
        assertEquals(KeyEvent.ACTION_UP, up.action)
        val other = press(KeyEvent.KEYCODE_DPAD_LEFT)
        assertTrue(GamepadKeys.forReader(other) === other)
    }

    @Test
    fun `in the player, select gets around the controls and B leaves only with them up`() {
        // Controlling the video, controls hidden.
        assertEquals(PlayerAction.PlayPause, GamepadKeys.playerActionFor(KeyEvent.KEYCODE_BUTTON_A, false))
        assertEquals(PlayerAction.StartNavigating, GamepadKeys.playerActionFor(KeyEvent.KEYCODE_BUTTON_SELECT, false))
        assertEquals(PlayerAction.ToggleControls, GamepadKeys.playerActionFor(KeyEvent.KEYCODE_BUTTON_X, false))
        assertEquals(PlayerAction.NextEpisode, GamepadKeys.playerActionFor(KeyEvent.KEYCODE_BUTTON_R1, false))
        assertEquals(PlayerAction.SeekBack, GamepadKeys.playerActionFor(KeyEvent.KEYCODE_BUTTON_L2, false))
        // B with the controls hidden: nothing, and not back out of the episode either.
        assertEquals(PlayerAction.Ignore, GamepadKeys.playerActionFor(KeyEvent.KEYCODE_BUTTON_B, false))
        // Getting around the controls: the d-pad and A are theirs; select goes back to the video,
        // and B - controls up - leaves the episode.
        assertEquals(PlayerAction.StopNavigating, GamepadKeys.playerActionFor(KeyEvent.KEYCODE_BUTTON_SELECT, true))
        assertEquals(PlayerAction.ExitPlayer, GamepadKeys.playerActionFor(KeyEvent.KEYCODE_BUTTON_B, true))
        assertNull(GamepadKeys.playerActionFor(KeyEvent.KEYCODE_BUTTON_A, true))
        assertNull(GamepadKeys.playerActionFor(KeyEvent.KEYCODE_DPAD_LEFT, true))
        assertNull(GamepadKeys.playerActionFor(KeyEvent.KEYCODE_BUTTON_R1, true))
    }

    @Test
    fun `in the player, B or select close a sheet - More, tracks - before anything else`() {
        val b = GamepadKeys.playerActionFor(
            KeyEvent.KEYCODE_BUTTON_B,
            navigating = true,
            controlsShown = false,
            overlayOpen = true,
        )
        val select = GamepadKeys.playerActionFor(KeyEvent.KEYCODE_BUTTON_SELECT, true, false, overlayOpen = true)
        assertEquals(PlayerAction.CloseOverlay, b)
        assertEquals(PlayerAction.CloseOverlay, select)
        // The d-pad and A are the sheet's.
        assertNull(GamepadKeys.playerActionFor(KeyEvent.KEYCODE_DPAD_DOWN, true, false, overlayOpen = true))
        assertNull(GamepadKeys.playerActionFor(KeyEvent.KEYCODE_BUTTON_A, true, false, overlayOpen = true))
    }

    @Test
    fun `buttons do what they're bound to`() {
        // Next page on R2, next chapter on R1 - swapped from the defaults.
        GamepadKeys.bindings = {
            ControllerBindings { action ->
                when (action) {
                    ControllerAction.READER_NEXT_PAGE -> KeyEvent.KEYCODE_BUTTON_R2
                    ControllerAction.READER_NEXT_CHAPTER -> KeyEvent.KEYCODE_BUTTON_R1
                    ControllerAction.PLAYER_PLAY_PAUSE -> KeyEvent.KEYCODE_UNKNOWN
                    else -> action.defaultKey
                }
            }
        }
        assertEquals(KeyEvent.KEYCODE_PAGE_DOWN, GamepadKeys.readerKeyFor(KeyEvent.KEYCODE_BUTTON_R2))
        assertEquals(KeyEvent.KEYCODE_N, GamepadKeys.readerKeyFor(KeyEvent.KEYCODE_BUTTON_R1))
        // Unbound: A does nothing in the player.
        assertNull(GamepadKeys.playerActionFor(KeyEvent.KEYCODE_BUTTON_A, false))
    }

    @Test
    fun `binding a button already in use swaps the two`() {
        val preferences = ControllerPreferences(AndroidPreferenceStore(ApplicationProvider.getApplicationContext()))
        preferences.resetAll()
        // Next page onto L1 - previous page's button: previous page takes R1.
        preferences.bind(ControllerAction.READER_NEXT_PAGE, KeyEvent.KEYCODE_BUTTON_L1)
        assertEquals(KeyEvent.KEYCODE_BUTTON_L1, preferences.keyFor(ControllerAction.READER_NEXT_PAGE))
        assertEquals(KeyEvent.KEYCODE_BUTTON_R1, preferences.keyFor(ControllerAction.READER_PREVIOUS_PAGE))
        // Other sections keep L1 as they had it.
        assertEquals(KeyEvent.KEYCODE_BUTTON_L1, preferences.keyFor(ControllerAction.LIBRARY_PREVIOUS_CATEGORY))
        preferences.resetAll()
        assertEquals(KeyEvent.KEYCODE_BUTTON_R1, preferences.keyFor(ControllerAction.READER_NEXT_PAGE))
    }

    @Test
    fun `buttons read as printed on them`() {
        assertEquals("L1", controllerKeyName(KeyEvent.KEYCODE_BUTTON_L1))
        assertEquals("A", controllerKeyName(KeyEvent.KEYCODE_BUTTON_A))
        assertEquals("Select", controllerKeyName(KeyEvent.KEYCODE_BUTTON_SELECT))
        assertEquals("D-pad up", controllerKeyName(KeyEvent.KEYCODE_DPAD_UP))
        assertFalse(isBindableKey(KeyEvent.KEYCODE_DPAD_UP))
        assertTrue(isBindableKey(KeyEvent.KEYCODE_BUTTON_Y))
    }

    @Test
    fun `categories turn within the library's bounds`() {
        assertEquals(1, GamepadKeys.categoryTarget(Shortcut.NextCategory, 0, 3))
        assertNull(GamepadKeys.categoryTarget(Shortcut.NextCategory, 2, 3))
        assertNull(GamepadKeys.categoryTarget(Shortcut.PreviousCategory, 0, 3))
        assertNull(GamepadKeys.categoryTarget(Shortcut.NextTab, 0, 3))
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `a held shoulder button is one press`() = runTest(UnconfinedTestDispatcher()) {
        val received = mutableListOf<Shortcut>()
        val job = launch { GamepadKeys.shortcuts.toList(received) }
        assertTrue(GamepadKeys.dispatchShortcut(press(KeyEvent.KEYCODE_BUTTON_R1)))
        assertTrue(GamepadKeys.dispatchShortcut(press(KeyEvent.KEYCODE_BUTTON_R1, repeat = 1)))
        assertTrue(GamepadKeys.dispatchShortcut(press(KeyEvent.KEYCODE_BUTTON_R1, KeyEvent.ACTION_UP)))
        assertFalse(GamepadKeys.dispatchShortcut(press(KeyEvent.KEYCODE_DPAD_DOWN)))
        job.cancel()
        assertEquals(listOf(Shortcut.NextCategory), received)
    }
}
