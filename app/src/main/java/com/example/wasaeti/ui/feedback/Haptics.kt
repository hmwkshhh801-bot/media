package com.example.wasaeti.ui.feedback

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.example.wasaeti.data.datastore.HapticPreference

/**
 * Every buzz in the app goes through here.
 *
 * There is no click sound anywhere. He cancelled it, so nothing in the app plays the
 * system's touch sound and no audio file is bundled: a press answers with a real
 * vibration through VibrationEffect instead, which the phone plays at its own strength
 * and only while the phone's haptics are switched on.
 */
class Haptics(
    private val context: Context,
    private val enabled: Boolean,
) {

    private val vibrator: Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= 31) {
            val manager =
                context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()

    /** A short, clear tick for an ordinary press. */
    fun tick() = buzz(14L, 170)

    /** The phone's own "that worked" feel: two quick pulses. */
    fun confirm() = pattern(longArrayOf(0L, 16L, 55L, 22L), intArrayOf(0, 190, 0, 235))

    /** "That did not work", for a wrong code: one longer, harder buzz. */
    fun reject() = buzz(34L, 255)

    /** A confirming buzz after a long press. */
    fun longPress() = buzz(26L, 220)

    private fun buzz(durationMs: Long, amplitude: Int) {
        val target = usable() ?: return
        val effect = if (target.hasAmplitudeControl()) {
            VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255))
        } else {
            VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
        }
        runCatching { target.vibrate(effect) }
    }

    private fun pattern(timings: LongArray, amplitudes: IntArray) {
        val target = usable() ?: return
        val effect = if (target.hasAmplitudeControl()) {
            VibrationEffect.createWaveform(timings, amplitudes, -1)
        } else {
            VibrationEffect.createWaveform(timings, -1)
        }
        runCatching { target.vibrate(effect) }
    }

    /** The vibrator, or null when the app's switch is off or the phone has none. */
    private fun usable(): Vibrator? {
        if (!enabled) return null
        val target = vibrator ?: return null
        if (!runCatching { target.hasVibrator() }.getOrDefault(false)) return null
        return target
    }
}

/** The haptics for the current screen, honouring the app's switch. */
@Composable
fun rememberHaptics(): Haptics {
    val context = LocalContext.current
    val enabled = remember(context) { HapticPreference.isEnabled(context) }
    return remember(context, enabled) { Haptics(context, enabled) }
}

/** True when the phone itself still allows haptic feedback. */
fun systemHapticsOn(context: Context): Boolean = runCatching {
    Settings.System.getInt(context.contentResolver, Settings.System.HAPTIC_FEEDBACK_ENABLED) != 0
}.getOrDefault(true)
