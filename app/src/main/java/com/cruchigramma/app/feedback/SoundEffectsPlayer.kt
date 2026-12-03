package com.cruchigramma.app.feedback

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class SoundEffectsPlayer {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun playKeyTap() = playTone(freqHz = 520.0, durationMs = 26, gain = 0.08)

    fun playBackspace() = playTone(freqHz = 340.0, durationMs = 20, gain = 0.06)

    fun playError() = playTone(freqHz = 185.0, durationMs = 95, gain = 0.14)

    fun playWordComplete() {
        scope.launch {
            playToneSync(587.33, 75, 0.12)
            playToneSync(783.99, 120, 0.14)
        }
    }

    fun playVictory() {
        scope.launch {
            playToneSync(523.25, 90, 0.15)
            playToneSync(659.25, 90, 0.15)
            playToneSync(783.99, 100, 0.15)
            playToneSync(1046.50, 220, 0.18)
        }
    }

    private fun playTone(freqHz: Double, durationMs: Int, gain: Double) {
        scope.launch {
            playToneSync(freqHz, durationMs, gain)
        }
    }

    private fun playToneSync(freqHz: Double, durationMs: Int, gain: Double) {
        runCatching {
            val sampleRate = 22050
            val count = (sampleRate * durationMs) / 1000
            val samples = ShortArray(count)
            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate
                val env = exp(-5.5 * i.toDouble() / count)
                val v = sin(2.0 * PI * freqHz * t) * env * gain
                samples[i] = (v * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            val track = AudioTrack.Builder()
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
                .setBufferSizeInBytes(samples.size * 2)
                .build()

            track.write(samples, 0, samples.size)
            track.play()
            Thread.sleep(durationMs.toLong() + 15L)
            track.stop()
            track.release()
        }
    }
}
