package com.chessie.app.puzzles

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate

class DailyPuzzleTest {
    private fun repository(): PuzzleRepository {
        val file = listOf(
            File("src/main/assets/puzzles/puzzles.json"),
            File("app/src/main/assets/puzzles/puzzles.json"),
        ).first { it.isFile }
        return file.inputStream().use { PuzzleRepository.fromStream(it) }
    }

    @Test
    fun picksTheSamePuzzleForTheSameDateAndARealPuzzle() {
        val repository = repository()
        val date = LocalDate.of(2026, 12, 12)
        val first = DailyPuzzle.pick(date, repository.packs)
        val again = DailyPuzzle.pick(date, repository.packs)
        assertNotNull(first)
        assertEquals(first, again)
        assertTrue(first!!.packId in setOf("pawns", "knights", "bishops", "rooks", "queens", "kings"))
        assertNotNull(repository.getPuzzle(first.puzzleId))
    }
}
