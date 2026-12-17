package dev.melodyclock

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

/** Mélodie synthétisée, accordée sur A4 = 432 Hz (tempérament égal). */
object Melody {
    const val A4 = 432.0
    private const val RATE = 44100
    // demi-tons par rapport à C4 (A4 = 9) : arpège pentatonique
    private val notes = intArrayOf(4, 7, 9, 12, 16, 12, 9, 7, 4, 9, 7, 2, 4, -1, 2, 4)
    private const val NOTE_SEC = 0.4

    fun freq(semitonesFromC4: Int) = A4 * 2.0.pow((semitonesFromC4 - 9) / 12.0)

    private fun pcm(): ShortArray {
        val n = (RATE * NOTE_SEC).toInt()
        val out = ShortArray(n * notes.size)
        notes.forEachIndexed { i, s ->
            val f = freq(s)
            for (k in 0 until n) {
                val t = k.toDouble() / RATE
                val env = minOf(1.0, k / 300.0) * exp(-3.0 * t / NOTE_SEC)
                val v = sin(2 * PI * f * t) + 0.3 * sin(4 * PI * f * t) + 0.1 * sin(6 * PI * f * t)
                out[i * n + k] = (v * env * 0.5 * Short.MAX_VALUE).toInt().toShort()
            }
        }
        return out
    }

    fun player(): AudioTrack {
        val data = pcm()
        val track = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            .setAudioFormat(AudioFormat.Builder().setSampleRate(RATE)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(data.size * 2).build()
        track.write(data, 0, data.size)
        track.setLoopPoints(0, data.size, -1)
        return track
    }
}
