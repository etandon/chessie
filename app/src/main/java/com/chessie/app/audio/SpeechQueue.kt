package com.chessie.app.audio

enum class SpeechMode {
    CLIP,
    TTS,
}

data class SpeechRequest(
    val id: Long,
    val token: Long,
    val text: String,
    val hash: String,
    val clipPath: String,
    val mode: SpeechMode,
    val fallbackAttempted: Boolean = false,
)

data class PendingSpeech(
    val text: String,
    val hash: String,
    val clipPath: String,
)

sealed interface SpeechCommand {
    data object StopClip : SpeechCommand
    data object StopTts : SpeechCommand
    data class PlayClip(val request: SpeechRequest) : SpeechCommand
    data class SpeakTts(val request: SpeechRequest) : SpeechCommand
}

/**
 * Pure policy state machine for Chessie's speech channel. The Android player
 * only performs the returned commands and reports lifecycle callbacks; every
 * policy decision (flush, bounded pending slot, stale callbacks, fallback once,
 * disable/stop/shutdown) lives here so it can be unit-tested on the JVM.
 *
 * Rules:
 * - At most one active request and at most one pending request (newest wins).
 * - `flush = true` stops the current clip/TTS, drops pending, and starts fresh.
 * - `flush = false` starts immediately when idle, otherwise queues behind current.
 * - Completion advances to the pending request (if any).
 * - A clip error marks its hash bad in memory and produces exactly one TTS
 *   fallback for that utterance; future requests for the same hash skip clips.
 * - Every transition bumps the token, so stale callbacks are ignored.
 * - Disabling voice, stopping, and shutting down clear everything and bump token.
 */
class SpeechQueue {
    private var nextId = 0L
    private var epoch = 0L
    private val badHashes = HashSet<String>()

    var closed: Boolean = false
        private set

    var enabled: Boolean = true
        private set

    var voice: ChessieVoice = ChessieVoice.DEFAULT
        private set

    var current: SpeechRequest? = null
        private set

    var pending: PendingSpeech? = null
        private set

    fun isHashBad(hash: String): Boolean = hash in badHashes

    private fun nextRequest(
        text: String,
        hash: String,
        clipPath: String,
        forceTts: Boolean = false,
    ): SpeechRequest {
        epoch++
        nextId++
        val mode = if (forceTts || hash in badHashes) SpeechMode.TTS else SpeechMode.CLIP
        return SpeechRequest(
            id = nextId,
            token = epoch,
            text = text,
            hash = hash,
            clipPath = clipPath,
            mode = mode,
            fallbackAttempted = mode == SpeechMode.TTS,
        )
    }

    private fun commandFor(request: SpeechRequest): SpeechCommand =
        if (request.mode == SpeechMode.TTS) {
            SpeechCommand.SpeakTts(request)
        } else {
            SpeechCommand.PlayClip(request)
        }

    private fun startNew(text: String, hash: String, clipPath: String): List<SpeechCommand> {
        val request = nextRequest(text, hash, clipPath)
        current = request
        return listOf(commandFor(request))
    }

    fun setVoice(next: ChessieVoice): List<SpeechCommand> {
        if (voice == next) return emptyList()
        voice = next
        badHashes.clear()
        if (closed) return emptyList()
        epoch++
        current = null
        pending = null
        return listOf(SpeechCommand.StopClip, SpeechCommand.StopTts)
    }

    fun speak(text: String, flush: Boolean = true): List<SpeechCommand> {
        if (closed || !enabled || text.isBlank()) return emptyList()
        val hash = ClipPath.sha256Hex(text)
        val clipPath = ClipPath.assetPath(text, voice)
        if (flush) {
            pending = null
            val commands = ArrayList<SpeechCommand>(3)
            commands.add(SpeechCommand.StopClip)
            commands.add(SpeechCommand.StopTts)
            commands.addAll(startNew(text, hash, clipPath))
            return commands
        }
        if (current == null) return startNew(text, hash, clipPath)
        // Depth is capped at one pending line; the newest request replaces an older one.
        pending = PendingSpeech(text, hash, clipPath)
        return emptyList()
    }

    /** A normal clip or TTS completion advances to the single pending line. */
    private fun advance(): List<SpeechCommand> {
        current = null
        val next = pending ?: return emptyList()
        pending = null
        if (closed || !enabled) return emptyList()
        val request = nextRequest(next.text, next.hash, next.clipPath)
        current = request
        return listOf(commandFor(request))
    }

    fun onClipComplete(id: Long, token: Long): List<SpeechCommand> {
        val request = current ?: return emptyList()
        if (request.id != id || request.token != token || request.mode != SpeechMode.CLIP) {
            return emptyList()
        }
        return advance()
    }

    fun onClipError(id: Long, token: Long): List<SpeechCommand> {
        val request = current ?: return emptyList()
        if (request.id != id || request.token != token || request.mode != SpeechMode.CLIP) {
            return emptyList()
        }
        badHashes.add(request.hash)
        val fallback = nextRequest(request.text, request.hash, request.clipPath, forceTts = true)
        current = fallback
        return listOf(SpeechCommand.StopClip, SpeechCommand.SpeakTts(fallback))
    }

    fun onTtsComplete(id: Long, token: Long): List<SpeechCommand> {
        val request = current ?: return emptyList()
        if (request.id != id || request.token != token || request.mode != SpeechMode.TTS) {
            return emptyList()
        }
        return advance()
    }

    fun onTtsError(id: Long, token: Long): List<SpeechCommand> {
        val request = current ?: return emptyList()
        if (request.id != id || request.token != token || request.mode != SpeechMode.TTS) {
            return emptyList()
        }
        // No retry loop: a failed fallback completes silently and drains pending.
        return advance()
    }

    fun setEnabled(enabled: Boolean): List<SpeechCommand> {
        if (closed || this.enabled == enabled) return emptyList()
        this.enabled = enabled
        if (enabled) return emptyList()
        pending = null
        current = null
        epoch++
        return listOf(SpeechCommand.StopClip, SpeechCommand.StopTts)
    }

    fun stop(): List<SpeechCommand> {
        if (closed) return emptyList()
        pending = null
        current = null
        epoch++
        return listOf(SpeechCommand.StopClip, SpeechCommand.StopTts)
    }

    fun shutdown(): List<SpeechCommand> {
        if (closed) return emptyList()
        closed = true
        enabled = false
        pending = null
        current = null
        epoch++
        return listOf(SpeechCommand.StopClip, SpeechCommand.StopTts)
    }
}
