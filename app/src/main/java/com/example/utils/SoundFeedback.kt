package com.example.utils

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Lightweight optional sound and haptic feedback manager respecting user settings.
 * Fails gracefully if audio hardware is unavailable (e.g. emulator or silent mode).
 */
class SoundFeedback(private val context: Context) {
    @Volatile
    var soundEnabled: Boolean = true

    private val scope = CoroutineScope(Dispatchers.Default)

    private fun playTone(tone: Int, durationMs: Int, volume: Int = 55) {
        if (!soundEnabled) return
        scope.launch {
            runCatching {
                val generator = ToneGenerator(AudioManager.STREAM_MUSIC, volume)
                generator.startTone(tone, durationMs)
                Thread.sleep(durationMs + 40L)
                generator.release()
            }
        }
    }

    private fun vibrateLight() {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(18, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(18)
            }
        }
    }

    fun playClick() {
        vibrateLight()
        playTone(ToneGenerator.TONE_PROP_BEEP, 35, 35)
    }

    fun playCoin() {
        vibrateLight()
        playTone(ToneGenerator.TONE_PROP_ACK, 90, 55)
    }

    fun playSuccess() {
        vibrateLight()
        playTone(ToneGenerator.TONE_PROP_BEEP2, 140, 60)
    }

    fun playError() {
        playTone(ToneGenerator.TONE_SUP_ERROR, 180, 55)
    }

    fun playReveal() {
        playTone(ToneGenerator.TONE_PROP_PROMPT, 180, 50)
    }
}
