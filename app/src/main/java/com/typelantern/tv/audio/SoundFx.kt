package com.typelantern.tv.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.typelantern.tv.data.SettingsRepository
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sign
import kotlin.math.sin
import kotlin.random.Random

enum class Sfx { CLICK, THUD, CHIME, POP, LASER }

/**
 * Gentle sound effects. The sounds are synthesized once into tiny WAV files in the cache directory (no audio
 * assets to ship or license) and played through SoundPool for low latency. Respects the Settings toggles.
 */
class SoundFx(context: Context, private val settings: SettingsRepository) {
    private val pool = SoundPool.Builder()
        .setMaxStreams(6)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()
    private val ids = IntArray(Sfx.entries.size)
    @Volatile private var loaded = BooleanArray(Sfx.entries.size)

    init {
        val dir = File(context.cacheDir, "sfx").apply { mkdirs() }
        pool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) {
                val i = ids.indexOf(sampleId)
                if (i >= 0) loaded = loaded.copyOf().also { it[i] = true }
            }
        }
        Thread {
            for (s in Sfx.entries) {
                val f = File(dir, "${s.name.lowercase()}_v1.wav")
                if (!f.exists()) writeWav(f, Synth.render(s))
                ids[s.ordinal] = pool.load(f.absolutePath, 1)
            }
        }.apply { name = "sfx-init"; isDaemon = true }.start()
    }

    fun play(s: Sfx) {
        if (!settings.soundOn.value) return
        if (s == Sfx.CLICK && !settings.clicksOn.value) return
        if (!loaded[s.ordinal]) return
        val v = if (s == Sfx.CLICK) 0.35f else 0.8f
        pool.play(ids[s.ordinal], v, v, 1, 0, 1f)
    }

    private fun writeWav(file: File, pcm: ShortArray) {
        val bytes = ByteBuffer.allocate(44 + pcm.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        bytes.put("RIFF".toByteArray()).putInt(36 + pcm.size * 2).put("WAVE".toByteArray())
        bytes.put("fmt ".toByteArray()).putInt(16).putShort(1).putShort(1)
            .putInt(Synth.RATE).putInt(Synth.RATE * 2).putShort(2).putShort(16)
        bytes.put("data".toByteArray()).putInt(pcm.size * 2)
        pcm.forEach { bytes.putShort(it) }
        file.writeBytes(bytes.array())
    }
}

/** Tiny additive synth. Pure Kotlin so it is unit-testable. */
object Synth {
    const val RATE = 22050

    fun render(s: Sfx): ShortArray = when (s) {
        // Soft tick: short sine + a touch of noise.
        Sfx.CLICK -> gen(0.02) { t, rnd -> (sin(2 * PI * 1800 * t) * 0.6 + (rnd.nextDouble() - 0.5) * 0.4) * exp(-t * 260) * 0.5 }
        // Low, round "bump" for mistakes: falling pitch, quick decay. Deliberately not harsh.
        Sfx.THUD -> gen(0.16) { t, _ -> sin(2 * PI * (150 - 400 * t) * t) * exp(-t * 22) * 0.7 }
        // Three-note sparkle for milestones.
        Sfx.CHIME -> gen(0.8) { t, _ ->
            doubleArrayOf(1046.5, 1318.5, 1568.0).withIndex().sumOf { (i, f) ->
                val tt = t - i * 0.09
                if (tt < 0) 0.0 else (sin(2 * PI * f * tt) + 0.3 * sin(4 * PI * f * tt)) * exp(-tt * 6)
            } * 0.28
        }
        // Rising blip for balloon pops / meteor hits.
        Sfx.POP -> gen(0.09) { t, _ -> sin(2 * PI * (500 + 5000 * t) * t) * sin(PI * t / 0.09) * 0.6 }
        // Short falling zap for lasers.
        Sfx.LASER -> gen(0.11) { t, _ -> sign(sin(2 * PI * (1800 - 6000 * t) * t)) * exp(-t * 25) * 0.18 }
    }

    private inline fun gen(seconds: Double, f: (t: Double, rnd: Random) -> Double): ShortArray {
        val n = (seconds * RATE).toInt()
        val rnd = Random(1)
        return ShortArray(n) { i ->
            val fade = if (i > n - 64) (n - i) / 64.0 else 1.0 // avoid a click at the end
            (f(i.toDouble() / RATE, rnd) * fade).coerceIn(-1.0, 1.0).times(Short.MAX_VALUE).toInt().toShort()
        }
    }
}
