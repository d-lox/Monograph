package com.dlox.monograph.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Mechanical typewriter sounds synthesised on-device as tiny PCM WAV files, so the
 * app ships with zero audio assets and every key gets its own strike.
 *
 * Each strike is built from the same parts a real typewriter makes:
 *  - the crisp snap of the typebar hitting the platen,
 *  - the resonant metallic clack of the typebar and segment,
 *  - a short low thud from the platen and key lever bottoming out,
 *  - a quiet release tick as the linkage resets.
 * No two keys use the same synthesis seed, so a sentence never sounds looped.
 */
class SoundEngine(context: Context) {

    private val cacheDir = File(context.applicationContext.cacheDir, "sounds").apply { mkdirs() }
    private val pool: SoundPool = SoundPool.Builder()
        .setMaxStreams(16)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val keyIds = IntArray(KEY_VARIANTS)
    private val spaceIds = IntArray(SPACE_VARIANTS)
    private val backIds = IntArray(BACK_VARIANTS)
    private var returnId = 0

    private val loadedCount = AtomicInteger(0)
    private val totalSamples = KEY_VARIANTS + SPACE_VARIANTS + BACK_VARIANTS + 1
    @Volatile private var ready = false
    private var lastKey = -1
    private var lastSpace = -1

    init {
        pool.setOnLoadCompleteListener { _, _, status ->
            if (status == 0 && loadedCount.incrementAndGet() >= totalSamples) {
                ready = true
            }
        }
        Thread {
            runCatching {
                // Drop samples from previous sound engines so the cache never plays stale audio.
                cacheDir.listFiles()?.forEach { f ->
                    if (f.name.endsWith(".wav") && !f.name.contains("_v${VERSION}_")) f.delete()
                }

                for (i in 0 until KEY_VARIANTS) {
                    val f = File(cacheDir, "key_v${VERSION}_$i.wav")
                    if (!f.exists() || f.length() < 256L) writeWav(f, keyStrike(101 + i * 37))
                    keyIds[i] = pool.load(f.absolutePath, 1)
                }
                for (i in 0 until SPACE_VARIANTS) {
                    val f = File(cacheDir, "space_v${VERSION}_$i.wav")
                    if (!f.exists() || f.length() < 256L) writeWav(f, spaceThunk(311 + i * 53))
                    spaceIds[i] = pool.load(f.absolutePath, 1)
                }
                for (i in 0 until BACK_VARIANTS) {
                    val f = File(cacheDir, "back_v${VERSION}_$i.wav")
                    if (!f.exists() || f.length() < 256L) writeWav(f, backspace(521 + i * 29))
                    backIds[i] = pool.load(f.absolutePath, 1)
                }
                val ret = File(cacheDir, "return_v${VERSION}.wav")
                if (!ret.exists() || ret.length() < 256L) writeWav(ret, carriageReturn(733))
                returnId = pool.load(ret.absolutePath, 1)
            }
        }.start()
    }

    fun playKey(volume: Float) {
        val idx = nextVariant(keyIds.size, lastKey)
        lastKey = idx
        play(keyIds[idx], volume * 0.92f, 0.992f..1.008f, 0.10f)
    }

    fun playSpace(volume: Float) {
        val idx = nextVariant(spaceIds.size, lastSpace)
        lastSpace = idx
        play(spaceIds[idx], volume * 0.95f, 0.994f..1.006f, 0.08f)
    }

    fun playReturn(volume: Float) = play(returnId, volume * 1.0f, 0.995f..1.005f, 0.05f)

    fun playBackspace(volume: Float) = play(backIds[nextVariant(backIds.size, -1)], volume * 0.82f, 0.99f..1.01f, 0.10f)

    private fun nextVariant(size: Int, last: Int): Int {
        if (size <= 1) return 0
        var n = Random.nextInt(size)
        if (n == last) n = (n + 1) % size
        return n
    }

    private fun play(id: Int, volume: Float, rateRange: ClosedFloatingPointRange<Float>, jitter: Float) {
        if (!ready || id == 0) return
        val rate = rateRange.start + Random.nextFloat() * (rateRange.endInclusive - rateRange.start)
        val gain = (volume * (1f - jitter + Random.nextFloat() * jitter * 2f)).coerceIn(0f, 1f)
        runCatching { pool.play(id, gain, gain, 1, 0, rate) }
    }

