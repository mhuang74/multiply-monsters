package com.mhuang.multiplymonsters.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

enum class SoundKind { TAP, CORRECT, WRONG, LEVEL_UP, WIN }

/**
 * Tiny offline synthesizer: short, soft sine/triangle melodies rendered as PCM
 * and played with AudioTrack. No audio assets, no permissions, never throws
 * into the UI.
 */
class SoundEffects {
    @Volatile
    var enabled: Boolean = true

    private val executor = Executors.newSingleThreadExecutor()

    fun play(kind: SoundKind) {
        if (!enabled) return
        try {
            executor.execute { renderAndPlay(kind) }
        } catch (_: Exception) {
            // Ignore: sound is optional.
        }
    }

    private fun renderAndPlay(kind: SoundKind) {
        try {
            val pcm = Synth.render(kind)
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
                        .setSampleRate(Synth.SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(pcm.size * 2)
                .build()
            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep((pcm.size * 1000L / Synth.SAMPLE_RATE) + 80)
            track.release()
        } catch (_: Exception) {
            // Ignore: sound is optional.
        }
    }
}

private object Synth {
    const val SAMPLE_RATE = 22050

    private data class Note(val freq: Double, val ms: Int, val gain: Double = 0.22)

    fun render(kind: SoundKind): ShortArray {
        val notes: List<Note> = when (kind) {
            SoundKind.TAP -> listOf(Note(880.0, 40, 0.10))
            SoundKind.CORRECT -> listOf(Note(659.3, 80), Note(880.0, 80), Note(1174.7, 130))
            SoundKind.WRONG -> listOf(Note(293.7, 130, 0.16), Note(246.9, 170, 0.16))
            SoundKind.LEVEL_UP -> listOf(Note(784.0, 80), Note(987.8, 80), Note(1174.7, 80), Note(1568.0, 170))
            SoundKind.WIN -> listOf(
                Note(523.3, 100), Note(659.3, 100), Note(784.0, 100),
                Note(1046.5, 140), Note(1318.5, 140), Note(1046.5, 320, 0.20),
            )
        }
        val totalSamples = notes.sumOf { it.ms * SAMPLE_RATE / 1000 }
        val out = ShortArray(totalSamples)
        var offset = 0
        for (note in notes) {
            val count = note.ms * SAMPLE_RATE / 1000
            for (i in 0 until count) {
                val t = i.toDouble() / SAMPLE_RATE
                val attack = (i / (0.008 * SAMPLE_RATE)).coerceAtMost(1.0)
                val decay = exp(-3.2 * i / count)
                val wave = sin(2 * PI * note.freq * t) * 0.85 + sin(4 * PI * note.freq * t) * 0.15
                val sample = wave * attack * decay * note.gain
                val value = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt()
                if (offset + i < out.size) out[offset + i] = value.toShort()
            }
            offset += count
        }
        return out
    }
}
