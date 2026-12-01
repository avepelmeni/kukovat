package com.kukovat.app

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.sin

/**
 * Если в res/raw лежат snd_win.mp3 / snd_laugh.mp3 (или .ogg/.wav) — играются они.
 * Иначе звук синтезируется кодом.
 */
object Sfx {
    private const val SR = 22050
    private var player: MediaPlayer? = null

    fun win(ctx: Context) = play(ctx, "snd_win") { fanfare() }
    fun laugh(ctx: Context) = play(ctx, "snd_laugh") { laugh() }
    fun chime(ctx: Context) = play(ctx, "snd_secret") { chimeSynth() }

    private fun play(ctx: Context, resName: String, synth: () -> ShortArray) {
        val id = ctx.resources.getIdentifier(resName, "raw", ctx.packageName)
        if (id != 0) {
            try {
                player?.release()
                player = MediaPlayer.create(ctx, id)?.also {
                    it.setOnCompletionListener { mp -> mp.release() }
                    it.start()
                }
                if (player != null) return
            } catch (_: Exception) {
            }
        }
        playPcm(synth())
    }

    private fun playPcm(data: ShortArray) {
        Thread {
            try {
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SR)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(data.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(data, 0, data.size)
                track.play()
                Thread.sleep(data.size * 1000L / SR + 250)
                track.release()
            } catch (_: Exception) {
            }
        }.start()
    }

    private fun tone(freqs: List<Double>, dur: Double, vol: Double = 0.35): ShortArray {
        val n = (SR * dur).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toDouble() / SR
            val env = minOf(1.0, t / 0.01) * minOf(1.0, (dur - t) / (dur * 0.4))
            var s = 0.0
            for (f in freqs) s += sin(2 * PI * f * t) + 0.3 * sin(4 * PI * f * t)
            out[i] = (s / freqs.size * vol * env * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun fanfare(): ShortArray =
        tone(listOf(523.0), 0.12) + tone(listOf(659.0), 0.12) + tone(listOf(784.0), 0.12) +
            tone(listOf(523.0, 659.0, 784.0, 1047.0), 0.8)

    private fun chimeSynth(): ShortArray =
        tone(listOf(659.0), 0.06) + tone(listOf(784.0), 0.06) + tone(listOf(1047.0), 0.06) +
            tone(listOf(1319.0, 1568.0), 0.22, 0.3)

    private fun laugh(): ShortArray {
        var out = ShortArray(0)
        var ph = 0.0
        for (k in 0 until 6) {
            val dur = if (k == 5) 0.35 else 0.12
            val base = 520.0 - k * 35.0
            val n = (SR * dur).toInt()
            val burst = ShortArray(n)
            for (i in 0 until n) {
                val t = i.toDouble() / SR
                val f = base * (1.0 - 0.25 * t / dur) + 12.0 * sin(2 * PI * 9.0 * t)
                ph += f / SR
                val saw = 2.0 * (ph - floor(ph)) - 1.0
                val env = sin(PI * t / dur)
                burst[i] = (saw * 0.3 * env * Short.MAX_VALUE).toInt().toShort()
            }
            out = out + burst + ShortArray((SR * 0.07).toInt())
        }
        return out
    }
}
