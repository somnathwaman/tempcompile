package com.hingoli.core.call

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.sin

/**
 * Plays an authentic Indian/GSM dual-tone outgoing phone ringback tone
 * (400 Hz + 450 Hz modulated: 0.4s ON, 0.2s OFF, 0.4s ON, 2.0s OFF loop)
 * using zero external audio asset bloat.
 */
class CallRingbackPlayer {
    @Volatile
    private var audioTrack: AudioTrack? = null

    fun start() {
        stop()
        runCatching {
            val sampleRate = 16000
            val totalSeconds = 3.0 // 0.4 + 0.2 + 0.4 + 2.0
            val numSamples = (sampleRate * totalSeconds).toInt()
            val pcm = ShortArray(numSamples)
            val amp = 0.28 * Short.MAX_VALUE
            val f1 = 400.0
            val f2 = 450.0
            for (i in 0 until numSamples) {
                val t = i.toDouble() / sampleRate
                val toneOn = (t in 0.0..0.40) || (t in 0.60..1.00)
                if (toneOn) {
                    // Subtle 15 ms fade at tone edges prevents clicking
                    val localT = if (t <= 0.40) t else (t - 0.60)
                    val env = when {
                        localT < 0.015 -> localT / 0.015
                        localT > 0.385 -> (0.40 - localT) / 0.015
                        else -> 1.0
                    }.coerceIn(0.0, 1.0)
                    val sample = 0.5 * (sin(2.0 * PI * f1 * t) + sin(2.0 * PI * f2 * t))
                    pcm[i] = (amp * env * sample).toInt().toShort()
                } else {
                    pcm[i] = 0
                }
            }

            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION_SIGNALLING)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val format = AudioFormat.Builder()
                .setSampleRate(sampleRate)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()
            val bufferBytes = pcm.size * 2
            val track = AudioTrack.Builder()
                .setAudioAttributes(attrs)
                .setAudioFormat(format)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(bufferBytes)
                .build()
            track.write(pcm, 0, pcm.size)
            track.setLoopPoints(0, pcm.size, -1)
            track.play()
            audioTrack = track
        }
    }

    fun stop() {
        val t = audioTrack
        audioTrack = null
        if (t != null) {
            runCatching { t.pause() }
            runCatching { t.flush() }
            runCatching { t.stop() }
            runCatching { t.release() }
        }
    }
}
