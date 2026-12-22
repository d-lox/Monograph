package com.dlox.monograph.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * Mechanical typewriter sounds synthesised on-device as tiny PCM WAV files, so the
 * app ships with zero audio assets and every key gets its own strike.
 */
class SoundEngine(context: Context) {

    private val cacheDir = File(context.applicationContext.cacheDir, "sounds").apply { mkdirs() }
    private val pool: SoundPool = SoundPool.Builder()
        .setMaxStreams(10)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    @Volatile private var keyId = 0
    @Volatile private var spaceId = 0
    @Volatile private var returnId = 0
    @Volatile private var backId = 0
    @Volatile private var ready = false

    init {
        Thread {
            runCatching {
                val key = File(cacheDir, "key.wav")
                val space = File(cacheDir, "space.wav")
                val ret = File(cacheDir, "return.wav")
                val back = File(cacheDir, "back.wav")
                if (!key.exists()) writeWav(key, keyClick())
                if (!space.exists()) writeWav(space, spaceThunk())
                if (!ret.exists()) writeWav(ret, carriageReturn())
                if (!back.exists()) writeWav(back, backspace())
                keyId = pool.load(key.absolutePath, 1)
                spaceId = pool.load(space.absolutePath, 1)
                returnId = pool.load(ret.absolutePath, 1)
                backId = pool.load(back.absolutePath, 1)
                ready = true
            }
        }.start()
    }

    fun playKey(volume: Float) = play(keyId, volume * 0.82f, 0.94f..1.06f)
    fun playSpace(volume: Float) = play(spaceId, volume * 0.9f, 0.97f..1.03f)
    fun playReturn(volume: Float) = play(returnId, volume * 0.95f, 0.98f..1.02f)
    fun playBackspace(volume: Float) = play(backId, volume * 0.7f, 0.95f..1.05f)

    private fun play(id: Int, volume: Float, rateRange: ClosedFloatingPointRange<Float>) {
        if (!ready || id == 0) return
        val rate = rateRange.start + Random.nextFloat() * (rateRange.endInclusive - rateRange.start)
        runCatching { pool.play(id, volume, volume, 1, 0, rate) }
    }

    fun release() {
        runCatching { pool.release() }
    }

    // ------------------------------------------------------------- synthesis

    private val sampleRate = 44100