    fun release() {
        runCatching { pool.release() }
    }

    // ------------------------------------------------------------- synthesis

    private companion object {
        const val SAMPLE_RATE = 44100
        const val VERSION = 4
        const val KEY_VARIANTS = 6
        const val SPACE_VARIANTS = 2
        const val BACK_VARIANTS = 2
    }

    /** Chamberlin state-variable filter; its band output rings like struck metal. */
    private class Svf(freq: Float) {
        private val coef = (2f * sin(PI.toFloat() * freq / SAMPLE_RATE)).coerceAtMost(0.95f)
        private var low = 0f
        private var band = 0f

        fun bandpass(input: Float, q: Float): Float {
            low += coef * band
            val high = input - low - band / q
            band += coef * high
            return band
        }
    }

    private fun keyStrike(seed: Int): ShortArray {
        val rnd = Random(seed)
        val n = (SAMPLE_RATE * 0.115f).toInt()
        val buf = FloatArray(n)

        // Every strike is a little different: spring tension, typebar geometry, platen give.
        val pitch = 0.92f + rnd.nextFloat() * 0.17f
        val platenHz = (148f + rnd.nextFloat() * 48f) * pitch
        val barA = (1860f + rnd.nextFloat() * 540f) * pitch
        val barB = (3320f + rnd.nextFloat() * 760f) * pitch
        val ringHz = (4880f + rnd.nextFloat() * 980f) * pitch
        val q1 = 2.0f + rnd.nextFloat() * 0.7f
        val q2 = 3.0f + rnd.nextFloat() * 1.0f
        val releaseAt = 0.034f + rnd.nextFloat() * 0.018f

        val clackLow = Svf((1240f + rnd.nextFloat() * 420f) * pitch)
        val clackHigh = Svf((3680f + rnd.nextFloat() * 860f) * pitch)
        val releaseF = Svf((2480f + rnd.nextFloat() * 620f) * pitch)

        var prevNoise = 0f
        var platenPhase = 0f
        var phaseA = 0f
        var phaseB = 0f
        var phaseR = 0f
        var releasePhase = 0f

        for (i in 0 until n) {
            val t = i.toFloat() / SAMPLE_RATE
            val noise = rnd.nextFloat() * 2f - 1f
            val white = noise - prevNoise * 0.55f
            prevNoise = noise

            // 1. The snap of steel meeting paper.
            val snap = white * exp(-t / 0.0016f) * 1.0f

            // 2. Resonant clack of the typebar and its linkages.
            val clack = clackLow.bandpass(noise, q1) * exp(-t / 0.0085f) * 0.95f +
                clackHigh.bandpass(noise, q2) * exp(-t / 0.0045f) * 0.55f

            // 3. Platen thud: low, short, with a tiny downward pitch bend.
            val fDrop = platenHz * (1f - 0.22f * (t / 0.06f).coerceAtMost(1f))
            platenPhase += 2f * PI.toFloat() * fDrop / SAMPLE_RATE
            val thud = sin(platenPhase) * exp(-t / 0.024f)

            // 4. Metallic ring of the typebar, segment and pivot.
            phaseA += 2f * PI.toFloat() * barA / SAMPLE_RATE
            phaseB += 2f * PI.toFloat() * barB / SAMPLE_RATE
            phaseR += 2f * PI.toFloat() * ringHz / SAMPLE_RATE
            val ring = sin(phaseA) * exp(-t / 0.015f) * 0.34f +
                sin(phaseB) * exp(-t / 0.009f) * 0.22f +
                sin(phaseR) * exp(-t / 0.005f) * 0.12f

            // 5. The key lever bottoms out a moment after the strike.
            var release = 0f
            if (t > releaseAt) {
                val tt = t - releaseAt
                release = releaseF.bandpass(noise, 1.7f) * exp(-tt / 0.0032f) * 0.20f
                releasePhase += 2f * PI.toFloat() * (platenHz * 1.85f) / SAMPLE_RATE
                release += sin(releasePhase) * exp(-tt / 0.011f) * 0.12f
            }

            buf[i] = snap * 0.78f + clack * 0.90f + thud * 0.86f + ring * 0.78f + release
        }
        return finish(buf, peak = 0.92f, fadeOutMs = 9f)
    }

