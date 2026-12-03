package com.cruchigramma.app.ui.components

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.annotation.RequiresApi

private object KeyboardHaptics {
    val amplitudeEffect: VibrationEffect = VibrationEffect.createOneShot(14L, 70)
    val ermSoftEffect: VibrationEffect = VibrationEffect.createOneShot(34L, VibrationEffect.DEFAULT_AMPLITUDE)

    val touchAudioAttributes: AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    @get:RequiresApi(Build.VERSION_CODES.TIRAMISU)
    val touchVibrationAttributes: VibrationAttributes by lazy {
        VibrationAttributes.Builder()
            .setUsage(VibrationAttributes.USAGE_TOUCH)
            .build()
    }

    @Volatile
    private var cachedVibrator: Vibrator? = null

    fun vibratorFor(context: Context): Vibrator? {
        cachedVibrator?.let { return it }
        val appCtx = context.applicationContext
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            appCtx.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appCtx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        cachedVibrator = resolved
        return resolved
    }
}

/**
 * Crisp, soft tactile tick tuned slightly lighter (~34 ms on ERM motors without amplitude control,
 * 14 ms @ amplitude 70 on linear actuators) than system prebaked ticks, falling back to CLOCK_TICK.
 */
fun View.performLightKeyTick() {
    val vibrator = KeyboardHaptics.vibratorFor(context)
    if (vibrator != null && vibrator.hasVibrator()) {
        val effect = if (vibrator.hasAmplitudeControl()) {
            KeyboardHaptics.amplitudeEffect
        } else {
            KeyboardHaptics.ermSoftEffect
        }
        val dispatched = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                vibrator.vibrate(effect, KeyboardHaptics.touchVibrationAttributes)
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(effect, KeyboardHaptics.touchAudioAttributes)
            }
        }.isSuccess
        if (dispatched) return
    }
    performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
}
