package eu.kanade.tachiyomi.ui.player.cast

import android.view.KeyEvent
import eu.kanade.tachiyomi.util.system.GamepadKeys

/** What a controller's button does to the TV while casting. */
enum class CastKey {
    PlayPause,
    SeekBack,
    SeekForward,
    VolumeUp,
    VolumeDown,
    PreviousEpisode,
    NextEpisode,

    /** Onto the casting screen's buttons: the d-pad gets around them, A presses one. */
    StartNavigating,

    /** Off them again: back to the d-pad as the remote's arrows. */
    StopNavigating,

    /** Taken, and nothing done: so it can't reach the phone's screen - B, say, backing out of it. */
    Ignore,
}

/**
 * What [keyCode] does while casting. Two modes, as in the player, switched with the navigate button
 * (Select): the TV, and the casting screen's buttons.
 *
 * On the TV - as it starts - every button's for it, and none reaches the phone's screen: [bound] is
 * what it's bound to in the player (Settings > Controller) - play and pause, the episodes either
 * side, seeking - and those do the same to the TV; the d-pad is the remote's arrows - left and right
 * seek, up and down the TV's volume - as are a keyboard's and a remote's media keys; B, and any other
 * button, does nothing, so nothing's backed out of by mistake.
 *
 * On the buttons ([navigating]), the d-pad and A get around and press them (null: the screen's to
 * handle), and B or Select go back to the TV.
 */
fun castKeyFor(keyCode: Int, navigating: Boolean, bound: GamepadKeys.PlayerAction?): CastKey? {
    if (navigating) {
        return CastKey.StopNavigating.takeIf {
            keyCode == KeyEvent.KEYCODE_BUTTON_B || bound == GamepadKeys.PlayerAction.StopNavigating
        }
    }
    when (bound) {
        GamepadKeys.PlayerAction.PlayPause -> return CastKey.PlayPause
        GamepadKeys.PlayerAction.PreviousEpisode -> return CastKey.PreviousEpisode
        GamepadKeys.PlayerAction.NextEpisode -> return CastKey.NextEpisode
        GamepadKeys.PlayerAction.SeekBack -> return CastKey.SeekBack
        GamepadKeys.PlayerAction.SeekForward -> return CastKey.SeekForward
        GamepadKeys.PlayerAction.StartNavigating -> return CastKey.StartNavigating
        else -> {}
    }
    return when (keyCode) {
        KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_MEDIA_REWIND -> CastKey.SeekBack
        KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> CastKey.SeekForward
        KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_VOLUME_UP -> CastKey.VolumeUp
        KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_VOLUME_DOWN -> CastKey.VolumeDown
        KeyEvent.KEYCODE_DPAD_CENTER,
        KeyEvent.KEYCODE_ENTER,
        KeyEvent.KEYCODE_SPACE,
        KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
        KeyEvent.KEYCODE_MEDIA_PLAY,
        KeyEvent.KEYCODE_MEDIA_PAUSE,
        -> CastKey.PlayPause
        KeyEvent.KEYCODE_MEDIA_PREVIOUS -> CastKey.PreviousEpisode
        KeyEvent.KEYCODE_MEDIA_NEXT -> CastKey.NextEpisode
        else -> CastKey.Ignore.takeIf { KeyEvent.isGamepadButton(keyCode) }
    }
}

/** Whether [key] keeps going while its button's held - seeking and volume do; the rest once a press. */
fun CastKey.repeats(): Boolean = this == CastKey.SeekBack ||
    this == CastKey.SeekForward ||
    this == CastKey.VolumeUp ||
    this == CastKey.VolumeDown
