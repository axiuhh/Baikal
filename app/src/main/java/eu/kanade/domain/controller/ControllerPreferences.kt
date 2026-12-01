package eu.kanade.domain.controller

import android.view.KeyEvent
import dev.icerock.moko.resources.StringResource
import tachiyomi.core.common.preference.PreferenceStore
import tachiyomi.i18n.aniyomi.AYMR

/** Where a controller binding applies. */
enum class ControllerSection(val titleRes: StringResource) {
    LIBRARY(AYMR.strings.controller_section_library),
    READER(AYMR.strings.controller_section_reader),
    PLAYER(AYMR.strings.controller_section_player),
}

/**
 * What a controller's buttons can do, and the button each does it with out of the box. The d-pad,
 * A (select) and B (back) are Android's own for getting around, and not among these - except in the
 * player, where A plays and pauses until the controls are being navigated.
 */
enum class ControllerAction(val section: ControllerSection, val titleRes: StringResource, val defaultKey: Int) {
    LIBRARY_PREVIOUS_CATEGORY(
        ControllerSection.LIBRARY,
        AYMR.strings.controller_previous_category,
        KeyEvent.KEYCODE_BUTTON_L1,
    ),
    LIBRARY_NEXT_CATEGORY(
        ControllerSection.LIBRARY,
        AYMR.strings.controller_next_category,
        KeyEvent.KEYCODE_BUTTON_R1,
    ),
    LIBRARY_PREVIOUS_TAB(
        ControllerSection.LIBRARY,
        AYMR.strings.controller_previous_tab,
        KeyEvent.KEYCODE_BUTTON_L2,
    ),
    LIBRARY_NEXT_TAB(
        ControllerSection.LIBRARY,
        AYMR.strings.controller_next_tab,
        KeyEvent.KEYCODE_BUTTON_R2,
    ),

    READER_PREVIOUS_PAGE(
        ControllerSection.READER,
        AYMR.strings.controller_previous_page,
        KeyEvent.KEYCODE_BUTTON_L1,
    ),
    READER_NEXT_PAGE(
        ControllerSection.READER,
        AYMR.strings.controller_next_page,
        KeyEvent.KEYCODE_BUTTON_R1,
    ),
    READER_PREVIOUS_CHAPTER(
        ControllerSection.READER,
        AYMR.strings.controller_previous_chapter,
        KeyEvent.KEYCODE_BUTTON_L2,
    ),
    READER_NEXT_CHAPTER(
        ControllerSection.READER,
        AYMR.strings.controller_next_chapter,
        KeyEvent.KEYCODE_BUTTON_R2,
    ),
    READER_MENU(
        ControllerSection.READER,
        AYMR.strings.controller_reader_menu,
        KeyEvent.KEYCODE_BUTTON_Y,
    ),

    PLAYER_PLAY_PAUSE(
        ControllerSection.PLAYER,
        AYMR.strings.controller_play_pause,
        KeyEvent.KEYCODE_BUTTON_A,
    ),
    PLAYER_TOGGLE_CONTROLS(
        ControllerSection.PLAYER,
        AYMR.strings.controller_toggle_controls,
        KeyEvent.KEYCODE_BUTTON_X,
    ),
    PLAYER_NAVIGATE(
        ControllerSection.PLAYER,
        AYMR.strings.controller_navigate_controls,
        KeyEvent.KEYCODE_BUTTON_SELECT,
    ),
    PLAYER_PREVIOUS_EPISODE(
        ControllerSection.PLAYER,
        AYMR.strings.controller_previous_episode,
        KeyEvent.KEYCODE_BUTTON_L1,
    ),
    PLAYER_NEXT_EPISODE(
        ControllerSection.PLAYER,
        AYMR.strings.controller_next_episode,
        KeyEvent.KEYCODE_BUTTON_R1,
    ),
    PLAYER_SEEK_BACK(
        ControllerSection.PLAYER,
        AYMR.strings.controller_seek_back,
        KeyEvent.KEYCODE_BUTTON_L2,
    ),
    PLAYER_SEEK_FORWARD(
        ControllerSection.PLAYER,
        AYMR.strings.controller_seek_forward,
        KeyEvent.KEYCODE_BUTTON_R2,
    ),
}

/** The button each action is bound to - KEYCODE_UNKNOWN for none. */
fun interface ControllerBindings {
    fun keyFor(action: ControllerAction): Int

    companion object {
        /** Out of the box. */
        val Defaults = ControllerBindings { it.defaultKey }
    }
}

