package com.example.wasaeti.ui.feedback

import android.content.Context
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import com.example.wasaeti.data.datastore.HapticPreference

/**
 * Every buzz in the app goes through here, and every one of them is Android's own haptic
 * feedback rather than a hand-rolled vibrator: the phone decides how strong each one is,
 * and the phone's own haptic setting is respected without the app second-guessing it.
 *
 * The app's own switch is checked first, so a person who does not want the app buzzing can
 * turn it off in settings and keep the rest of the phone as it is.
 */
class Haptics(
    private val view: View?,
    private val enabled: Boolean,
) {

    /** A short tick for an ordinary press. */
    fun tick() = fire(HapticFeedbackConstants.KEYBOARD_TAP)

    /** The phone's own "that worked" feedback. */
    fun confirm() = fire(
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.VIRTUAL_KEY
        },
    )

    /** The phone's own "that did not work" feedback, for a wrong code. */
    fun reject() = fire(
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            HapticFeedbackConstants.REJECT
        } else {
            HapticFeedbackConstants.LONG_PRESS
        },
    )

    /** A confirming buzz after a long press. */
    fun longPress() = fire(HapticFeedbackConstants.LONG_PRESS)

    private fun fire(constant: Int) {
        if (!enabled) return
        val target = view ?: return
        // performHapticFeedback returns false when the phone has haptics switched off, which
        // is exactly the behaviour asked for: the phone wins.
        runCatching { target.performHapticFeedback(constant) }
    }
}

/** The haptics for the current screen, honouring the app's switch. */
@Composable
fun rememberHaptics(): Haptics {
    val view = LocalView.current
    val context = LocalContext.current
    val enabled = remember(context) { HapticPreference.isEnabled(context) }
    return remember(view, enabled) { Haptics(view, enabled) }
}

/** True when the phone itself still allows haptic feedback. */
fun systemHapticsOn(context: Context): Boolean = runCatching {
    Settings.System.getInt(context.contentResolver, Settings.System.HAPTIC_FEEDBACK_ENABLED) != 0
}.getOrDefault(true)
