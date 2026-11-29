package com.denberg28.buildmaker.data

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.denberg28.buildmaker.domain.SoundCue
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

// Audio — Low-latency 8-voice polyphonic 16-bit PCM gothic SFX + Tristram ambient mixer
// Uses a single continuous MODE_STREAM AudioTrack off the UI thread so rapid combat SFX never block or clip.
class SoundSynth {

    private class ActiveVoice(val samples: FloatArray, var cursor: Int = 0, val gain: Float = 1f)

    @Volatile
    var muted: Boolean = false

    @Volatile
    var ambientMuted: Boolean = false

    private val sfxCache = mutableMapOf<SoundCue, FloatArray>()
    private val activeVoices = CopyOnWriteArrayList<ActiveVoice>()
    private val lastCueMs = mutableMapOf<SoundCue, Long>()

    @Volatile
    private var running: Boolean = false
    @Volatile
    private var paused: Boolean = false
    private var mixerThread: Thread? = null
    private var ambientBuffer: FloatArray = FloatArray(0)
    private var ambientCursor: Int = 0

    fun startAmbientLoop() {
        paused = false
        if (running) return
        running = true
        mixerThread = Thread({
            runCatching { runAudioMixerLoop() }
            running = false
        }, "ashen-pcm-mixer").apply {
            isDaemon = true
            start()
        }
    }

    fun stopAmbientLoop() {
        running = false
        activeVoices.clear()
        mixerThread?.interrupt()
        mixerThread = null
    }

    fun pauseAmbient() {
        paused = true
        activeVoices.clear()
    }

    fun resumeAmbient() {
        paused = false
        if (!running) startAmbientLoop()
    }

    fun play(cue: SoundCue) {
        if (muted || paused) return
        val now = System.currentTimeMillis()
        synchronized(lastCueMs) {
            val prev = lastCueMs[cue] ?: 0L
            if (now - prev < 45L) return
            lastCueMs[cue] = now
        }
        val buf = synchronized(sfxCache) {
            sfxCache[cue] ?: synthesizeCue(cue).also { sfxCache[cue] = it }
        }
        if (activeVoices.size >= MAX_VOICES) {
            activeVoices.removeAt(0)
        }
        activeVoices.add(ActiveVoice(buf, 0, gain = 0.85f))
        if (!running) startAmbientLoop()
    }

    fun release() {
        stopAmbientLoop()
    }

    private fun runAudioMixerLoop() {
        // Prebuild SFX and dark ambient soundtrack off the UI thread
        synchronized(sfxCache) {
            SoundCue.entries.forEach { cue ->
                if (!sfxCache.containsKey(cue)) sfxCache[cue] = synthesizeCue(cue)
            }
        }
        if (ambientBuffer.isEmpty()) {
            ambientBuffer = synthesizeTristramSoundtrack()
        }

        val minBuf = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(2048)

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

        val mixBuf = ShortArray(CHUNK_SAMPLES)
        try {
            track.play()
            while (running && !Thread.currentThread().isInterrupted) {
                if (paused || muted) {
                    Thread.sleep(60L)
                    continue
                }
                val amb = ambientBuffer
                val ambEnabled = !ambientMuted && amb.isNotEmpty()
                val voicesSnapshot = activeVoices.toList()
                val finished = mutableListOf<ActiveVoice>()

                for (i in 0 until CHUNK_SAMPLES) {
                    var sum = 0f
                    if (ambEnabled) {
                        sum += amb[ambientCursor] * 0.42f
                        ambientCursor++
                        if (ambientCursor >= amb.size) ambientCursor = 0
                    }
                    for (v in voicesSnapshot) {
                        val c = v.cursor
                        if (c < v.samples.size) {
                            sum += v.samples[c] * v.gain
                            v.cursor = c + 1
                        }
                    }
                    // Warm soft-clipping limiter prevents digital harshness when many hits overlap
                    val limited = tanh(sum.toDouble() * 1.15).toFloat()
                    mixBuf[i] = (limited * 30000f).toInt().coerceIn(-32767, 32767).toShort()
                }

                for (v in voicesSnapshot) {
                    if (v.cursor >= v.samples.size) finished.add(v)
                }
                if (finished.isNotEmpty()) activeVoices.removeAll(finished.toSet())

                val written = track.write(mixBuf, 0, CHUNK_SAMPLES)
                if (written < 0) break
            }
        } finally {
            runCatching { track.stop() }
            runCatching { track.release() }
        }
    }

