package com.chessie.app.viewmodel

import com.chessie.app.engine.Square
import com.chessie.app.puzzles.PuzzleRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

class PuzzleViewModelTest {

    private lateinit var repository: PuzzleRepository

    @Before
    fun load() {
        val file = listOf(
            File("src/main/assets/puzzles/puzzles.json"),
            File("app/src/main/assets/puzzles/puzzles.json"),
        ).first { it.isFile }
        repository = file.inputStream().use { PuzzleRepository.fromStream(it) }
    }

    private fun puzzle(id: String) = repository.getPuzzle(id)!!

    private fun sq(name: String) = Square.parse(name)!!

    @Test
    fun mazeTapTapSolvesAndAwardsThreeStars() {
        val model = PuzzleViewModel(puzzle("maze-pawn-e2-e5"))
        assertNull(model.selected)
        assertEquals(TapOutcome.SELECTED, model.tapSquare(sq("e2")))
        assertEquals(setOf("e3", "e4"), model.destinations.map { it.to.algebraic }.toSet())
        assertEquals(TapOutcome.MOVED, model.tapSquare(sq("e4")))
        assertNull(model.selected)
        assertEquals(sq("e4"), model.pieceSquare)
        assertEquals(TapOutcome.SELECTED, model.tapSquare(sq("e4")))
        assertEquals(TapOutcome.MOVED, model.tapSquare(sq("e5")))
        assertEquals(3, model.solveStars)
        assertTrue(model.solved)
        assertNull(model.selected)
    }

    @Test
    fun illegalMazeTapWobblesButKeepsSelection() {
        val model = PuzzleViewModel(puzzle("maze-pawn-e2-e5"))
        model.tapSquare(sq("e2"))
        val before = model.position.toFen()
        assertEquals(TapOutcome.MISSED, model.tapSquare(sq("e5")))
        assertEquals(1, model.misses)
        assertEquals(1, model.wobbleId)
        assertEquals(sq("e2"), model.selected)
        assertEquals(before, model.position.toFen())
        assertNull(model.solveStars)
    }

    @Test
    fun capturePuzzleNeedsEveryTarget() {
        val model = PuzzleViewModel(puzzle("capture-pawn-1"))
        assertEquals(sq("e4"), model.selected)
        assertEquals(setOf("d5", "f5"), model.destinations.map { it.to.algebraic }.toSet())

        assertEquals(TapOutcome.MISSED, model.tapSquare(sq("c6")))
        assertEquals(1, model.misses)
        assertTrue(model.foundTargets.isEmpty())
        assertNull(model.solveStars)

        assertEquals(TapOutcome.CAPTURED, model.tapSquare(sq("d5")))
        assertEquals(setOf("f5"), model.destinations.map { it.to.algebraic }.toSet())
        assertNull(model.pieceAt(sq("d5")))
        assertNull(model.solveStars)

        assertEquals(TapOutcome.CAPTURED, model.tapSquare(sq("f5")))
        assertEquals(setOf("d5", "f5"), model.foundTargets.map { it.algebraic }.toSet())
        assertEquals(2, model.solveStars)
    }

    @Test
    fun manualHintCountsForScoringAndPointsAtProgress() {
        val model = PuzzleViewModel(puzzle("maze-pawn-a2-a5"))
        model.tapSquare(sq("a2"))
        model.requestHint()
        assertEquals(1, model.hintsUsed)
        assertEquals(sq("a2"), model.hintSource)
        assertEquals(sq("a4"), model.hintDestination)
        assertEquals(1, model.hintRequest)

        model.tapSquare(sq("a4"))
        model.tapSquare(sq("a4"))
        model.tapSquare(sq("a5"))
        assertEquals(2, model.solveStars)
    }

    @Test
    fun twoMissesTriggerAutomaticHint() {
        val model = PuzzleViewModel(puzzle("maze-pawn-a2-a5"))
        model.tapSquare(sq("a2"))
        model.tapSquare(sq("h4"))
        assertEquals(0, model.hintRequest)
        model.tapSquare(sq("h4"))
        assertEquals(2, model.misses)
        assertEquals(1, model.hintRequest)
        assertEquals(sq("a2"), model.hintSource)
        assertEquals(sq("a4"), model.hintDestination)
        assertEquals(0, model.hintsUsed)
    }

    @Test
    fun extraMazeMovesDropOneStar() {
        val model = PuzzleViewModel(puzzle("maze-pawn-e2-e5"))
        model.tapSquare(sq("e2"))
        model.tapSquare(sq("e3"))
        model.tapSquare(sq("e3"))
        model.tapSquare(sq("e4"))
        model.tapSquare(sq("e4"))
        model.tapSquare(sq("e5"))
        assertEquals(3, model.movesPlayed)
        assertEquals(2, model.solveStars)
    }

    @Test
    fun solvedPuzzleIgnoresFurtherTaps() {
        val model = PuzzleViewModel(puzzle("maze-pawn-e2-e5"))
        model.tapSquare(sq("e2"))
        model.tapSquare(sq("e4"))
        model.tapSquare(sq("e4"))
        model.tapSquare(sq("e5"))
        assertNotNull(model.solveStars)
        assertEquals(TapOutcome.IGNORED, model.tapSquare(sq("e5")))
    }
}