/** Controller bindings as set in Settings > Controller. */
class ControllerPreferences(private val preferenceStore: PreferenceStore) : ControllerBindings {

    fun binding(action: ControllerAction) =
        preferenceStore.getInt("pref_controller_${action.name.lowercase()}", action.defaultKey)

    override fun keyFor(action: ControllerAction): Int = binding(action).get()

    /**
     * Binds [action] to [keyCode]. In its section a button does one thing: an action already on it
     * takes [action]'s old button instead - the two swap.
     */
    fun bind(action: ControllerAction, keyCode: Int) {
        val previous = keyFor(action)
        ControllerAction.entries
            .filter { it != action && it.section == action.section && keyFor(it) == keyCode }
            .forEach { binding(it).set(previous) }
        binding(action).set(keyCode)
    }

    /** B in the library asks before closing the app, so one stray press can't. */
    fun confirmExit() = preferenceStore.getBoolean("pref_controller_confirm_exit", true)

    /** Leaves [action] without a button. */
    fun unbind(action: ControllerAction) = binding(action).set(KeyEvent.KEYCODE_UNKNOWN)

    fun resetAll() = ControllerAction.entries.forEach { binding(it).delete() }
}

/** The buttons on a controller, by name - not left to the platform, which can give just a number. */
private val ControllerKeyNames = mapOf(
    KeyEvent.KEYCODE_BUTTON_A to "A",
    KeyEvent.KEYCODE_BUTTON_B to "B",
    KeyEvent.KEYCODE_BUTTON_C to "C",
    KeyEvent.KEYCODE_BUTTON_X to "X",
    KeyEvent.KEYCODE_BUTTON_Y to "Y",
    KeyEvent.KEYCODE_BUTTON_Z to "Z",
    KeyEvent.KEYCODE_BUTTON_L1 to "L1",
    KeyEvent.KEYCODE_BUTTON_R1 to "R1",
    KeyEvent.KEYCODE_BUTTON_L2 to "L2",
    KeyEvent.KEYCODE_BUTTON_R2 to "R2",
    KeyEvent.KEYCODE_BUTTON_THUMBL to "L3",
    KeyEvent.KEYCODE_BUTTON_THUMBR to "R3",
    KeyEvent.KEYCODE_BUTTON_SELECT to "Select",
    KeyEvent.KEYCODE_BUTTON_START to "Start",
    KeyEvent.KEYCODE_BUTTON_MODE to "Home",
    KeyEvent.KEYCODE_DPAD_UP to "D-pad up",
    KeyEvent.KEYCODE_DPAD_DOWN to "D-pad down",
    KeyEvent.KEYCODE_DPAD_LEFT to "D-pad left",
    KeyEvent.KEYCODE_DPAD_RIGHT to "D-pad right",
    KeyEvent.KEYCODE_DPAD_CENTER to "D-pad center",
    KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE to "Play / pause",
)

/** A controller button's name, as printed on it: "L1", "A", "Select", "D-pad up". */
fun controllerKeyName(keyCode: Int): String {
    if (keyCode == KeyEvent.KEYCODE_UNKNOWN) return "-"
    ControllerKeyNames[keyCode]?.let { return it }
    val name = KeyEvent.keyCodeToString(keyCode)
    // Where the platform has no name for it, just its number.
    if (name.all { it.isDigit() }) return "Button $name"
    return name
        .removePrefix("KEYCODE_")
        .removePrefix("BUTTON_")
        .split('_')
        .joinToString(" ") { part ->
            if (part.length <=
                2
            ) {
                part
            } else {
                part.lowercase().replaceFirstChar { it.uppercase() }
            }
        }
}

/** Keys a binding can't take: the d-pad, for getting around, and back. */
fun isBindableKey(keyCode: Int): Boolean = keyCode != KeyEvent.KEYCODE_UNKNOWN &&
    keyCode !in setOf(
        KeyEvent.KEYCODE_DPAD_UP,
        KeyEvent.KEYCODE_DPAD_DOWN,
        KeyEvent.KEYCODE_DPAD_LEFT,
        KeyEvent.KEYCODE_DPAD_RIGHT,
        KeyEvent.KEYCODE_DPAD_CENTER,
        KeyEvent.KEYCODE_BACK,
        KeyEvent.KEYCODE_HOME,
    )
