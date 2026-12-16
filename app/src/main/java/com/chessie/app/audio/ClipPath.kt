package com.chessie.app.audio

import java.security.MessageDigest

enum class ChessieVoice(val id: String, val displayName: String) {
    ESHAN("eshan", "Eshan"),
    AKSHARA("akshara", "Akshara");

    companion object {
        val DEFAULT: ChessieVoice = ESHAN

        fun fromId(id: String?): ChessieVoice =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: DEFAULT
    }
}

/**
 * Maps spoken text to its bundled clip file. The hash is the lowercase hex
 * SHA-256 of the exact UTF-8 text, so copy changes never silently reuse an old
 * recording.
 */
object ClipPath {
    fun sha256Hex(text: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(text.toByteArray(Charsets.UTF_8))
        return buildString(digest.size * 2) {
            for (byte in digest) {
                val value = byte.toInt() and 0xff
                append(HEX[value ushr 4])
                append(HEX[value and 0x0f])
            }
        }
    }

    /** File name inside each `assets/voice/<voice>/` directory. */
    fun forText(text: String): String = sha256Hex(text) + ".mp3"

    /** Asset-manager path for the clip, e.g. `voice/eshan/<hash>.mp3`. */
    fun assetPath(text: String, voice: ChessieVoice = ChessieVoice.DEFAULT): String =
        "voice/${voice.id}/" + forText(text)

    private const val HEX = "0123456789abcdef"
}
