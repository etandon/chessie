package com.chessie.app.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ClipPathTest {

    @Test
    fun sha256MatchesKnownVectors() {
        assertEquals(
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
            ClipPath.sha256Hex(""),
        )
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            ClipPath.sha256Hex("abc"),
        )
        assertEquals(
            "2cf24dba5fb0a30e26e83b2ac5b9e29e1b161e5c1fa7425e73043362938b9824",
            ClipPath.sha256Hex("hello"),
        )
    }

    @Test
    fun forTextIsLowercaseHexPlusMp3() {
        val file = ClipPath.forText("Let's play!")
        val regex = Regex("^[0-9a-f]{64}\\.mp3$")
        assertTrue("unexpected clip name: $file", regex.matches(file))
        assertEquals(ClipPath.sha256Hex("Let's play!") + ".mp3", file)
        assertEquals("voice/eshan/$file", ClipPath.assetPath("Let's play!"))
        assertEquals("voice/akshara/$file", ClipPath.assetPath("Let's play!", ChessieVoice.AKSHARA))
    }

    @Test
    fun hashIsExactTextAndUtf8Sensitive() {
        val base = ClipPath.sha256Hex("Let's play!")
        assertNotEquals(base, ClipPath.sha256Hex("let's play!"))
        assertNotEquals(base, ClipPath.sha256Hex("Let's play"))
        assertNotEquals(base, ClipPath.sha256Hex("Let's play! "))
        assertNotEquals(base, ClipPath.sha256Hex(" Let's play!"))
        assertNotEquals(base, ClipPath.sha256Hex("Let’s play!"))
        // Unicode normalization is not applied to the text before hashing.
        assertNotEquals(ClipPath.sha256Hex("é"), ClipPath.sha256Hex("e\u0301"))
    }
}
