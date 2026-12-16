package com.chessie.app.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import java.util.Locale

/**
 * Offline voice + tone layer with the same public call-site API as before.
 *
 * Speech plays bundled hash-named clips from `assets/voice/` on a single
 * reusable main-thread MediaPlayer through the pure [SpeechQueue] policy.
 * Android TextToSpeech is a best-effort, lazy fallback used only when a clip
 * asset is missing/corrupt or playback fails; normal flows never touch it.
 * ToneGenerator stays independent and is gated only by [soundEnabled].
 */
class ChessieAudio(context: Context) {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val queue = SpeechQueue()

    private var player: MediaPlayer? = null
    private var playerRequestId: Long = -1L
    private var playerRequestToken: Long = -1L

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var ttsLanguageOk = false
    private var ttsInitializing = false
    private var ttsInitFailed = false
    private var ttsPending: SpeechRequest? = null
    private var ttsRequest: SpeechRequest? = null

    private var toneGenerator: ToneGenerator? = null
    private var closed = false

    var soundEnabled: Boolean = true

    var voiceEnabled: Boolean = true
        set(value) {
            if (field == value) return
            field = value
            if (closed) return
            execute(queue.setEnabled(value))
        }

    var voice: ChessieVoice = ChessieVoice.DEFAULT
        set(value) {
            if (field == value) return
            field = value
            if (closed) return
            execute(queue.setVoice(value))
        }

    init {
        toneGenerator = runCatching {
            ToneGenerator(AudioManager.STREAM_MUSIC, 65)
        }.getOrNull()
    }

    fun move() = play(ToneGenerator.TONE_PROP_BEEP, 55)

    fun capture() = play(ToneGenerator.TONE_PROP_ACK, 85)

    fun star() = play(ToneGenerator.TONE_PROP_PROMPT, 170)

    fun gentleRetry() = play(ToneGenerator.TONE_PROP_BEEP2, 90)

    fun speak(text: String, flush: Boolean = true) {
        if (closed || !voiceEnabled || text.isBlank()) return
        execute(queue.speak(text, flush))
    }

    /** Stops the current clip/TTS and clears any pending line. */
    fun stopSpeech() {
        if (closed) return
        execute(queue.stop())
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
        if (closed) return
        closed = true
        execute(queue.shutdown())
        stopClip()
        stopTts()
        ttsPending = null
        ttsRequest = null
        ttsInitializing = false
        ttsInitFailed = true
        val engine = tts
        tts = null
        ttsReady = false
        ttsLanguageOk = false
        if (engine != null) {
            runCatching {
                engine.stop()
                engine.shutdown()
            }
        }
        runCatching { toneGenerator?.release() }
        toneGenerator = null
    }

    private fun execute(commands: List<SpeechCommand>) {
        for (command in commands) {
            when (command) {
                SpeechCommand.StopClip -> stopClip()
                SpeechCommand.StopTts -> stopTts()
                is SpeechCommand.PlayClip -> startClip(command.request)
                is SpeechCommand.SpeakTts -> startTts(command.request)
            }
        }
    }

    // ---- Bundled clip playback -------------------------------------------------

    private fun stopClip() {
        val mp = player
        player = null
        playerRequestId = -1L
        playerRequestToken = -1L
        if (mp != null) {
            runCatching {
                if (mp.isPlaying) mp.stop()
            }
            runCatching { mp.release() }
        }
    }

    private fun isCurrentClip(mp: MediaPlayer, request: SpeechRequest): Boolean {
        if (closed || !voiceEnabled) return false
        if (player !== mp || playerRequestId != request.id || playerRequestToken != request.token) {
            return false
        }
        val current = queue.current ?: return false
        return current.id == request.id &&
            current.token == request.token &&
            current.mode == SpeechMode.CLIP
    }

