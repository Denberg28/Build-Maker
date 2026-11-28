package com.denberg28.buildmaker.data

import android.media.AudioManager
import android.media.ToneGenerator
import com.denberg28.buildmaker.domain.SoundCue

// Audio — Lightweight zero-asset procedural SFX cues guarded against audio-hardware errors
// Toggle muted in GameViewModel to silence all game cues immediately.
class SoundSynth {

    @Volatile
    var muted: Boolean = false

    private var toneGenerator: ToneGenerator? = null
    private var lastPlayedMs: Long = 0L

    fun play(cue: SoundCue) {
        if (muted) return
        val now = System.currentTimeMillis()
        if (now - lastPlayedMs < 55L) return
        lastPlayedMs = now

        runCatching {
            val tg = toneGenerator ?: ToneGenerator(AudioManager.STREAM_MUSIC, 42).also { toneGenerator = it }
            when (cue) {
                SoundCue.MELEE_SWING -> tg.startTone(ToneGenerator.TONE_PROP_BEEP, 35)
                SoundCue.SPELL_CAST -> tg.startTone(ToneGenerator.TONE_PROP_ACK, 55)
                SoundCue.MONSTER_HIT -> tg.startTone(ToneGenerator.TONE_DTMF_1, 30)
                SoundCue.MONSTER_DEATH -> tg.startTone(ToneGenerator.TONE_DTMF_0, 75)
                SoundCue.POTION_DRINK -> tg.startTone(ToneGenerator.TONE_PROP_BEEP2, 95)
                SoundCue.LOOT_DROP -> tg.startTone(ToneGenerator.TONE_DTMF_8, 45)
                SoundCue.RUNE_OR_UNIQUE_DROP -> tg.startTone(ToneGenerator.TONE_CDMA_CONFIRM, 180)
                SoundCue.GOLD_PICKUP -> tg.startTone(ToneGenerator.TONE_DTMF_9, 40)
                SoundCue.LEVEL_UP -> tg.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 280)
                SoundCue.PORTAL_OPEN -> tg.startTone(ToneGenerator.TONE_SUP_CONFIRM, 140)
                SoundCue.SHRINE_ACTIVATE -> tg.startTone(ToneGenerator.TONE_PROP_PROMPT, 150)
                SoundCue.HERO_DEATH -> tg.startTone(ToneGenerator.TONE_SUP_ERROR, 320)
            }
        }
    }

    fun release() {
        runCatching { toneGenerator?.release() }
        toneGenerator = null
    }
}
