package eu.kanade.tachiyomi.util.system

import android.view.KeyEvent
import eu.kanade.domain.controller.ControllerAction
import eu.kanade.domain.controller.ControllerBindings
import eu.kanade.domain.controller.ControllerPreferences
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

/*
 * Controllers - Android handhelds and gamepads. Android already moves focus with the d-pad and
 * stick, and falls back from A to select and from B to back; the rest is bound in Settings >
 * Controller (see ControllerAction for what each button does out of the box).
 */
object GamepadKeys {

    /** The bindings in use: Settings > Controller's, or the defaults where there are none (tests). */
    var bindings: () -> ControllerBindings = {
        runCatching { Injekt.get<ControllerPreferences>() }.getOrDefault(ControllerBindings.Defaults)
    }

    private fun actionFor(keyCode: Int, among: List<ControllerAction>): ControllerAction? {
        if (keyCode == KeyEvent.KEYCODE_UNKNOWN) return null
        val bound = bindings()
        return among.firstOrNull { bound.keyFor(it) == keyCode }
    }

    // Library and home

    /** What a bound button does in the library and its tabs. */
    enum class Shortcut { PreviousCategory, NextCategory, PreviousTab, NextTab }

    private val libraryActions = mapOf(
        ControllerAction.LIBRARY_PREVIOUS_CATEGORY to Shortcut.PreviousCategory,
        ControllerAction.LIBRARY_NEXT_CATEGORY to Shortcut.NextCategory,
        ControllerAction.LIBRARY_PREVIOUS_TAB to Shortcut.PreviousTab,
        ControllerAction.LIBRARY_NEXT_TAB to Shortcut.NextTab,
    )

    fun shortcutFor(keyCode: Int): Shortcut? = actionFor(
        keyCode,
        libraryActions.keys.toList(),
    )?.let(libraryActions::get)

    private val _shortcuts = MutableSharedFlow<Shortcut>(extraBufferCapacity = 8)

    /** Bound buttons pressed in the main screens, for whatever's showing to act on. */
    val shortcuts: SharedFlow<Shortcut> = _shortcuts.asSharedFlow()

    /**
     * Passes on [event] if it's a shortcut's first press; true if it was one at all (a held
     * button's repeats and its release included), so nothing else takes it.
     */
    fun dispatchShortcut(event: KeyEvent): Boolean {
        val shortcut = shortcutFor(event.keyCode) ?: return false
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) _shortcuts.tryEmit(shortcut)
        return true
    }

    /** The page [current] of [count] that [shortcut] moves to, or null if it's not a category move. */
    fun categoryTarget(shortcut: Shortcut, current: Int, count: Int): Int? = when (shortcut) {
        Shortcut.PreviousCategory -> (current - 1).takeIf { it >= 0 }
        Shortcut.NextCategory -> (current + 1).takeIf { it < count }
        else -> null
    }

    /** Whether B asks before closing the app - Settings > Controller - where there are settings (not in tests). */
    var confirmExit: () -> Boolean = {
        runCatching { Injekt.get<ControllerPreferences>().confirmExit().get() }.getOrDefault(true)
    }

    /**
     * Whether [event] is a controller's B that would close the app - nothing on screen to go back
     * from ([backHandled] false) - and should ask first. Its press and release both, so neither
     * turns into back.
     */
    fun confirmsExit(event: KeyEvent, backHandled: Boolean): Boolean =
        event.keyCode == KeyEvent.KEYCODE_BUTTON_B && !backHandled && confirmExit()

    // Reader

    /** The reader's own keys - its viewers know those - for each of its actions. */
    private val readerActions = mapOf(
        ControllerAction.READER_PREVIOUS_PAGE to KeyEvent.KEYCODE_PAGE_UP,
        ControllerAction.READER_NEXT_PAGE to KeyEvent.KEYCODE_PAGE_DOWN,
        ControllerAction.READER_PREVIOUS_CHAPTER to KeyEvent.KEYCODE_P,
        ControllerAction.READER_NEXT_CHAPTER to KeyEvent.KEYCODE_N,
        ControllerAction.READER_MENU to KeyEvent.KEYCODE_MENU,
    )

    /** The reader's own key a bound button stands for, or null. */
    fun readerKeyFor(keyCode: Int): Int? = actionFor(keyCode, readerActions.keys.toList())?.let(readerActions::get)

    /** [event], as the reader's own key, if a bound button stands for one. */
    fun forReader(event: KeyEvent): KeyEvent {
        val keyCode = readerKeyFor(event.keyCode) ?: return event
        return KeyEvent(
            event.downTime,
            event.eventTime,
            event.action,
            keyCode,
            event.repeatCount,
            event.metaState,
            event.deviceId,
            event.scanCode,
            event.flags,
            event.source,
        )
    }

    // Player

    enum class PlayerAction {
        PlayPause,
        ToggleControls,
        PreviousEpisode,
        NextEpisode,
        SeekBack,
        SeekForward,

        /** From controlling the video to getting around the player's buttons. */
        StartNavigating,

        /** Back from the player's buttons to controlling the video. */
        StopNavigating,

        /** Closes the sheet, panel or dialog open over the video. */
        CloseOverlay,

        /** Leaves the episode, back to the series. */
        ExitPlayer,

        /** Nothing - but not passed on either: B with the controls hidden mustn't leave the episode. */
        Ignore,
    }

    private val playerActions = mapOf(
        ControllerAction.PLAYER_PLAY_PAUSE to PlayerAction.PlayPause,
        ControllerAction.PLAYER_TOGGLE_CONTROLS to PlayerAction.ToggleControls,
        ControllerAction.PLAYER_NAVIGATE to PlayerAction.StartNavigating,
        ControllerAction.PLAYER_PREVIOUS_EPISODE to PlayerAction.PreviousEpisode,
        ControllerAction.PLAYER_NEXT_EPISODE to PlayerAction.NextEpisode,
        ControllerAction.PLAYER_SEEK_BACK to PlayerAction.SeekBack,
        ControllerAction.PLAYER_SEEK_FORWARD to PlayerAction.SeekForward,
    )

    /**
     * What a button does in the player.
     *
     * - A sheet, panel or dialog open (More, tracks...): the d-pad and A get around it, and B or the
     *   navigate button close it.
     * - B: with the controls up, it leaves the episode - Select then B is a quick way out - and with
     *   them hidden, it does nothing, so a stray press can't end an episode.
     * - Getting around the controls ([navigating]): the d-pad moves focus and A presses what's
     *   focused; the navigate button goes back to controlling the video.
     * - Otherwise, the bound buttons.
     */
    fun playerActionFor(
        keyCode: Int,
        navigating: Boolean,
        controlsShown: Boolean = navigating,
        overlayOpen: Boolean = false,
    ): PlayerAction? {
        val navigate = bindings().keyFor(ControllerAction.PLAYER_NAVIGATE)
        val isNavigate = keyCode == navigate && navigate != KeyEvent.KEYCODE_UNKNOWN
        if (overlayOpen) {
            return PlayerAction.CloseOverlay.takeIf { keyCode == KeyEvent.KEYCODE_BUTTON_B || isNavigate }
        }
        if (keyCode == KeyEvent.KEYCODE_BUTTON_B) {
            return if (controlsShown) PlayerAction.ExitPlayer else PlayerAction.Ignore
        }
        if (navigating) return PlayerAction.StopNavigating.takeIf { isNavigate }
        return actionFor(keyCode, playerActions.keys.toList())?.let(playerActions::get)
    }
}