    private fun startClip(request: SpeechRequest) {
        if (closed || !voiceEnabled) return
        stopClip()
        val afd = try {
            appContext.assets.openFd(request.clipPath)
        } catch (t: Throwable) {
            Log.d(TAG, "clip missing hash=${request.hash} token=${request.token}")
            failClipStart(request)
            return
        }
        val mp = try {
            MediaPlayer()
        } catch (t: Throwable) {
            runCatching { afd.close() }
            Log.d(TAG, "clip open failed hash=${request.hash} token=${request.token}")
            failClipStart(request)
            return
        }
        try {
            afd.use { descriptor ->
                mp.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                mp.setDataSource(descriptor.fileDescriptor, descriptor.startOffset, descriptor.length)
            }
        } catch (t: Throwable) {
            runCatching { mp.release() }
            Log.d(TAG, "clip open failed hash=${request.hash} token=${request.token}")
            failClipStart(request)
            return
        }

        player = mp
        playerRequestId = request.id
        playerRequestToken = request.token

        mp.setOnPreparedListener { prepared ->
            if (!isCurrentClip(prepared, request)) return@setOnPreparedListener
            val started = runCatching { prepared.start() }.isSuccess
            if (started) {
                Log.d(TAG, "clip start hash=${request.hash} token=${request.token}")
            } else {
                handleClipError(prepared, request, "start")
            }
        }
        mp.setOnCompletionListener { completed ->
            if (!isCurrentClip(completed, request)) return@setOnCompletionListener
            Log.d(TAG, "clip complete hash=${request.hash} token=${request.token}")
            val id = request.id
            val token = request.token
            stopClip()
            execute(queue.onClipComplete(id, token))
        }
        mp.setOnErrorListener { failed, what, extra ->
            if (isCurrentClip(failed, request)) {
                handleClipError(failed, request, "error($what,$extra)")
            }
            true
        }
        try {
            mp.prepareAsync()
        } catch (t: Throwable) {
            handleClipError(mp, request, "prepare")
        }
    }

    private fun failClipStart(request: SpeechRequest) {
        if (closed || !voiceEnabled) return
        execute(queue.onClipError(request.id, request.token))
    }

    private fun handleClipError(mp: MediaPlayer, request: SpeechRequest, reason: String) {
        if (player === mp) {
            stopClip()
        }
        if (closed || !voiceEnabled) return
        Log.d(TAG, "clip error hash=${request.hash} token=${request.token} reason=$reason")
        execute(queue.onClipError(request.id, request.token))
    }

    // ---- Lazy device-TTS fallback ----------------------------------------------

    private fun isCurrentTtsRequest(request: SpeechRequest): Boolean {
        if (closed || !voiceEnabled) return false
        val current = queue.current ?: return false
        return current.id == request.id &&
            current.token == request.token &&
            current.mode == SpeechMode.TTS
    }

    private fun stopTts() {
        ttsPending = null
        ttsRequest = null
        val engine = tts
        if (engine != null) {
            runCatching { engine.stop() }
        }
    }

    private fun utteranceIdFor(request: SpeechRequest): String =
        "chessie-${request.id}-${request.token}"

    private fun startTts(request: SpeechRequest) {
        if (closed || !voiceEnabled) return
        if (!isCurrentTtsRequest(request)) return
        Log.d(TAG, "clip fallback hash=${request.hash} token=${request.token}")
        if (ttsInitFailed) {
            completeTtsWithoutSpeech(request)
            return
        }
        val engine = tts
        if (engine == null) {
            if (ttsInitializing) {
                ttsPending = request
                return
            }
            ttsInitializing = true
            ttsPending = request
            ttsRequest = null
            val created = runCatching {
                TextToSpeech(appContext) { status ->
                    mainHandler.post { onTtsInitialized(status) }
                }
            }
            if (created.isFailure) {
                ttsInitializing = false
                ttsInitFailed = true
                ttsPending = null
                completeTtsWithoutSpeech(request)
                return
            }
            tts = created.getOrNull()
            return
        }
        if (!ttsReady || !ttsLanguageOk) {
            if (ttsInitializing) {
                ttsPending = request
                return
            }
            completeTtsWithoutSpeech(request)
            return
        }
        speakTtsNow(request)
    }