    private fun spaceThunk(seed: Int): ShortArray {
        val rnd = Random(seed)
        val n = (SAMPLE_RATE * 0.17f).toInt()
        val buf = FloatArray(n)
        val pitch = 0.94f + rnd.nextFloat() * 0.12f
        val hz = (88f + rnd.nextFloat() * 26f) * pitch
        val bodyF = Svf((520f + rnd.nextFloat() * 140f) * pitch)
        val topF = Svf((2560f + rnd.nextFloat() * 520f) * pitch)
        var prev = 0f
        var phase = 0f
        var phase2 = 0f
        for (i in 0 until n) {
            val t = i.toFloat() / SAMPLE_RATE
            val noise = rnd.nextFloat() * 2f - 1f
            val white = noise - prev * 0.5f
            prev = noise
            val f = hz * (1f - 0.18f * (t / 0.09f).coerceAtMost(1f))
            phase += 2f * PI.toFloat() * f / SAMPLE_RATE
            phase2 += 2f * PI.toFloat() * f * 2f / SAMPLE_RATE
            val thump = sin(phase) * exp(-t / 0.045f) + sin(phase2) * exp(-t / 0.022f) * 0.25f
            val knock = bodyF.bandpass(noise, 1.3f) * exp(-t / 0.016f) * 0.85f
            val snap = white * exp(-t / 0.0015f) * 0.5f + topF.bandpass(noise, 2.2f) * exp(-t / 0.004f) * 0.30f
            buf[i] = thump * 0.9f + knock + snap
        }
        return finish(buf, peak = 0.92f, fadeOutMs = 20f)
    }

    private fun backspace(seed: Int): ShortArray {
        val rnd = Random(seed)
        val n = (SAMPLE_RATE * 0.12f).toInt()
        val buf = FloatArray(n)
        val pitch = 0.95f + rnd.nextFloat() * 0.10f
        val zipF = Svf((2050f + rnd.nextFloat() * 380f) * pitch)
        val tickF = Svf((3180f + rnd.nextFloat() * 520f) * pitch)
        val lowF = Svf((360f + rnd.nextFloat() * 60f) * pitch)
        val secondAt = 0.028f + rnd.nextFloat() * 0.012f
        var prev = 0f
        var phase = 0f
        var phase2 = 0f
        for (i in 0 until n) {
            val t = i.toFloat() / SAMPLE_RATE
            val noise = rnd.nextFloat() * 2f - 1f
            val white = noise - prev * 0.5f
            prev = noise

            // First click: the carriage tooth releases.
            var v = white * exp(-t / 0.0014f) * 0.55f +
                zipF.bandpass(noise, 2.6f) * exp(-t / 0.0055f) * 0.85f +
                lowF.bandpass(noise, 1.4f) * exp(-t / 0.012f) * 0.75f
            phase += 2f * PI.toFloat() * (235f * pitch) / SAMPLE_RATE
            v += sin(phase) * exp(-t / 0.017f) * 0.55f

            // Second, softer tick as the tooth catches the next notch.
            if (t > secondAt) {
                val tt = t - secondAt
                v += white * exp(-tt / 0.0012f) * 0.35f +
                    tickF.bandpass(noise, 2.8f) * exp(-tt / 0.0035f) * 0.55f
                phase2 += 2f * PI.toFloat() * (300f * pitch) / SAMPLE_RATE
                v += sin(phase2) * exp(-tt / 0.010f) * 0.30f
            }
            buf[i] = v
        }
        return finish(buf, peak = 0.9f, fadeOutMs = 10f)
    }

