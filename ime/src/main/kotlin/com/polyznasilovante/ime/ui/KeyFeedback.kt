package com.polyznasilovante.ime.ui

import android.content.Context
import android.media.AudioManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import com.polyznasilovante.core.model.settings.KeySound
import com.polyznasilovante.core.model.settings.KeyboardSettings

enum class FeedbackKind { STANDARD, DELETE, SPACE, RETURN }

/**
 * Vibración y sonido al pulsar. Nunca lanza: si el sistema no lo permite, no hace nada.
 * Con control de amplitud, la intensidad del ajuste (1–100) se respeta; si no, se usa
 * la vibración de teclado del sistema.
 */
class KeyFeedback(private val view: View, context: Context) {
    private val audio: AudioManager? = context.getSystemService(AudioManager::class.java)
    private val vibrator: Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Vibrator::class.java)
        }
    }.getOrNull()

    private fun vibrate(strength: Int) {
        val device = vibrator
        if (device != null && device.hasVibrator() && device.hasAmplitudeControl()) {
            val amplitude = (strength.coerceIn(1, 100) * 255 / 100).coerceIn(1, 255)
            val duration = if (strength > 70) 18L else 12L
            runCatching { device.vibrate(VibrationEffect.createOneShot(duration, amplitude)) }
        } else {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }

    fun perform(kind: FeedbackKind, settings: KeyboardSettings) {
        if (settings.hapticsEnabled) vibrate(settings.hapticStrength)
        if (settings.keySound != KeySound.OFF) {
            val effect = when (kind) {
                FeedbackKind.STANDARD -> AudioManager.FX_KEYPRESS_STANDARD
                FeedbackKind.DELETE -> AudioManager.FX_KEYPRESS_DELETE
                FeedbackKind.SPACE -> AudioManager.FX_KEYPRESS_SPACEBAR
                FeedbackKind.RETURN -> AudioManager.FX_KEYPRESS_RETURN
            }
            val volume = if (settings.keySound == KeySound.SYSTEM) -1f else settings.soundVolumePercent / 100f
            runCatching { audio?.playSoundEffect(effect, volume) }
        }
    }
}

@Composable
fun rememberKeyFeedback(): KeyFeedback {
    val view = LocalView.current
    val context = LocalContext.current
    return remember(view, context) { KeyFeedback(view, context) }
}
