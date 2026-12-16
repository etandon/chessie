package com.chessie.app.audio

import com.chessie.app.puzzles.PuzzleKind
import com.chessie.app.puzzles.PuzzleRepository
import com.chessie.app.puzzles.buildReviewLine
import com.chessie.app.puzzles.solveTitle
import com.chessie.app.ui.screens.lessonFor
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class VoiceInventoryTest {

    private val repository: PuzzleRepository = run {
        val file = locateFile(
            "app/src/main/assets/puzzles/puzzles.json",
            "src/main/assets/puzzles/puzzles.json",
            "chessie/app/src/main/assets/puzzles/puzzles.json",
        )
        file.inputStream().use { PuzzleRepository.fromStream(it) }
    }

    private val inventoryFile: File = locateFile(
        "tools/voice_inventory.json",
        "../tools/voice_inventory.json",
        "chessie/tools/voice_inventory.json",
    )

    private val voiceDir: File = locateDir(
        "app/src/main/assets/voice",
        "src/main/assets/voice",
        "chessie/app/src/main/assets/voice",
    )

    private fun locateFile(vararg candidates: String): File =
        candidates.map { File(it) }.firstOrNull { it.isFile }
            ?: throw AssertionError("Missing file, tried: ${candidates.toList()}")

    private fun locateDir(vararg candidates: String): File =
        candidates.map { File(it) }.firstOrNull { it.isDirectory }
            ?: throw AssertionError("Missing directory, tried: ${candidates.toList()}")

    private data class InventoryEntry(val text: String, val sha256: String)

    private fun loadInventory(): List<InventoryEntry> {
        val array = JSONArray(inventoryFile.readText(Charsets.UTF_8))
        val entries = ArrayList<InventoryEntry>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            val keys = obj.keys().asSequence().toSet()
            assertEquals("entry $i keys", setOf("text", "sha256"), keys)
            val text = obj.getString("text")
            val sha = obj.getString("sha256")
            entries.add(InventoryEntry(text, sha))
        }
        return entries
    }

    /** Derives the complete reachable spoken-text set from puzzles + catalog sources. */
    private fun expectedSpokenTexts(): Set<String> {
        val expected = LinkedHashSet<String>()
        assertNull(repository.loadError)
        assertEquals(1157, repository.allPuzzles.size)
        for (puzzle in repository.allPuzzles) {
            expected += when (puzzle.kind) {
                PuzzleKind.MATE1 -> SpeechLines.MATE1_INSTRUCTION
                PuzzleKind.CHECK -> SpeechLines.CHECK_INSTRUCTION
                else -> puzzle.instruction
            }
            expected += puzzle.hint
            expected += buildReviewLine(puzzle, null).spoken
        }
        for (pack in repository.packs) expected += pack.title
        for (packId in LESSON_PACK_IDS) {
            val lesson = lessonFor(packId) ?: throw AssertionError("Missing lesson $packId")
            expected += lesson.spoken
        }
        expected += SpeechLines.STATIC_LINES
        val titles = PuzzleKind.entries.map { solveTitle(it) }.toSet()
        assertEquals(4, titles.size)
        assertEquals(3, SpeechLines.SPOKEN_PRAISES.size)
        for (title in titles) {
            for (stars in 1..3) {
                for (praise in SpeechLines.SPOKEN_PRAISES) {
                    expected += SpeechLines.celebrationLine(title, stars, praise)
                }
            }
        }
        for (stars in 0..99) expected += SpeechLines.starCount(stars)
        expected += SpeechLines.starCount(100)
        expected += SpeechLines.starCount(471)
        for (n in 1..50) expected += SpeechLines.puzzleNumber(n)
        for (n in 0..5) expected += SpeechLines.escape(n)
        return expected
    }

    @Test
    fun inventoryMatchesDerivedCatalogExactly() {
        val entries = loadInventory()
        val texts = entries.map { it.text }
        assertEquals("duplicate inventory texts", texts.size, texts.toSet().size)
        assertEquals("inventory is not sorted by text", texts.sorted(), texts)

        val expected = expectedSpokenTexts()
        val actual = texts.toSet()
        val missing = expected - actual
        val extra = actual - expected
        assertTrue("inventory missing ${missing.size}: ${missing.take(10)}", missing.isEmpty())
        assertTrue("inventory extra ${extra.size}: ${extra.take(10)}", extra.isEmpty())
        assertEquals(expected.size, entries.size)
        assertTrue("expected inventory unexpectedly small: ${expected.size}", expected.size > 280)
    }

    @Test
    fun hashesAreSha256OfExactUtf8Text() {
        val entries = loadInventory()
        val hashes = HashSet<String>()
        for (entry in entries) {
            val expectedHash = ClipPath.sha256Hex(entry.text)
            assertEquals("hash mismatch for '${entry.text}'", expectedHash, entry.sha256)
            assertTrue("bad hash format: ${entry.sha256}", Regex("^[0-9a-f]{64}$").matches(entry.sha256))
            assertEquals(ClipPath.forText(entry.text), entry.sha256 + ".mp3")
            assertEquals("voice/eshan/${entry.sha256}.mp3", ClipPath.assetPath(entry.text))
            assertEquals("voice/akshara/${entry.sha256}.mp3", ClipPath.assetPath(entry.text, ChessieVoice.AKSHARA))
            assertTrue("duplicate hash ${entry.sha256}", hashes.add(entry.sha256))
        }
    }

    @Test
    fun everyTextIsCleanSpeakableCopy() {
        val entries = loadInventory()
        for (entry in entries) {
            val text = entry.text
            assertTrue(text.isNotBlank())
            assertEquals("leading/trailing whitespace: '$text'", text.trim(), text)
            assertFalse("raw digit in spoken text: $text", text.any { it.isDigit() })
            assertTrue(
                "emoji/glyph/non-ASCII in spoken text: $text",
                text.all { it.code in 0x20..0x7E },
            )
        }
        // Copy fixes from consensus must be reflected in the catalog.
        assertTrue(entries.any { it.text == "Checkmate! You got three stars! Yay! Super job!" })
        for (praise in SpeechLines.SPOKEN_PRAISES) {
            assertTrue("missing praise in celebration combos: $praise", entries.any { it.text.endsWith(praise) })
        }
        assertFalse(entries.any { it.text == "Pawns march forward. Pawns march forward one square. They take diagonally!" })
        assertFalse(entries.any { it.text == "Checkmate! Checkmate! The king is in check and has no escape. You win!" })
        assertFalse(entries.any { it.text.contains("Checkmate! Checkmate!") })
        assertTrue(entries.any { it.text == "Checkmate! The king is in check and has no escape. You win!" })
    }

    @Test
    fun everyInventoryClipExistsNonEmptyWithNoOrphansAndWithinBudget() {
        val entries = loadInventory()
        assertNotNull(voiceDir)
        assertTrue("voice directory missing: ${voiceDir.absolutePath}", voiceDir.isDirectory)
        val expectedNames = entries.map { it.sha256 + ".mp3" }.toSet()
        val rootFiles = voiceDir.listFiles()?.filter { it.isFile && !it.name.startsWith(".") } ?: emptyList()
        assertTrue("orphan root clip files: ${rootFiles.map { it.name }.take(10)}", rootFiles.isEmpty())
        var totalBytes = 0L
        for (voice in ChessieVoice.entries) {
            val dir = File(voiceDir, voice.id)
            assertTrue("voice subdir missing: ${dir.absolutePath}", dir.isDirectory)
            for (entry in entries) {
                val clip = File(dir, entry.sha256 + ".mp3")
                assertTrue("missing ${voice.id} clip for '${entry.text}': ${clip.name}", clip.isFile)
                assertTrue("empty ${voice.id} clip for '${entry.text}': ${clip.name}", clip.length() > 0L)
                totalBytes += clip.length()
            }
            val files = dir.listFiles()?.filter { it.isFile && !it.name.startsWith(".") } ?: emptyList()
            val orphans = files.map { it.name }.filter { it !in expectedNames }
            assertTrue("orphan ${voice.id} clip files: ${orphans.take(10)}", orphans.isEmpty())
            assertEquals("${voice.id} clip file count", entries.size, files.size)
        }
        assertTrue(
            "voice assets exceed hard cap 8MB: $totalBytes bytes",
            totalBytes <= HARD_CAP_BYTES,
        )
    }

    private companion object {
        val LESSON_PACK_IDS = listOf(
            "pawns", "knights", "bishops", "rooks", "queens", "kings",
            "check", "mate1", "tactics",
        )
        const val HARD_CAP_BYTES = 8L * 1024L * 1024L
        const val TARGET_BYTES = 6L * 1024L * 1024L
    }
}