    // DSP — Rich dark-fantasy SFX waveforms (float -1..1)
    private fun synthesizeCue(cue: SoundCue): FloatArray {
        val rng = Random(cue.ordinal * 4099 + 19)
        return when (cue) {
            SoundCue.MELEE_SWING -> renderLowPass(0.15, alpha = 0.28) { t, dur ->
                val env = sin(PI * (t / dur)).pow(1.2) * exp(-t * 8.0)
                val air = (rng.nextDouble() * 2.0 - 1.0) * 0.7
                val steel = sin(2.0 * PI * (680.0 - t * 2200.0).coerceAtLeast(180.0) * t) * 0.35
                (air + steel) * env * 0.72
            }
            SoundCue.SPELL_CAST -> renderLowPass(0.26, alpha = 0.35) { t, _ ->
                val env = (1.0 - exp(-t * 40.0)) * exp(-t * 9.5)
                val f = 280.0 + 520.0 * (1.0 - exp(-t * 10.0))
                val magic = sin(2.0 * PI * f * t) * 0.45 + sin(2.0 * PI * f * 1.498 * t) * 0.28 +
                    sin(2.0 * PI * f * 2.0 * t) * 0.14
                val spark = (rng.nextDouble() * 2.0 - 1.0) * 0.25 * exp(-t * 18.0)
                (magic + spark) * env * 0.68
            }
            SoundCue.MONSTER_HIT -> renderLowPass(0.13, alpha = 0.22) { t, _ ->
                val env = exp(-t * 24.0)
                val punch = sin(2.0 * PI * (145.0 * exp(-t * 14.0) + 42.0) * t) * 0.85
                val snap = (rng.nextDouble() * 2.0 - 1.0) * 0.48 * exp(-t * 38.0)
                (punch + snap) * env * 0.82
            }
            SoundCue.MONSTER_DEATH -> renderLowPass(0.32, alpha = 0.20) { t, _ ->
                val env = exp(-t * 7.2)
                val sub = sin(2.0 * PI * (135.0 * exp(-t * 3.8) + 38.0) * t) * 0.65
                val grit = sin(2.0 * PI * (88.0 * exp(-t * 2.4) + 30.0) * t) * 0.35 +
                    (rng.nextDouble() * 2.0 - 1.0) * 0.28 * exp(-t * 12.0)
                (sub + grit) * env * 0.74
            }
            SoundCue.POTION_DRINK -> renderLowPass(0.28, alpha = 0.42) { t, dur ->
                val env = sin(PI * (t / dur).coerceIn(0.0, 1.0))
                val glug = 240.0 + 380.0 * (t / dur) + 110.0 * sin(2.0 * PI * 24.0 * t)
                (sin(2.0 * PI * glug * t) * 0.65 + sin(2.0 * PI * glug * 1.5 * t) * 0.25) * env * 0.62
            }
            SoundCue.LOOT_DROP -> renderLowPass(0.18, alpha = 0.48) { t, _ ->
                val env = exp(-t * 17.0)
                val clank = sin(2.0 * PI * 820.0 * t) * 0.38 + sin(2.0 * PI * 1310.0 * t) * 0.32 +
                    (rng.nextDouble() * 2.0 - 1.0) * 0.22 * exp(-t * 32.0)
                clank * env * 0.55
            }
            SoundCue.RUNE_OR_UNIQUE_DROP -> renderLowPass(0.68, alpha = 0.55) { t, _ ->
                // Iconic resonant Diablo II cathedral bell / stone chime
                val env = exp(-t * 3.4)
                val chime = sin(2.0 * PI * 587.33 * t) * 0.40 +
                    sin(2.0 * PI * 880.0 * t) * 0.28 +
                    sin(2.0 * PI * 1174.66 * t) * 0.22 +
                    sin(2.0 * PI * 1760.0 * t) * 0.14 * exp(-t * 7.5) +
                    sin(2.0 * PI * 293.66 * t) * 0.24 * exp(-t * 2.4)
                chime * env * 0.84
            }
            SoundCue.GOLD_PICKUP -> renderLowPass(0.20, alpha = 0.65) { t, _ ->
                val c1 = if (t < 0.09) exp(-t * 26.0) * (sin(2.0 * PI * 2349.3 * t) + 0.45 * sin(2.0 * PI * 3520.0 * t)) else 0.0
                val t2 = t - 0.055
                val c2 = if (t2 > 0.0) exp(-t2 * 22.0) * (sin(2.0 * PI * 2793.8 * t2) + 0.45 * sin(2.0 * PI * 4186.0 * t2)) else 0.0
                (c1 + c2) * 0.36
            }
            SoundCue.LEVEL_UP -> renderLowPass(0.82, alpha = 0.46) { t, _ ->
                val env = (1.0 - exp(-t * 14.0)) * exp(-t * 2.5)
                val organ = sin(2.0 * PI * 146.83 * t) * 0.30 +
                    sin(2.0 * PI * 293.66 * t) * 0.32 +
                    sin(2.0 * PI * 440.0 * t) * 0.28 +
                    sin(2.0 * PI * 587.33 * t) * 0.24 +
                    sin(2.0 * PI * 739.99 * t) * 0.20 * (1.0 - exp(-t * 5.0))
                organ * env * 0.78
            }
            SoundCue.PORTAL_OPEN -> renderLowPass(0.46, alpha = 0.38) { t, dur ->
                val env = sin(PI * (t / dur).coerceIn(0.0, 1.0))
                val shimmer = sin(2.0 * PI * (210.0 + 360.0 * t) * t) * 0.42 +
                    sin(2.0 * PI * (420.0 + 500.0 * t) * t) * 0.28
                val wind = (rng.nextDouble() * 2.0 - 1.0) * 0.22
                (shimmer + wind) * env * 0.62
            }
            SoundCue.SHRINE_ACTIVATE -> renderLowPass(0.55, alpha = 0.40) { t, _ ->
                val env = (1.0 - exp(-t * 14.0)) * exp(-t * 3.8)
                val choir = sin(2.0 * PI * 293.66 * t) * 0.35 +
                    sin(2.0 * PI * 440.0 * t) * 0.32 +
                    sin(2.0 * PI * 659.25 * t) * 0.26
                choir * env * 0.68
            }
            SoundCue.HERO_DEATH -> renderLowPass(0.85, alpha = 0.28) { t, _ ->
                val env = exp(-t * 2.2)
                val bell = sin(2.0 * PI * 98.0 * t) * 0.52 +
                    sin(2.0 * PI * 146.83 * t) * 0.32 +
                    sin(2.0 * PI * 207.65 * t) * 0.22
                bell * env * 0.85
            }
            SoundCue.FORGE_SUCCESS -> renderLowPass(0.56, alpha = 0.55) { t, _ ->
                // Blacksmith anvil hammer strike -> shimmering triumphant fifth
                val anvil = exp(-t * 14.0) * (sin(2.0 * PI * 1046.5 * t) * 0.45 + sin(2.0 * PI * 1568.0 * t) * 0.35)
                val glow = if (t > 0.08) {
                    val tg = t - 0.08
                    exp(-tg * 4.5) * (sin(2.0 * PI * 587.33 * tg) * 0.35 + sin(2.0 * PI * 880.0 * tg) * 0.35 + sin(2.0 * PI * 1174.66 * tg) * 0.25)
                } else 0.0
                (anvil + glow) * 0.78
            }
            SoundCue.FORGE_FAIL -> renderLowPass(0.32, alpha = 0.22) { t, _ ->
                val env = exp(-t * 9.0)
                val clunk = sin(2.0 * PI * (180.0 - t * 220.0).coerceAtLeast(60.0) * t) * 0.65
                val fizz = (rng.nextDouble() * 2.0 - 1.0) * 0.38 * exp(-t * 12.0)
                (clunk + fizz) * env * 0.72
            }
        }
    }

