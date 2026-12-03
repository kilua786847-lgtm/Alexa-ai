package com.example.voice

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.ToneGenerator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.sin

class SoundEffectPlayer {

    private val scope = CoroutineScope(Dispatchers.IO)
    private var toneGenerator: ToneGenerator? = null

    init {
        try {
            toneGenerator = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 85)
        } catch (e: Exception) {
            toneGenerator = null
        }
    }

    fun playWakeActivationSound() {
        scope.launch {
            try {
                // High-tech ascending futuristic chime: 880Hz then 1320Hz
                playCustomTone(frequencies = doubleArrayOf(880.0, 1320.0), durationMs = 90)
            } catch (e: Exception) {
                toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 120)
            }
        }
    }

    fun playSuccessSound() {
        scope.launch {
            try {
                // Ascending major chord completion chime: 523Hz -> 659Hz -> 784Hz
                playCustomTone(frequencies = doubleArrayOf(523.25, 659.25, 783.99), durationMs = 80)
            } catch (e: Exception) {
                toneGenerator?.startTone(ToneGenerator.TONE_PROP_ACK, 100)
            }
        }
    }

    fun playStopSound() {
        scope.launch {
            try {
                playCustomTone(frequencies = doubleArrayOf(880.0, 440.0), durationMs = 70)
            } catch (e: Exception) {
                toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP2, 100)
            }
        }
    }

    fun playErrorSound() {
        scope.launch {
            try {
                playCustomTone(frequencies = doubleArrayOf(350.0, 260.0), durationMs = 120)
            } catch (e: Exception) {
                toneGenerator?.startTone(ToneGenerator.TONE_PROP_NACK, 150)
            }
        }
    }

    private fun playCustomTone(frequencies: DoubleArray, durationMs: Int) {
        val sampleRate = 44100
        val numSamplesPerTone = (sampleRate * (durationMs / 1000.0)).toInt()
        val totalSamples = numSamplesPerTone * frequencies.size
        val generatedSnd = ShortArray(totalSamples)

        var idx = 0
        for (freq in frequencies) {
            for (i in 0 until numSamplesPerTone) {
                // Apply soft cosine envelope at tone boundaries to avoid clicks
                val envelope = sin(Math.PI * i / numSamplesPerTone)
                val sample = (sin(2.0 * Math.PI * i * freq / sampleRate) * 0.7 * envelope * Short.MAX_VALUE).toInt()
                generatedSnd[idx++] = sample.toShort()
            }
        }

        val minBufferSize = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )

        val audioTrack = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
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
            .setBufferSizeInBytes(totalSamples * 2.coerceAtLeast(minBufferSize))
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        audioTrack.write(generatedSnd, 0, totalSamples)
        audioTrack.play()
        Thread.sleep((durationMs * frequencies.size + 50).toLong())
        audioTrack.stop()
        audioTrack.release()
    }

    fun release() {
        toneGenerator?.release()
        toneGenerator = null
    }
}
