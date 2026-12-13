package com.chessgui

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

enum class SoundKind { MOVE, CAPTURE, CHECK, WIN, LOSE, DRAW, LOW_TIME }

/**
 * Synthesised sounds, ported from playSound() in chess.js: a filtered noise "knock" for
 * wood on wood, and soft triangle-wave tones. No audio files are shipped.
 */
class SoundPlayer {
    private val rate = 44_100
    private val executor = Executors.newSingleThreadScheduledExecutor()
    private val cache = HashMap<SoundKind, ShortArray>()

    fun play(kind: SoundKind) {
        executor.execute {
            runCatching {
                val pcm = cache.getOrPut(kind) { render(kind) }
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
                            .setSampleRate(rate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                val ms = pcm.size * 1000L / rate + 150
                executor.schedule({ runCatching { track.stop(); track.release() } }, ms, TimeUnit.MILLISECONDS)
            }
        }
    }

    fun release() {
        executor.shutdown()
    }

    private class Mix(seconds: Double, val rate: Int) {
        val data = FloatArray((seconds * rate).toInt() + 1)
        fun add(at: Int, v: Float) {
            if (at in data.indices) data[at] += v
        }
    }

    private fun render(kind: SoundKind): ShortArray {
        val parts = mutableListOf<(Mix) -> Unit>()
        var length = 0.0
        fun knock(freq: Double, vol: Double, delay: Double = 0.0) {
            length = max(length, delay + 0.08); parts += { knockInto(it, freq, vol, delay) }
        }
        fun tone(freq: Double, dur: Double, vol: Double, delay: Double = 0.0) {
            length = max(length, delay + dur); parts += { toneInto(it, freq, dur, vol, delay) }
        }
        when (kind) {
            SoundKind.MOVE -> knock(1500.0, 1.4)
            SoundKind.CAPTURE -> { knock(1100.0, 1.6); knock(700.0, 1.2, 0.05) }
            SoundKind.CHECK -> { knock(1500.0, 1.4); tone(988.0, 0.25, 0.12, 0.04) }
            SoundKind.WIN -> listOf(523.0, 659.0, 784.0, 1047.0).forEachIndexed { i, f -> tone(f, 0.35, 0.13, i * 0.11) }
            SoundKind.LOSE -> listOf(440.0, 370.0, 311.0).forEachIndexed { i, f -> tone(f, 0.4, 0.12, i * 0.16) }
            SoundKind.DRAW -> { tone(587.0, 0.3, 0.12); tone(587.0, 0.35, 0.12, 0.18) }
            SoundKind.LOW_TIME -> { tone(1319.0, 0.12, 0.1); tone(1319.0, 0.12, 0.1, 0.16) }
        }
        val mix = Mix(length + 0.05, rate)
        parts.forEach { it(mix) }
        return ShortArray(mix.data.size) { i -> (mix.data[i].coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort() }
    }

    /** Noise with a fast decay through a band-pass filter (RBJ biquad, like a Web Audio BiquadFilter). */
    private fun knockInto(mix: Mix, freq: Double, vol: Double, delay: Double) {
        val len = (rate * 0.08).toInt()
        val start = (delay * rate).toInt()
        val q = 2.5
        val w0 = 2 * PI * freq / rate
        val alpha = sin(w0) / (2 * q)
        val a0 = 1 + alpha
        val b0 = alpha / a0
        val b2 = -alpha / a0
        val a1 = -2 * cos(w0) / a0
        val a2 = (1 - alpha) / a0
        var x1 = 0.0; var x2 = 0.0; var y1 = 0.0; var y2 = 0.0
        val rnd = Random(freq.toInt())
        for (i in 0 until len) {
            val x = (rnd.nextDouble() * 2 - 1) * (1 - i.toDouble() / len).pow(4)
            val y = b0 * x + b2 * x2 - a1 * y1 - a2 * y2
            x2 = x1; x1 = x; y2 = y1; y1 = y
            mix.add(start + i, (y * vol).toFloat())
        }
    }

    /** Triangle wave with a 15 ms attack and an exponential fade, like tone() in chess.js. */
    private fun toneInto(mix: Mix, freq: Double, dur: Double, vol: Double, delay: Double) {
        val start = (delay * rate).toInt()
        val n = (dur * rate).toInt()
        val attack = 0.015 * rate
        for (i in 0 until n) {
            val t = i.toDouble() / rate
            val phase = (t * freq) % 1.0
            val tri = 4 * abs(phase - 0.5) - 1
            val env = if (i < attack) vol * i / attack
            else vol * (0.0001 / vol).pow((i - attack) / (n - attack))
            mix.add(start + i, (tri * env).toFloat())
        }
    }
}
