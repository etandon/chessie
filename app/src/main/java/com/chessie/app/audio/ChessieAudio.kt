package com.chessie.app.audio

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * Thin audio layer. Every call is best-effort: if TTS or tone generation is
 * unavailable the app keeps working silently.
 */
class ChessieAudio(context: Context) {

    private var tts: TextToSpeech? = null
    private var toneGenerator: ToneGenerator? = null
    private var ttsReady = false
    private var closed = false
    private var utterance = 0
    private var pendingSpeech: String? = null

    var soundEnabled: Boolean = true
    var voiceEnabled: Boolean = true

    init {
        toneGenerator = runCatching {
            ToneGenerator(AudioManager.STREAM_MUSIC, 65)
        }.getOrNull()
        runCatching {
            val engine = TextToSpeech(context.applicationContext) { status ->
                if (closed) return@TextToSpeech
                if (status == TextToSpeech.SUCCESS) {
                    ttsReady = true
                    runCatching {
                        tts?.language = Locale.US
                        tts?.setSpeechRate(0.94f)
                        tts?.setPitch(1.05f)
                    }
                    pendingSpeech?.let {
                        pendingSpeech = null
                        speak(it, flush = true)
                    }
                }
            }
            tts = engine
        }
    }

    fun move() = play(ToneGenerator.TONE_PROP_BEEP, 55)

    fun capture() = play(ToneGenerator.TONE_PROP_ACK, 85)

    fun star() = play(ToneGenerator.TONE_PROP_PROMPT, 170)

    fun gentleRetry() = play(ToneGenerator.TONE_PROP_BEEP2, 90)

    fun speak(text: String, flush: Boolean = true) {
        if (closed || !voiceEnabled || text.isBlank()) return
        if (!ttsReady) {
            pendingSpeech = text
            return
        }
        runCatching {
            tts?.speak(
                text,
                if (flush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD,
                null,
                "chessie-${utterance++}",
            )
        }
    }

    private fun play(tone: Int, durationMs: Int) {
        if (closed || !soundEnabled) return
        val generator = toneGenerator ?: return
        runCatching {
            generator.stopTone()
            generator.startTone(tone, durationMs)
        }
    }

    fun shutdown() {
        closed = true
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        runCatching { toneGenerator?.release() }
        toneGenerator = null
    }
}