    private fun onTtsInitialized(status: Int) {
        ttsInitializing = false
        val engine = tts
        if (closed || engine == null) return
        if (status == TextToSpeech.SUCCESS) {
            ttsReady = true
            val languageOk = runCatching {
                engine.setSpeechRate(0.94f)
                engine.setPitch(1.05f)
                val result = engine.setLanguage(Locale.US)
                result != TextToSpeech.LANG_MISSING_DATA &&
                    result != TextToSpeech.LANG_NOT_SUPPORTED
            }.getOrDefault(false)
            ttsLanguageOk = languageOk
            val pendingRequest = ttsPending
            ttsPending = null
            if (!languageOk) {
                ttsInitFailed = true
                ttsReady = false
                if (pendingRequest != null) completeTtsWithoutSpeech(pendingRequest)
                return
            }
            runCatching { engine.setOnUtteranceProgressListener(utteranceListener) }
            if (pendingRequest != null && isCurrentTtsRequest(pendingRequest)) {
                speakTtsNow(pendingRequest)
            }
        } else {
            ttsReady = false
            ttsLanguageOk = false
            ttsInitFailed = true
            val pendingRequest = ttsPending
            ttsPending = null
            runCatching { engine.shutdown() }
            if (tts === engine) tts = null
            if (pendingRequest != null) completeTtsWithoutSpeech(pendingRequest)
        }
    }

    private fun speakTtsNow(request: SpeechRequest) {
        if (closed || !voiceEnabled) return
        if (!isCurrentTtsRequest(request)) return
        val engine = tts
        if (engine == null || ttsInitFailed || !ttsReady || !ttsLanguageOk) {
            completeTtsWithoutSpeech(request)
            return
        }
        ttsRequest = request
        val utteranceId = utteranceIdFor(request)
        val result = runCatching {
            engine.speak(request.text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        }.getOrDefault(TextToSpeech.ERROR)
        if (result != TextToSpeech.SUCCESS) {
            ttsRequest = null
            Log.d(TAG, "tts speak failed hash=${request.hash} token=${request.token}")
            completeTtsWithoutSpeech(request)
        }
    }

    private fun completeTtsWithoutSpeech(request: SpeechRequest) {
        if (closed || !voiceEnabled) return
        if (!isCurrentTtsRequest(request)) return
        Log.d(TAG, "tts unavailable hash=${request.hash} token=${request.token}")
        execute(queue.onTtsError(request.id, request.token))
    }

    private fun handleTtsFinished(utteranceId: String?, error: Boolean) {
        if (closed) return
        val request = ttsRequest ?: return
        if (utteranceId != utteranceIdFor(request)) return
        ttsRequest = null
        if (!isCurrentTtsRequest(request)) return
        if (error) {
            Log.d(TAG, "tts error hash=${request.hash} token=${request.token}")
        } else {
            Log.d(TAG, "tts complete hash=${request.hash} token=${request.token}")
        }
        execute(
            if (error) {
                queue.onTtsError(request.id, request.token)
            } else {
                queue.onTtsComplete(request.id, request.token)
            }
        )
    }

    private val utteranceListener = object : UtteranceProgressListener() {
        override fun onStart(utteranceId: String?) = Unit

        override fun onDone(utteranceId: String?) {
            mainHandler.post { handleTtsFinished(utteranceId, error = false) }
        }

        @Suppress("DEPRECATION")
        override fun onError(utteranceId: String?) {
            mainHandler.post { handleTtsFinished(utteranceId, error = true) }
        }

        override fun onError(utteranceId: String?, errorCode: Int) {
            mainHandler.post { handleTtsFinished(utteranceId, error = true) }
        }
    }

    private companion object {
        const val TAG = "ChessieAudio"
    }
}
