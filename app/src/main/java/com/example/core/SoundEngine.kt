package com.example.core

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pure procedural Web-Audio-style sound synthesizer using PCM AudioTrack + Haptics.
 * Zero external audio files required.
 */
class SoundEngine(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    var soundEnabled: Boolean = true

    @Volatile
    var vibrationEnabled: Boolean = true

    private val vibrator: Vibrator? = run {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    private fun playSamples(samples: ShortArray, sampleRate: Int = 22050) {
        if (!soundEnabled) return
        scope.launch {
            var track: AudioTrack? = null
            try {
                val bufferBytes = samples.size * 2
                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(bufferBytes)
                    .build()
                track.write(samples, 0, samples.size)
                track.play()
                val durationMs = (samples.size * 1000L) / sampleRate + 80L
                kotlinx.coroutines.delay(durationMs)
            } catch (_: Exception) {
                // Gracefully ignore audio errors on headless/muted devices
            } finally {
                try {
                    track?.stop()
                    track?.release()
                } catch (_: Exception) {
                }
            }
        }
    }

    /** Boiling Persian samovar / kettle whistle with rising pitch and gentle steam hiss. */
    fun playKettleWhistle() {
        vibrateBuzzPattern()
        val sr = 22050
        val dur = 1.15
        val count = (sr * dur).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sr
            val env = when {
                t < 0.12 -> t / 0.12
                t > dur - 0.22 -> ((dur - t) / 0.22).coerceIn(0.0, 1.0)
                else -> 1.0
            }
            val freq = 1480.0 + 480.0 * (1.0 - exp(-t * 4.5)) + sin(2 * PI * 6.5 * t) * 28.0
            phase += 2 * PI * freq / sr
            val whistle = sin(phase) * 0.55 + sin(phase * 2.0) * 0.12
            val steam = (Random.nextDouble(-1.0, 1.0)) * 0.16 * env
            val sample = (whistle * env + steam).coerceIn(-1.0, 1.0)
            out[i] = (sample * Short.MAX_VALUE * 0.65).toInt().toShort()
        }
        playSamples(out, sr)
    }

    /** Warm Iranian tombak drum pattern: low resonant "tom" + crisp "bak". */
    fun playTombak() {
        vibrateLight()
        val sr = 22050
        val dur = 0.28
        val count = (sr * dur).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sr
            val tomFreq = 140.0 * exp(-t * 9.0) + 68.0
            val tom = sin(2 * PI * tomFreq * t) * exp(-t * 14.0) * 0.85
            val bakEnv = exp(-t * 55.0)
            val bak = (sin(2 * PI * 420.0 * t) * 0.35 + Random.nextDouble(-1.0, 1.0) * 0.45) * bakEnv
            val sample = (tom + bak).coerceIn(-1.0, 1.0)
            out[i] = (sample * Short.MAX_VALUE * 0.72).toInt().toShort()
        }
        playSamples(out, sr)
    }

    /** Playful celebratory crowd applause synthesized via staggered filtered noise bursts. */
    fun playApplause() {
        vibrateWinPattern()
        val sr = 22050
        val dur = 1.05
        val count = (sr * dur).toInt()
        val out = ShortArray(count)
        val claps = List(18) { Random.nextDouble(0.0, 0.85) }
        for (i in 0 until count) {
            val t = i.toDouble() / sr
            var sum = 0.0
            for (c in claps) {
                val dt = t - c
                if (dt >= 0.0 && dt < 0.075) {
                    val env = exp(-dt * 65.0)
                    sum += Random.nextDouble(-1.0, 1.0) * env * 0.28
                }
            }
            val fadeOut = if (t > 0.78) ((dur - t) / 0.27).coerceIn(0.0, 1.0) else 1.0
            val sample = (sum * fadeOut).coerceIn(-1.0, 1.0)
            out[i] = (sample * Short.MAX_VALUE * 0.75).toInt().toShort()
        }
        playSamples(out, sr)
    }

    /** Crisp wooden clock tick for countdown & spinning wheel detents. */
    fun playTick() {
        vibrateLight()
        val sr = 22050
        val count = (sr * 0.045).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sr
            val env = exp(-t * 110.0)
            val s = sin(2 * PI * 920.0 * t) * env * 0.5
            out[i] = (s * Short.MAX_VALUE).toInt().toShort()
        }
        playSamples(out, sr)
    }

    /** Friendly playful buzz when time runs out or invalid claim. */
    fun playBuzz() {
        vibrateBuzzPattern()
        val sr = 22050
        val dur = 0.34
        val count = (sr * dur).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sr
            val env = exp(-t * 6.5)
            val raw = sin(2 * PI * 195.0 * t) + 0.5 * sin(2 * PI * 260.0 * t)
            val clipped = raw.coerceIn(-1.0, 1.0) * env * 0.55
            out[i] = (clipped * Short.MAX_VALUE).toInt().toShort()
        }
        playSamples(out, sr)
    }

    /** Warm celebratory Persian-inspired ascending chime triad. */
    fun playWin() {
        vibrateWinPattern()
        val sr = 22050
        val notes = doubleArrayOf(523.25, 659.25, 783.99, 1046.5)
        val noteLen = 0.13
        val count = (sr * (notes.size * noteLen + 0.18)).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sr
            var sum = 0.0
            notes.forEachIndexed { idx, freq ->
                val dt = t - idx * noteLen
                if (dt >= 0.0) {
                    val env = exp(-dt * 7.5)
                    sum += sin(2 * PI * freq * dt) * env * 0.35
                }
            }
            out[i] = (sum.coerceIn(-1.0, 1.0) * Short.MAX_VALUE * 0.8).toInt().toShort()
        }
        playSamples(out, sr)
    }

    fun vibrateLight() = vibrate(22L, 90)
    fun vibrateMedium() = vibrate(55L, 160)
    fun vibrateStrong() = vibrate(140L, 255)

    /** Celebratory short-short-long waveform for victories and applause. */
    fun vibrateWinPattern() = vibrateWaveform(
        timings = longArrayOf(0L, 45L, 55L, 45L, 65L, 110L),
        amplitudes = intArrayOf(0, 140, 0, 180, 0, 230),
        fallbackMs = 95L,
    )

    /** Crisp double-tap warning buzz for timeout or invalid actions. */
    fun vibrateBuzzPattern() = vibrateWaveform(
        timings = longArrayOf(0L, 90L, 70L, 130L),
        amplitudes = intArrayOf(0, 220, 0, 255),
        fallbackMs = 160L,
    )

    private fun vibrate(ms: Long, amplitude: Int) {
        if (!vibrationEnabled) return
        try {
            val v = vibrator ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(ms, amplitude))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(ms)
            }
        } catch (_: Exception) {
        }
    }

    private fun vibrateWaveform(timings: LongArray, amplitudes: IntArray, fallbackMs: Long) {
        if (!vibrationEnabled) return
        try {
            val v = vibrator ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(fallbackMs)
            }
        } catch (_: Exception) {
        }
    }
}