    private fun keyClick(): ShortArray {
        val n = (sampleRate * 0.030).toInt()
        val out = ShortArray(n)
        var lp = 0f
        var hp = 0f
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val noise = Random.nextFloat() * 2f - 1f
            // metallic band-pass-ish noise: strike transient + body resonance
            lp += (noise - lp) * 0.45f
            hp = lp - hp * 0.08f
            val strike = exp(-t / 0.004f)
            val body = sin(2f * PI.toFloat() * 1650f * t) * exp(-t / 0.006f) * 0.35f
            val ring = sin(2f * PI.toFloat() * 3200f * t) * exp(-t / 0.003f) * 0.18f
            val v = (hp * strike * 0.85f + body + ring) * 0.9f
            out[i] = (v.coerceIn(-1f, 1f) * 32000).toInt().toShort()
        }
        applyFade(out)
        return out
    }

    private fun spaceThunk(): ShortArray {
        val n = (sampleRate * 0.060).toInt()
        val out = ShortArray(n)
        var lp = 0f
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val noise = Random.nextFloat() * 2f - 1f
            lp += (noise - lp) * 0.22f
            val thump = sin(2f * PI.toFloat() * (150f - 500f * t) * t) * exp(-t / 0.018f)
            val click = lp * exp(-t / 0.003f) * 0.6f
            val v = (thump * 0.9f + click) * 0.85f
            out[i] = (v.coerceIn(-1f, 1f) * 32000).toInt().toShort()
        }
        applyFade(out)
        return out
    }

    private fun backspace(): ShortArray {
        val n = (sampleRate * 0.036).toInt()
        val out = ShortArray(n)
        var lp = 0f
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val noise = Random.nextFloat() * 2f - 1f
            lp += (noise - lp) * 0.3f
            val body = sin(2f * PI.toFloat() * 820f * t) * exp(-t / 0.008f) * 0.5f
            val v = (lp * exp(-t / 0.004f) * 0.8f + body) * 0.75f
            out[i] = (v.coerceIn(-1f, 1f) * 32000).toInt().toShort()
        }
        applyFade(out)
        return out
    }

    private fun carriageReturn(): ShortArray {
        val n = (sampleRate * 0.24).toInt()
        val out = ShortArray(n)
        var lp = 0f
        var phase = 0f
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            var v = 0f
            // carriage slide: filtered noise sweep over ~170 ms
            if (t < 0.18f) {
                val env = sin(PI.toFloat() * (t / 0.18f)).pow(2)
                val noise = Random.nextFloat() * 2f - 1f
                lp += (noise - lp) * (0.06f + 0.25f * (t / 0.18f))
                v += lp * env * 0.9f
            }
            // thunk at the end of the line
            if (t > 0.13f) {
                val tt = t - 0.13f
                v += sin(2f * PI.toFloat() * 130f * tt) * exp(-tt / 0.022f) * 0.8f
                v += sin(2f * PI.toFloat() * (2200f + 300f * tt) * tt) * exp(-tt / 0.05f) * 0.18f * (1f - (tt / 0.07f).coerceIn(0f, 1f))
            }
            phase += 2f * PI.toFloat()
            out[i] = ((v * 0.85f).coerceIn(-1f, 1f) * 32000).toInt().toShort()
        }
        // small bell ding after the return for that vintage margin release
        val bellStart = (sampleRate * 0.165).toInt()
        for (i in bellStart until (bellStart + sampleRate * 0.06).toInt().coerceAtMost(n)) {
            val tt = (i - bellStart).toFloat() / sampleRate
            val bell = (sin(2f * PI.toFloat() * 2637f * tt) * 0.7f + sin(2f * PI.toFloat() * 5274f * tt) * 0.25f) *
                exp(-tt / 0.02f) * 0.16f
            val idx = out[i] / 32000f
            out[i] = ((idx + bell).coerceIn(-1f, 1f) * 32000).toInt().toShort()
        }
        applyFade(out)
        return out
    }

    private fun applyFade(buf: ShortArray) {
        val fade = (sampleRate * 0.004).toInt().coerceAtMost(buf.size / 3)
        for (i in 0 until fade) {
            val k = i.toFloat() / fade
            buf[i] = (buf[i] * k).toInt().toShort()
            buf[buf.size - 1 - i] = (buf[buf.size - 1 - i] * k).toInt().toShort()
        }
    }

    private fun writeWav(file: File, samples: ShortArray) {
        val dataSize = samples.size * 2
        val out = FileOutputStream(file)
        val header = ByteArray(44)
        fun putStr(offset: Int, s: String) { s.toByteArray(Charsets.US_ASCII).copyInto(header, offset) }
        fun putIntLE(offset: Int, v: Int) {
            header[offset] = (v and 0xff).toByte()
            header[offset + 1] = ((v shr 8) and 0xff).toByte()
            header[offset + 2] = ((v shr 16) and 0xff).toByte()
            header[offset + 3] = ((v shr 24) and 0xff).toByte()
        }
        fun putShortLE(offset: Int, v: Int) {
            header[offset] = (v and 0xff).toByte()
            header[offset + 1] = ((v shr 8) and 0xff).toByte()
        }
        putStr(0, "RIFF"); putIntLE(4, 36 + dataSize); putStr(8, "WAVE")
        putStr(12, "fmt "); putIntLE(16, 16); putShortLE(20, 1); putShortLE(22, 1)
        putIntLE(24, sampleRate); putIntLE(28, sampleRate * 2); putShortLE(32, 2); putShortLE(34, 16)
        putStr(36, "data"); putIntLE(40, dataSize)
        out.write(header)
        val pcm = ByteArray(dataSize)
        for (i in samples.indices) {
            val s = samples[i].toInt()
            pcm[i * 2] = (s and 0xff).toByte()
            pcm[i * 2 + 1] = ((s shr 8) and 0xff).toByte()
        }
        out.write(pcm)
        out.close()
    }
}
