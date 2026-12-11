// SPDX-License-Identifier: GPL-3.0-or-later
package dev.victorialauncher.service

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View

object HapticUtil {
    @Volatile var ignoreSystemSetting = false
    @Volatile var amplitude: Int = 160      // Rango 1..255
    @Volatile var durationMs: Long = 16L    // Rango recomendado: 8..35 ms

    fun tick(view: View, enabled: Boolean) {
        if (!enabled) return
        if (vibrateAmplitude(view.context)) return
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    private fun vibrateAmplitude(context: Context): Boolean = runCatching {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Vibrator::class.java)
        }
        if (vibrator == null || !vibrator.hasVibrator()) return@runCatching false

        val resolvedAmplitude = if (vibrator.hasAmplitudeControl()) {
            amplitude.coerceIn(1, 255)
        } else {
            VibrationEffect.DEFAULT_AMPLITUDE
        }
        val effect = VibrationEffect.createOneShot(
            durationMs.coerceIn(5L, 50L),
            resolvedAmplitude,
        )

        // USAGE_MEDIA permite que vibre aunque la vibración táctil global de One UI esté apagada
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val usage = if (ignoreSystemSetting) {
                VibrationAttributes.USAGE_MEDIA
            } else {
                VibrationAttributes.USAGE_TOUCH
            }
            vibrator.vibrate(effect, VibrationAttributes.createForUsage(usage))
        } else {
            val usage = if (ignoreSystemSetting) {
                AudioAttributes.USAGE_MEDIA
            } else {
                AudioAttributes.USAGE_ASSISTANCE_SONIFICATION
            }
            val audio = AudioAttributes.Builder().setUsage(usage).build()
            @Suppress("DEPRECATION")
            vibrator.vibrate(effect, audio)
        }
        true
    }.getOrDefault(false)
}
