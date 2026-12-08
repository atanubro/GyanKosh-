package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Original PCM-synthesized broadcast audio engine for QuizArena Pro.
 * Plays dramatic select chimes, answer-lock suspense chords, correct fanfares,
 * incorrect brass drops, countdown ticks, and an optional ambient studio bed.
 */
class QuizSoundEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var musicJob: Job? = null

    @Volatile var sfxEnabled: Boolean = true
    @Volatile var musicEnabled: Boolean = false

    fun playOptionSelect() {
        if (!sfxEnabled) return
        playSequence(listOf(523.25 to 70, 659.25 to 90), volume = 0.28)
    }

    fun playLockAnswer() {
        if (!sfxEnabled) return
        playChord(listOf(220.0, 277.18, 329.63, 440.0), durationMs = 360, volume = 0.35)
    }

    fun playCorrect() {
        if (!sfxEnabled) return
        playSequence(
            listOf(523.25 to 90, 659.25 to 90, 783.99 to 110, 1046.50 to 260),
            volume = 0.38
        )
    }

    fun playIncorrect() {
        if (!sfxEnabled) return
        playSequence(
            listOf(311.13 to 150, 233.08 to 280),
            volume = 0.36
        )
    }

    fun playLifeline() {
        if (!sfxEnabled) return
        playSequence(
            listOf(587.33 to 70, 783.99 to 70, 987.77 to 90, 1174.66 to 150),
            volume = 0.30
        )
    }

    fun playTimerTick(urgent: Boolean) {
        if (!sfxEnabled) return
        val freq = if (urgent) 980.0 else 660.0
        playTone(freq, durationMs = 45, volume = if (urgent) 0.32 else 0.16)
    }

    fun playCelebration() {
        if (!sfxEnabled) return
        playSequence(
            listOf(523.25 to 100, 659.25 to 100, 783.99 to 100, 1046.50 to 160, 783.99 to 90, 1046.50 to 320),
            volume = 0.40
        )
    }

    fun setAmbientMusicActive(active: Boolean) {
        musicEnabled = active
        musicJob?.cancel()
        if (!active) return
        musicJob = scope.launch {
            val suspenseNotes = listOf(110.0, 130.81, 123.47, 98.0)
            var idx = 0
            while (isActive && musicEnabled) {
                val base = suspenseNotes[idx % suspenseNotes.size]
                playChord(listOf(base, base * 1.5), durationMs = 850, volume = 0.07)
                idx++
                delay(1150L)
            }
        }
    }

    fun release() {
        musicEnabled = false
        musicJob?.cancel()
    }

    private fun playSequence(notes: List<Pair<Double, Int>>, volume: Double) {
        scope.launch {
            for ((freq, dur) in notes) {
                playToneSync(freq, dur, volume)
                delay(12L)
            }
        }
    }

    private fun playTone(freqHz: Double, durationMs: Int, volume: Double) {
        scope.launch { playToneSync(freqHz, durationMs, volume) }
    }

    private fun playChord(freqs: List<Double>, durationMs: Int, volume: Double) {
        scope.launch {
            val sampleRate = 22050
            val count = (sampleRate * durationMs) / 1000
            val samples = ShortArray(count)
            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate
                val env = (1.0 - (i.toDouble() / count)) * (1.0 - exp(-t * 40.0))
                var sum = 0.0
                for (f in freqs) {
                    sum += sin(2.0 * PI * f * t)
                }
                val normalized = (sum / freqs.size.coerceAtLeast(1)) * env * volume
                samples[i] = (normalized * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
            }
            writePcm(samples, sampleRate)
        }
    }

    private fun playToneSync(freqHz: Double, durationMs: Int, volume: Double) {
        val sampleRate = 22050
        val count = (sampleRate * durationMs) / 1000
        val samples = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = (1.0 - (i.toDouble() / count)) * (1.0 - exp(-t * 60.0))
            val value = sin(2.0 * PI * freqHz * t) * env * volume
            samples[i] = (value * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        writePcm(samples, sampleRate)
    }

    private fun writePcm(samples: ShortArray, sampleRate: Int) {
        var track: AudioTrack? = null
        try {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val bufferBytes = maxOf(minBuf, samples.size * 2)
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
                .setBufferSizeInBytes(bufferBytes)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(samples, 0, samples.size)
            track.play()
            Thread.sleep(((samples.size * 1000L) / sampleRate) + 30L)
        } catch (e: Exception) {
            Log.d("QuizSoundEngine", "Audio playback skipped: ${e.message}")
        } finally {
            try {
                track?.stop()
                track?.release()
            } catch (_: Exception) {
            }
        }
    }
}
