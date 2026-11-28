package com.denberg28.buildmaker.data

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.denberg28.buildmaker.domain.SoundCue
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

// Audio — Procedural 16-bit PCM gothic ARPG SFX & dark ambient music synthesizer
// Runs strictly off the UI thread with bounded buffers and safe guards against audio hardware errors.
class SoundSynth {

    @Volatile
    var muted: Boolean = false

    @Volatile
    var ambientMuted: Boolean = false
        set(value) {
            field = value
            if (value) stopAmbientLoop() else if (ambientRunningRequested) startAmbientLoop()
        }

    private val sfxExecutor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "ashen-sfx-worker").apply { isDaemon = true }
    }
    private val pcmCache = mutableMapOf<SoundCue, ShortArray>()
    private var lastCueTimeMs = mutableMapOf<SoundCue, Long>()
    private var ambientThread: Thread? = null
    @Volatile
    private var ambientActive: Boolean = false
    @Volatile
    private var ambientRunningRequested: Boolean = false

    init {
        sfxExecutor.execute {
            runCatching { prebuildBuffers() }
        }
    }

    fun play(cue: SoundCue) {
        if (muted) return
        val now = System.currentTimeMillis()
        val prev = lastCueTimeMs[cue] ?: 0L
        if (now - prev < 65L) return
        lastCueTimeMs[cue] = now

        sfxExecutor.execute {
            runCatching {
                val samples = pcmCache[cue] ?: synthesizeCue(cue).also { pcmCache[cue] = it }
                playPcmOneShot(samples)
            }
        }
    }

    fun startAmbientLoop() {
        ambientRunningRequested = true
        if (muted || ambientMuted || ambientActive) return
        ambientActive = true
        ambientThread = Thread({
            runCatching {
                val buf = synthesizeDarkTristramLoop()
                val minBuf = AudioTrack.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(4096)
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
                try {
                    track.play()
                    var offset = 0
                    val chunk = 2048
                    while (ambientActive && !muted && !ambientMuted && !Thread.currentThread().isInterrupted) {
                        val len = minOf(chunk, buf.size - offset)
                        val written = track.write(buf, offset, len)
                        if (written <= 0) break
                        offset += written
                        if (offset >= buf.size) offset = 0
                    }
                } finally {
                    runCatching { track.stop() }
                    runCatching { track.release() }
                }
            }
            ambientActive = false
        }, "ashen-ambient-audio").apply {
            isDaemon = true
            start()
        }
    }

    fun stopAmbientLoop() {
        ambientActive = false
        ambientThread?.interrupt()
        ambientThread = null
    }

    fun pauseAmbient() {
        ambientActive = false
        ambientThread?.interrupt()
        ambientThread = null
    }

    fun resumeAmbient() {
        if (ambientRunningRequested && !muted && !ambientMuted) {
            startAmbientLoop()
        }
    }

    fun release() {
        ambientRunningRequested = false
        stopAmbientLoop()
        runCatching { sfxExecutor.shutdownNow() }
    }

    private fun prebuildBuffers() {
        SoundCue.entries.forEach { cue ->
            pcmCache[cue] = synthesizeCue(cue)
        }
    }

    private fun playPcmOneShot(samples: ShortArray) {
        if (samples.isEmpty()) return
        val byteLen = samples.size * 2
        val minBuf = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(2048)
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
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(maxOf(byteLen, minBuf))
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        try {
            track.write(samples, 0, samples.size)
            track.play()
            val durationMs = ((samples.size.toLong() * 1000L) / SAMPLE_RATE).coerceIn(30L, 750L)
            Thread.sleep(durationMs + 25L)
        } finally {
            runCatching { track.stop() }
            runCatching { track.release() }
        }
    }

    // DSP — Procedural dark-fantasy sound effect synthesis
    private fun synthesizeCue(cue: SoundCue): ShortArray {
        val rng = Random(cue.ordinal * 1337 + 7)
        return when (cue) {
            SoundCue.MELEE_SWING -> renderBuffer(0.14) { t, dur ->
                val env = sin(PI * (t / dur)).pow(1.4) * exp(-t * 9.0)
                val whoosh = (rng.nextDouble() * 2.0 - 1.0) * 0.55
                val bladeRing = sin(2.0 * PI * (540.0 - t * 1800.0) * t) * 0.35
                (whoosh + bladeRing) * env * 0.65
            }
            SoundCue.SPELL_CAST -> renderBuffer(0.22) { t, _ ->
                val env = (1.0 - exp(-t * 45.0)) * exp(-t * 11.0)
                val freq = 320.0 + 480.0 * (1.0 - exp(-t * 12.0))
                val tone = sin(2.0 * PI * freq * t) * 0.5 + sin(2.0 * PI * freq * 1.5 * t) * 0.25
                val crackle = (rng.nextDouble() * 2.0 - 1.0) * 0.22
                (tone + crackle) * env * 0.62
            }
            SoundCue.MONSTER_HIT -> renderBuffer(0.11) { t, _ ->
                val env = exp(-t * 28.0)
                val thud = sin(2.0 * PI * (155.0 - t * 650.0).coerceAtLeast(45.0) * t) * 0.78
                val crunch = (rng.nextDouble() * 2.0 - 1.0) * 0.35 * exp(-t * 42.0)
                (thud + crunch) * env * 0.72
            }
            SoundCue.MONSTER_DEATH -> renderBuffer(0.26) { t, _ ->
                val env = exp(-t * 8.5)
                val groan = sin(2.0 * PI * (145.0 * exp(-t * 4.5)) * t) * 0.6 +
                    sin(2.0 * PI * (92.0 * exp(-t * 3.0)) * t) * 0.35
                val rattle = (rng.nextDouble() * 2.0 - 1.0) * 0.22 * exp(-t * 15.0)
                (groan + rattle) * env * 0.68
            }
            SoundCue.POTION_DRINK -> renderBuffer(0.24) { t, _ ->
                // Classic liquid gulp: bubbly rising sine bursts
                val env = sin(PI * (t / 0.24).coerceIn(0.0, 1.0))
                val bubbleFreq = 260.0 + 340.0 * (t / 0.24) + 95.0 * sin(2.0 * PI * 22.0 * t)
                sin(2.0 * PI * bubbleFreq * t) * env * 0.55
            }
            SoundCue.LOOT_DROP -> renderBuffer(0.16) { t, _ ->
                val env = exp(-t * 18.0)
                val clank = sin(2.0 * PI * 760.0 * t) * 0.4 + sin(2.0 * PI * 1190.0 * t) * 0.35 +
                    (rng.nextDouble() * 2.0 - 1.0) * 0.2 * exp(-t * 35.0)
                clank * env * 0.52
            }
            SoundCue.RUNE_OR_UNIQUE_DROP -> renderBuffer(0.55) { t, _ ->
                // Iconic Diablo II deep metallic shrine/rune bell chord
                val env = exp(-t * 4.2)
                val partials = sin(2.0 * PI * 587.33 * t) * 0.42 +
                    sin(2.0 * PI * 880.0 * t) * 0.30 +
                    sin(2.0 * PI * 1174.66 * t) * 0.22 +
                    sin(2.0 * PI * 1760.0 * t) * 0.14 * exp(-t * 9.0)
                partials * env * 0.78
            }
            SoundCue.GOLD_PICKUP -> renderBuffer(0.18) { t, _ ->
                val p1 = if (t < 0.08) exp(-t * 28.0) * (sin(2.0 * PI * 2240.0 * t) + 0.5 * sin(2.0 * PI * 3380.0 * t)) else 0.0
                val t2 = t - 0.055
                val p2 = if (t2 > 0.0) exp(-t2 * 24.0) * (sin(2.0 * PI * 2680.0 * t2) + 0.5 * sin(2.0 * PI * 4020.0 * t2)) else 0.0
                (p1 + p2) * 0.34
            }
            SoundCue.LEVEL_UP -> renderBuffer(0.65) { t, _ ->
                // Heroic D-minor -> D-major gothic brass/organ swell
                val env = (1.0 - exp(-t * 16.0)) * exp(-t * 3.1)
                val chord = sin(2.0 * PI * 293.66 * t) * 0.36 +
                    sin(2.0 * PI * 440.0 * t) * 0.30 +
                    sin(2.0 * PI * 587.33 * t) * 0.26 +
                    sin(2.0 * PI * 739.99 * t) * 0.20 * (1.0 - exp(-t * 6.0))
                chord * env * 0.75
            }
            SoundCue.PORTAL_OPEN -> renderBuffer(0.42) { t, dur ->
                val env = sin(PI * (t / dur).coerceIn(0.0, 1.0))
                val shimmer = sin(2.0 * PI * (220.0 + 380.0 * t) * t) * 0.45 +
                    sin(2.0 * PI * (445.0 + 520.0 * t) * t) * 0.30
                val wind = (rng.nextDouble() * 2.0 - 1.0) * 0.20
                (shimmer + wind) * env * 0.58
            }
            SoundCue.SHRINE_ACTIVATE -> renderBuffer(0.48) { t, _ ->
                val env = (1.0 - exp(-t * 18.0)) * exp(-t * 4.5)
                val choir = sin(2.0 * PI * 329.63 * t) * 0.4 +
                    sin(2.0 * PI * 493.88 * t) * 0.35 +
                    sin(2.0 * PI * 659.25 * t) * 0.25
                choir * env * 0.65
            }
            SoundCue.HERO_DEATH -> renderBuffer(0.72) { t, _ ->
                val env = exp(-t * 2.8)
                val bell = sin(2.0 * PI * 110.0 * t) * 0.55 +
                    sin(2.0 * PI * 164.81 * t) * 0.30 +
                    sin(2.0 * PI * 233.08 * t) * 0.22 // ominous tritone/minor overtone
                bell * env * 0.80
            }
        }
    }

    // DSP — Subtle dark Tristram-style acoustic minor arpeggio + low sanctuary drone (~8s seamless loop)
    private fun synthesizeDarkTristramLoop(): ShortArray {
        // D minor / harmonic minor haunting arpeggio notes (Hz)
        val notes = doubleArrayOf(
            146.83, 220.00, 261.63, 329.63, 293.66, 220.00, 174.61, 220.00,
            130.81, 196.00, 246.94, 293.66, 261.63, 196.00, 155.56, 220.00
        )
        val noteDur = 0.52
        val totalDur = notes.size * noteDur
        val count = (totalDur * SAMPLE_RATE).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            // Soft gothic wind/cathedral bass drone on D2 (73.4 Hz)
            val drone = (sin(2.0 * PI * 73.42 * t) * 0.14 + sin(2.0 * PI * 110.0 * t) * 0.06) *
                (0.75 + 0.25 * sin(2.0 * PI * t / totalDur))
            // Plucked acoustic guitar harmonics
            val noteIdx = (t / noteDur).toInt().coerceIn(0, notes.lastIndex)
            val localT = t - noteIdx * noteDur
            val f = notes[noteIdx]
            val pluckEnv = (1.0 - exp(-localT * 90.0)) * exp(-localT * 4.4)
            val guitar = (sin(2.0 * PI * f * localT) * 0.55 +
                sin(2.0 * PI * f * 2.0 * localT) * 0.26 * exp(-localT * 4.0) +
                sin(2.0 * PI * f * 3.0 * localT) * 0.12 * exp(-localT * 7.0)) * pluckEnv * 0.24
            val sample = ((drone + guitar) * 0.65).coerceIn(-0.95, 0.95)
            out[i] = (sample * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun renderBuffer(durationSec: Double, generator: (Double, Double) -> Double): ShortArray {
        val count = (durationSec * SAMPLE_RATE).toInt().coerceAtLeast(1)
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val v = generator(t, durationSec).coerceIn(-0.98, 0.98)
            out[i] = (v * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    companion object {
        private const val SAMPLE_RATE = 22_050
    }
}
