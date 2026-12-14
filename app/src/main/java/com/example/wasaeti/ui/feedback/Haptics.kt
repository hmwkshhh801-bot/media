package com.example.wasaeti.ui.feedback

import android.content.Context
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.SoundEffectConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import com.example.wasaeti.data.datastore.HapticPreference

/**
 * Every buzz and every click in the app goes through here.
 *
 * The buzz is Android's own haptic feedback rather than a hand-rolled vibrator, so the
 * phone decides how strong each one is and the phone's own haptic setting is respected. He
 * asked for a buzz that is clearly felt rather than faint, so an ordinary press now uses
 * the phone's firmer key feedback instead of the soft keyboard tap, and each press fires
 * exactly once.
 *
 * The click is the system's own touch sound: it is already short, soft, in sync with the
 * touch, it never overlaps itself, and it follows the phone's own "touch sounds" setting,
 * so a phone with sounds off stays silent. No audio file is bundled and nothing is decoded
 * at press time, which keeps the press immediate.
 */
class Haptics(
    private val view: View?,
    private val enabled: Boolean,
) {

    /** A clear, fast tick with the system's own click, for an ordinary press. */
    fun tick() {
        fire(HapticFeedbackConstants.VIRTUAL_KEY)
        click()
    }

    /** The phone's own "that worked" feedback, with the same short click. */
    fun confirm() {
        fire(
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                HapticFeedbackConstants.CONFIRM
            } else {
                HapticFeedbackConstants.VIRTUAL_KEY
            },
        )
        click()
    }

    /** The phone's own "that did not work" feedback, for a wrong code. No click on top. */
    fun reject() = fire(
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            HapticFeedbackConstants.REJECT
        } else {
            HapticFeedbackConstants.LONG_PRESS
        },
    )

    /** A confirming buzz after a long press. */
    fun longPress() {
        fire(HapticFeedbackConstants.LONG_PRESS)
        click()
    }

    private fun fire(constant: Int) {
        if (!enabled) return
        val target = view ?: return
        // performHapticFeedback returns false when the phone has haptics switched off, which
        // is exactly the behaviour asked for: the phone wins.
        runCatching { target.performHapticFeedback(constant) }
    }

    private fun click() {
        if (!enabled) return
        // Two routes to the same short system click. The view's own touch sound is the one
        // tied to the pressed control; the audio manager's UI click is played on the
        // system's sound channel, so it is heard even when the media volume is low, which
        // is exactly what he could not hear before. Both follow the phone's touch-sound
        // setting, and both are silent on a phone that has them switched off.
        runCatching { view?.playSoundEffect(SoundEffectConstants.CLICK) }
        runCatching {
            val audio = view?.context?.getSystemService(android.content.Context.AUDIO_SERVICE)
                as? android.media.AudioManager
            audio?.playSoundEffect(android.media.AudioManager.FX_KEY_CLICK, 0.9f)
        }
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