    // DSP — Rich dark Tristram-style 12-string minor acoustic arpeggio + gothic cathedral choir pad (~12.8s seamless loop)
    private fun synthesizeTristramSoundtrack(): FloatArray {
        val notes = doubleArrayOf(
            // Bar 1 (D minor)
            146.83, 220.00, 293.66, 349.23, 329.63, 293.66, 220.00, 174.61,
            // Bar 2 (Bb / diminished gothic tension)
            116.54, 174.61, 233.08, 293.66, 261.63, 233.08, 174.61, 146.83,
            // Bar 3 (A harmonic minor)
            110.00, 164.81, 220.00, 277.18, 261.63, 220.00, 164.81, 138.59,
            // Bar 4 (Return to D minor)
            146.83, 220.00, 261.63, 329.63, 293.66, 220.00, 174.61, 146.83
        )
        val noteDur = 0.42
        val totalDur = notes.size * noteDur
        val count = (totalDur * SAMPLE_RATE).toInt()
        val out = FloatArray(count)
        var lp = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val loopPhase = t / totalDur
            // Warm cathedral bass drone + breathing minor fifth pad
            val swell = 0.65 + 0.35 * sin(2.0 * PI * loopPhase)
            val pad = (sin(2.0 * PI * 73.42 * t) * 0.22 +
                sin(2.0 * PI * 110.0 * t) * 0.10 +
                sin(2.0 * PI * 146.83 * t) * 0.07) * swell

            // 12-string chorused acoustic guitar pluck
            val idx = (t / noteDur).toInt().coerceIn(0, notes.lastIndex)
            val lt = t - idx * noteDur
            val f = notes[idx]
            val env = (1.0 - exp(-lt * 110.0)) * exp(-lt * 3.9)
            val str1 = sin(2.0 * PI * f * lt) * 0.50 +
                sin(2.0 * PI * f * 2.0 * lt) * 0.26 * exp(-lt * 3.5) +
                sin(2.0 * PI * f * 3.0 * lt) * 0.11 * exp(-lt * 6.0)
            // Subtle detuned 12-string shimmer
            val str2 = sin(2.0 * PI * (f * 1.003) * lt) * 0.22 * exp(-lt * 4.5)
            val raw = pad + (str1 + str2) * env * 0.34
            // Warm analog low-pass filter
            lp += 0.34 * (raw - lp)
            out[i] = lp.coerceIn(-0.95, 0.95).toFloat()
        }
        return out
    }

    private fun renderLowPass(durationSec: Double, alpha: Double, fn: (Double, Double) -> Double): FloatArray {
        val count = (durationSec * SAMPLE_RATE).toInt().coerceAtLeast(1)
        val out = FloatArray(count)
        var lp = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val raw = fn(t, durationSec)
            lp += alpha * (raw - lp)
            out[i] = lp.coerceIn(-0.98, 0.98).toFloat()
        }
        return out
    }

    companion object {
        private const val SAMPLE_RATE = 22_050
        private const val CHUNK_SAMPLES = 1024
        private const val MAX_VOICES = 8
    }
}
