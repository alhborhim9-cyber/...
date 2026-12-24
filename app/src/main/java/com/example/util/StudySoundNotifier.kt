package com.example.util

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log

object StudySoundNotifier {

    fun notifyStageCompleted(context: Context, playSound: Boolean, isBreak: Boolean) {
        if (playSound) {
            try {
                val tone = if (isBreak) {
                    ToneGenerator.TONE_PROP_ACK
                } else {
                    ToneGenerator.TONE_PROP_BEEP2
                }
                val generator = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 75)
                generator.startTone(tone, 380)
                // Release asynchronously after tone finishes so it never clips
                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                    try {
                        generator.release()
                    } catch (_: Exception) {
                    }
                }, 500L)
            } catch (e: Exception) {
                Log.w("StudySound", "Unable to play stage alert tone: ${e.message}")
            }
        }

        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val pattern = if (isBreak) longArrayOf(0, 140, 80, 140) else longArrayOf(0, 260, 100, 180)
                    vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(250)
                }
            }
        } catch (e: Exception) {
            Log.w("StudySound", "Vibration unavailable: ${e.message}")
        }
    }
}
