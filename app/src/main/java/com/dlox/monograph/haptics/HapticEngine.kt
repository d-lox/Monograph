package com.dlox.monograph.haptics

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Per-keystroke haptics. Uses the phone's own click/thud primitives where available so
 * keys feel like actual switches rather than a generic buzz.
 */
class HapticEngine(context: Context) {

    private val vibrator: Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            manager.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
    }.getOrNull()?.takeIf { it.hasVibrator() }

    fun key(strength: Float) = tick(strength, 0.55f)
    fun space(strength: Float) = thud(strength, 0.8f)
    fun enter(strength: Float) = carriage(strength)
    fun backspace(strength: Float) = tick(strength, 0.4f)
    fun ui(strength: Float) = tick(strength, 0.3f)

    private fun tick(strength: Float, scale: Float) {
        val v = vibrator ?: return
        val s = (strength * scale).coerceIn(0.05f, 1f)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val effect = VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, s)
                    .compose()
                v.vibrate(effect)
            } else {
                v.vibrate(VibrationEffect.createOneShot(10L, (255 * s).toInt().coerceIn(1, 255)))
            }
        }
    }

    private fun thud(strength: Float, scale: Float) {
        val v = vibrator ?: return
        val s = (strength * scale).coerceIn(0.05f, 1f)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val effect = VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, s * 0.8f)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, s, 8)
                    .compose()
                v.vibrate(effect)
            } else {
                v.vibrate(VibrationEffect.createOneShot(20L, (255 * s).toInt().coerceIn(1, 255)))
            }
        }
    }

    private fun carriage(strength: Float) {
        val v = vibrator ?: return
        val s = (strength * 0.9f).coerceIn(0.05f, 1f)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val effect = VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, s * 0.6f)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, s, 28)
                    .compose()
                v.vibrate(effect)
            } else {
                v.vibrate(VibrationEffect.createOneShot(38L, (255 * s).toInt().coerceIn(1, 255)))
            }
        }
    }
}
