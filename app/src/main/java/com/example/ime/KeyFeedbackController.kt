package com.example.ime

import android.content.Context
import android.media.AudioManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.data.HapticStyle
import com.example.data.KeyFeedbackType
import com.example.data.KeySoundStyle
import com.example.data.KeyboardSettings

/**
 * Customizable haptic vibration and key-click sound controller shared by
 * LikhonInputMethodService and the in-app tester.
 */
class KeyFeedbackController(context: Context) {

    private val appContext = context.applicationContext

    private val audioManager: AudioManager? by lazy {
        appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }

    private fun resolveVibrator(): Vibrator? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        } catch (_: Exception) {
            null
        }
    }

    fun play(type: KeyFeedbackType, settings: KeyboardSettings) {
        if (settings.hapticEnabled) {
            triggerHaptic(type, settings)
        }
        if (settings.soundEnabled) {
            triggerSound(type, settings)
        }
    }

    fun triggerHaptic(type: KeyFeedbackType, settings: KeyboardSettings) {
        val vibrator = resolveVibrator() ?: return
        try {
            if (!vibrator.hasVibrator()) return

            if (settings.hapticStyle == HapticStyle.SYSTEM && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val effectId = when (type) {
                    KeyFeedbackType.ENTER -> VibrationEffect.EFFECT_HEAVY_CLICK
                    KeyFeedbackType.DELETE -> VibrationEffect.EFFECT_CLICK
                    KeyFeedbackType.SPACE -> VibrationEffect.EFFECT_CLICK
                    KeyFeedbackType.SPECIAL -> VibrationEffect.EFFECT_TICK
                    KeyFeedbackType.LETTER -> VibrationEffect.EFFECT_TICK
                }
                vibrator.vibrate(VibrationEffect.createPredefined(effectId))
                return
            }

            val durationMs = resolveVibrationDurationMs(type, settings)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val amplitude = if (vibrator.hasAmplitudeControl()) {
                    resolveVibrationAmplitude(type, settings)
                } else {
                    VibrationEffect.DEFAULT_AMPLITUDE
                }
                vibrator.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(durationMs)
            }
        } catch (_: Exception) {
        }
    }

    fun triggerSound(type: KeyFeedbackType, settings: KeyboardSettings) {
        val am = audioManager ?: return
        try {
            val effect = resolveSoundEffect(type, settings)
            val volume = resolveSoundVolume(type, settings)
            am.playSoundEffect(effect, volume)
        } catch (_: Exception) {
        }
    }

    companion object {
        fun resolveVibrationDurationMs(type: KeyFeedbackType, settings: KeyboardSettings): Long {
            val userMs = settings.hapticDurationMs.coerceIn(5, 60).toLong()
            val styleBase = when (settings.hapticStyle) {
                HapticStyle.SYSTEM -> userMs
                HapticStyle.LIGHT -> (userMs * 0.65f).toLong().coerceAtLeast(5L)
                HapticStyle.CRISP -> userMs
                HapticStyle.STRONG -> (userMs * 1.4f).toLong().coerceAtMost(65L)
            }
            val typeScale = when (type) {
                KeyFeedbackType.LETTER -> 1.0f
                KeyFeedbackType.SPACE -> 1.1f
                KeyFeedbackType.DELETE -> 1.15f
                KeyFeedbackType.ENTER -> 1.35f
                KeyFeedbackType.SPECIAL -> 0.9f
            }
            return (styleBase * typeScale).toLong().coerceIn(5L, 75L)
        }

        fun resolveVibrationAmplitude(type: KeyFeedbackType, settings: KeyboardSettings): Int {
            val base = settings.hapticAmplitude.coerceIn(40, 255)
            val styleFactor = when (settings.hapticStyle) {
                HapticStyle.SYSTEM -> 1.0f
                HapticStyle.LIGHT -> 0.65f
                HapticStyle.CRISP -> 1.0f
                HapticStyle.STRONG -> 1.25f
            }
            val typeBoost = when (type) {
                KeyFeedbackType.LETTER -> 1.0f
                KeyFeedbackType.SPACE -> 1.05f
                KeyFeedbackType.DELETE -> 1.1f
                KeyFeedbackType.ENTER -> 1.2f
                KeyFeedbackType.SPECIAL -> 0.9f
            }
            return (base * styleFactor * typeBoost).toInt().coerceIn(1, 255)
        }

        fun resolveSoundEffect(type: KeyFeedbackType, settings: KeyboardSettings): Int {
            if (!settings.perKeySounds) {
                return when (settings.keySoundStyle) {
                    KeySoundStyle.CLASSIC -> AudioManager.FX_KEYPRESS_STANDARD
                    KeySoundStyle.SOFT -> AudioManager.FX_KEY_CLICK
                    KeySoundStyle.MECHANICAL -> AudioManager.FX_KEYPRESS_RETURN
                    KeySoundStyle.LIGHT_TAP -> AudioManager.FX_KEYPRESS_SPACEBAR
                }
            }

            return when (settings.keySoundStyle) {
                KeySoundStyle.CLASSIC -> when (type) {
                    KeyFeedbackType.SPACE -> AudioManager.FX_KEYPRESS_SPACEBAR
                    KeyFeedbackType.DELETE -> AudioManager.FX_KEYPRESS_DELETE
                    KeyFeedbackType.ENTER -> AudioManager.FX_KEYPRESS_RETURN
                    KeyFeedbackType.SPECIAL -> AudioManager.FX_KEY_CLICK
                    KeyFeedbackType.LETTER -> AudioManager.FX_KEYPRESS_STANDARD
                }
                KeySoundStyle.SOFT -> when (type) {
                    KeyFeedbackType.SPACE -> AudioManager.FX_KEYPRESS_SPACEBAR
                    KeyFeedbackType.DELETE -> AudioManager.FX_KEYPRESS_DELETE
                    KeyFeedbackType.ENTER -> AudioManager.FX_KEYPRESS_SPACEBAR
                    else -> AudioManager.FX_KEY_CLICK
                }
                KeySoundStyle.MECHANICAL -> when (type) {
                    KeyFeedbackType.SPACE -> AudioManager.FX_KEYPRESS_RETURN
                    KeyFeedbackType.DELETE -> AudioManager.FX_KEYPRESS_DELETE
                    KeyFeedbackType.ENTER -> AudioManager.FX_KEYPRESS_RETURN
                    else -> AudioManager.FX_KEYPRESS_STANDARD
                }
                KeySoundStyle.LIGHT_TAP -> when (type) {
                    KeyFeedbackType.DELETE -> AudioManager.FX_KEYPRESS_DELETE
                    KeyFeedbackType.ENTER -> AudioManager.FX_KEYPRESS_RETURN
                    else -> AudioManager.FX_KEYPRESS_SPACEBAR
                }
            }
        }

        fun resolveSoundVolume(type: KeyFeedbackType, settings: KeyboardSettings): Float {
            val base = (settings.soundVolumePercent.coerceIn(10, 100) / 100f)
            val styleScale = when (settings.keySoundStyle) {
                KeySoundStyle.CLASSIC -> 0.9f
                KeySoundStyle.SOFT -> 0.55f
                KeySoundStyle.MECHANICAL -> 1.0f
                KeySoundStyle.LIGHT_TAP -> 0.7f
            }
            val typeScale = when (type) {
                KeyFeedbackType.ENTER -> 1.05f
                KeyFeedbackType.DELETE -> 0.95f
                KeyFeedbackType.SPACE -> 0.95f
                KeyFeedbackType.SPECIAL -> 0.85f
                KeyFeedbackType.LETTER -> 1.0f
            }
            return (base * styleScale * typeScale).coerceIn(0.05f, 1.0f)
        }
    }
}
