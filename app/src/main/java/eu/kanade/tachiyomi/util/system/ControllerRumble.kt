package eu.kanade.tachiyomi.util.system

import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.InputDevice
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat

/**
 * Rumble in the hands: the controllers' own motors, where they have them - not the phone's. For a
 * moment of play, like Nerpa's roll on the ice.
 */
object ControllerRumble {

    /**
     * Nerpa's roll: a swell as it tips over, a bump as it lands - the same beat as the roll on screen
     * (700 ms). Every connected controller with a motor feels it; none, nothing.
     */
    fun roll() {
        play(timings = ROLL_TIMINGS, amplitudes = ROLL_AMPLITUDES)
    }

    /** The pattern, millisecond lengths and their strengths (0-255), on each controller. */
    private fun play(timings: LongArray, amplitudes: IntArray) {
        controllerVibrators().forEach { vibrator ->
            runCatching {
                val effect = if (vibrator.hasAmplitudeControl()) {
                    VibrationEffect.createWaveform(timings, amplitudes, -1)
                } else {
                    // On and off only: on where the pattern's strong.
                    VibrationEffect.createWaveform(
                        timings,
                        amplitudes.map {
                            if (it >
                                100
                            ) {
                                255
                            } else {
                                0
                            }
                        }.toIntArray(),
                        -1,
                    )
                }
                vibrator.vibrate(effect)
            }.onFailure { logcat(LogPriority.WARN, it) { "Controller rumble" } }
        }
    }

    /** The motors of every controller connected now. */
    private fun controllerVibrators(): List<Vibrator> = InputDevice.getDeviceIds()
        .toList()
        .mapNotNull { id: Int -> InputDevice.getDevice(id) }
        .filter { device: InputDevice ->
            !device.isVirtual &&
                (
                    device.sources and InputDevice.SOURCE_GAMEPAD == InputDevice.SOURCE_GAMEPAD ||
                        device.sources and InputDevice.SOURCE_JOYSTICK == InputDevice.SOURCE_JOYSTICK
                    )
        }
        .flatMap { device: InputDevice ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = device.vibratorManager
                manager.vibratorIds.map { manager.getVibrator(it) }
            } else {
                @Suppress("DEPRECATION")
                listOf(device.vibrator)
            }
        }
        .filter { it.hasVibrator() }

    // Tipping over (a rising rumble), the roll, the landing thump, a little settle.
    internal val ROLL_TIMINGS = longArrayOf(0, 120, 120, 220, 90, 60, 90)
    internal val ROLL_AMPLITUDES = intArrayOf(0, 70, 140, 60, 255, 0, 110)
}