    private fun carriageReturn(seed: Int): ShortArray {
        val rnd = Random(seed)
        val n = (SAMPLE_RATE * 0.70f).toInt()
        val buf = FloatArray(n)

        // 1. Carriage slide with the ratchet of the escapement, ~250 ms.
        var lp = 0f
        var lp2 = 0f
        val start = 0.015f
        val end = 0.27f
        for (i in 0 until n) {
            val t = i.toFloat() / SAMPLE_RATE
            if (t in start..end) {
                val u = (t - start) / (end - start)
                val s = sin(PI.toFloat() * u)
                val env = s * s
                val noise = rnd.nextFloat() * 2f - 1f
                lp += (noise - lp) * 0.10f
                lp2 += (noise - lp2) * 0.32f
                val sweep = 0.35f + 0.65f * s
                // escapement teeth: a fast mechanical flutter over the slide
                val tooth = ((t * 86f).toInt() and 1) == 0
                val grain = if (tooth) 1f else 0.42f
                buf[i] += (lp * (1f - sweep) * 0.9f + lp2 * sweep * 0.75f) * env * grain * 0.9f
            }
        }

        // 2. The carriage lands against the left margin with a low thunk.
        val thunkAt = 0.24f
        val thunkStart = (thunkAt * SAMPLE_RATE).toInt()
        for (i in thunkStart until n) {
            val tt = i.toFloat() / SAMPLE_RATE - thunkAt
            val f = 108f * (1f - 0.22f * (tt / 0.09f).coerceAtMost(1f))
            buf[i] += sin(2f * PI.toFloat() * f * tt) * exp(-tt / 0.035f) * 0.66f
            val noise = rnd.nextFloat() * 2f - 1f
            buf[i] += noise * exp(-tt / 0.003f) * 0.30f
        }

        // 3. The margin bell, a small steel bell with inharmonic partials.
        val bellAt = 0.19f
        val partials = floatArrayOf(2093f, 4186f, 5775f, 8510f, 11200f)
        val gains = floatArrayOf(0.55f, 0.18f, 0.22f, 0.10f, 0.06f)
        val taus = floatArrayOf(0.20f, 0.11f, 0.085f, 0.045f, 0.028f)
        val bellStart = (bellAt * SAMPLE_RATE).toInt()
        for (i in bellStart until n) {
            val tt = i.toFloat() / SAMPLE_RATE - bellAt
            var b = 0f
            for (k in partials.indices) {
                b += sin(2f * PI.toFloat() * partials[k] * tt) * gains[k] * exp(-tt / taus[k])
            }
            if (tt < 0.004f) b += (rnd.nextFloat() * 2f - 1f) * (1f - tt / 0.004f) * 0.22f
            buf[i] += b * 0.62f
        }
        return finish(buf, peak = 0.92f, fadeOutMs = 45f)
    }

    /** Peak-normalises, soft-clips and fades a raw float buffer into 16-bit PCM. */
    private fun finish(
        buf: FloatArray,
        peak: Float = 0.92f,
        fadeInMs: Float = 0.35f,
        fadeOutMs: Float = 8f,
    ): ShortArray {
        var maxAbs = 0f
        for (v in buf) {
            val a = abs(v)
            if (a > maxAbs) maxAbs = a
        }
        val gain = if (maxAbs > 1e-6f) peak / maxAbs else 1f
        // tanh gives the transient a warm, slightly compressed edge instead of digital clipping.
        val drive = 1.35f
        val norm = Math.tanh(drive.toDouble()).toFloat()
        val out = ShortArray(buf.size)
        for (i in buf.indices) {
            val shaped = (Math.tanh((buf[i] * gain * drive).toDouble()).toFloat()) / norm
            out[i] = (shaped.coerceIn(-1f, 1f) * 32000f).toInt().toShort()
        }
        val fadeIn = (SAMPLE_RATE * fadeInMs / 1000f).toInt().coerceAtLeast(1)
        val fadeOut = (SAMPLE_RATE * fadeOutMs / 1000f).toInt().coerceAtLeast(1)
        for (i in 0 until fadeIn.coerceAtMost(out.size)) {
            out[i] = (out[i] * (i.toFloat() / fadeIn)).toInt().toShort()
        }
        for (i in 0 until fadeOut.coerceAtMost(out.size)) {
            val idx = out.size - 1 - i
            out[idx] = (out[idx] * (i.toFloat() / fadeOut)).toInt().toShort()
        }
        return out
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
        putIntLE(24, SAMPLE_RATE); putIntLE(28, SAMPLE_RATE * 2); putShortLE(32, 2); putShortLE(34, 16)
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
