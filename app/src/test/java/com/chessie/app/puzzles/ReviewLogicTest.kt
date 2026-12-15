package com.chessie.app.puzzles

import com.chessie.app.data.InMemoryProgressStore
import com.chessie.app.engine.Square
import com.chessie.app.viewmodel.PuzzleViewModel
import com.chessie.app.viewmodel.TapOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

class ReviewLogicTest {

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

    private fun firstSolutionMove(puzzle: Puzzle): Pair<Square, Square>? =
        puzzle.solutions.firstOrNull()?.takeIf { it.length >= 4 }?.let {
            sq(it.substring(0, 2)) to sq(it.substring(2, 4))
        }

    @Test
    fun reviewCopyCoversEveryPuzzleKindAndIsNeverBlank() {
        for (puzzle in repository.allPuzzles) {
            val move = firstSolutionMove(puzzle)
                ?: if (puzzle.start != null && puzzle.target != null) puzzle.start to puzzle.target else null
            val line = buildReviewLine(puzzle, move)
            assertTrue("${puzzle.id} blank text", line.text.isNotBlank())
            assertTrue("${puzzle.id} blank spoken", line.spoken.isNotBlank())
            assertTrue("${puzzle.id} blank summary", buildBoardSummary(puzzle, move).isNotBlank())
        }
    }

    @Test
    fun mateReviewUsesBundledTextSpokenNoWayOutAndActualMoveSummary() {
        val puzzle = puzzle("mate-queen-3")
        val model = PuzzleViewModel(puzzle)
        model.tapSquare(sq("e6"))
        assertEquals(TapOutcome.MOVED, model.tapSquare(sq("e8")))
        val line = buildReviewLine(puzzle, model.lastMove)
        assertEquals(puzzle.explanation.trim(), line.text)
        assertEquals("${puzzle.explanation.trim()} No way out!", line.spoken)
        val summary = buildBoardSummary(puzzle, model.lastMove)
        assertTrue(summary.contains("White queen moved from e6 to e8"))
        assertTrue(summary.contains("Checkmate"))
        assertTrue(summary.contains("no escape"))

        val alternative = PuzzleViewModel(puzzle)
        alternative.tapSquare(sq("e6"))
        assertEquals(TapOutcome.MOVED, alternative.tapSquare(sq("c8")))
        val alternativeSummary = buildBoardSummary(puzzle, alternative.lastMove)
        assertTrue(alternativeSummary.contains("from e6 to c8"))
        assertFalse(alternativeSummary.contains("from e6 to e8"))
    }

    @Test
    fun tacticUsesBundledExplanationAndOthersAreSynthesized() {
        val tactic = puzzle("tactic-hanging-1")
        val tacticModel = PuzzleViewModel(tactic)
        tacticModel.tapSquare(sq("a1"))
        assertEquals(TapOutcome.MOVED, tacticModel.tapSquare(sq("a8")))
        val tacticLine = buildReviewLine(tactic, tacticModel.lastMove)
        assertEquals(tactic.explanation.trim(), tacticLine.text)
        assertEquals(tactic.explanation.trim(), tacticLine.spoken)

        val check = puzzle("check-1")
        val checkModel = PuzzleViewModel(check)
        assertEquals(TapOutcome.MOVED, checkModel.tapSquare(sq("c3")))
        assertEquals(buildReviewLine(check, checkModel.lastMove).text, "Safe! Your king is out of check.")
        val checkSummary = buildBoardSummary(check, checkModel.lastMove)
        assertTrue(checkSummary.contains("from b2 to c3"))
        assertTrue(checkSummary.contains("Safe from check"))

        val maze = puzzle("maze-pawn-e2-e5")
        val mazeModel = PuzzleViewModel(maze)
        mazeModel.tapSquare(sq("e2"))
        mazeModel.tapSquare(sq("e4"))
        mazeModel.tapSquare(sq("e4"))
        mazeModel.tapSquare(sq("e5"))
        assertEquals(buildReviewLine(maze, mazeModel.lastMove).text, "You walked the pawn to the star!")
        assertTrue(buildBoardSummary(maze, mazeModel.lastMove).contains("Star reached"))

        val capture = puzzle("capture-pawn-1")
        val captureModel = PuzzleViewModel(capture)
        captureModel.tapSquare(sq("d5"))
        captureModel.tapSquare(sq("f5"))
        assertEquals(
            buildReviewLine(capture, captureModel.lastMove).text,
            "You found every piece the pawn can take!",
        )
        assertTrue(buildBoardSummary(capture, captureModel.lastMove).contains("All 2 pieces"))
        assertNotNull(captureModel.solveStars)
    }

    @Test
    fun mateEscapeCrossesAndTitles() {
        val mate = puzzle("mate-queen-3")
        val model = PuzzleViewModel(mate)
        model.tapSquare(sq("e6"))
        model.tapSquare(sq("e8"))
        val crosses = escapeCrossSquares(mate, model.lastMove, model.position)
        assertTrue(crosses.isNotEmpty())
        val king = model.position.kingSquare(com.chessie.app.engine.Color.BLACK)!!
        assertFalse(king in crosses)

        val check = PuzzleViewModel(puzzle("check-1"))
        assertEquals("Safe king!", solveTitle(PuzzleKind.CHECK))
        assertEquals("Checkmate!", solveTitle(PuzzleKind.MATE1))
        assertEquals("Tricky trick!", solveTitle(PuzzleKind.TACTIC))
        assertEquals("You did it!", solveTitle(PuzzleKind.MAZE))
        assertTrue(escapeCrossSquares(puzzle("check-1"), null, check.position).isEmpty())
    }

    @Test
    fun solvedBoardKeepsSnapshotForReview() {
        val mate = PuzzleViewModel(puzzle("mate-queen-3"))
        mate.tapSquare(sq("e6"))
        mate.tapSquare(sq("e8"))
        assertTrue(mate.solved)
        val fen = mate.position.toFen()
        assertEquals(3, mate.solveStars)
        assertEquals(sq("e6") to sq("e8"), mate.lastMove)
        assertTrue(mate.position.isCheckmate())
        assertEquals(TapOutcome.IGNORED, mate.tapSquare(sq("e8")))
        assertEquals(fen, mate.position.toFen())
        assertEquals(sq("e6") to sq("e8"), mate.lastMove)

        val capture = PuzzleViewModel(puzzle("capture-pawn-1"))
        capture.tapSquare(sq("d5"))
        capture.tapSquare(sq("f5"))
        assertTrue(capture.solved)
        assertEquals(setOf(sq("d5"), sq("f5")), capture.foundTargets)
        assertNotNull(capture.pieceAt(sq("d5")))
        assertEquals(TapOutcome.IGNORED, capture.tapSquare(sq("d5")))
        assertEquals(setOf(sq("d5"), sq("f5")), capture.foundTargets)
    }

    @Test
    fun missExposesTappedSquare() {
        val model = PuzzleViewModel(puzzle("maze-pawn-e2-e5"))
        model.tapSquare(sq("e2"))
        assertEquals(TapOutcome.MISSED, model.tapSquare(sq("e5")))
        assertEquals(sq("e5"), model.missSquare)
    }

    @Test
    fun reviewAndBackStateTransitions() {
        val session = SolveSession("mate1", "mate-queen-3", isDaily = false)
        assertEquals(SolvePhase.CELEBRATION, session.phase)

        val review = session.openReview()
        assertEquals(SolvePhase.REVIEW, review.phase)
        val backFromReview = SolveFlow.systemBack(review)
        assertTrue(backFromReview is SolveBackOutcome.KeepSession)
        val kept = (backFromReview as SolveBackOutcome.KeepSession).session
        assertEquals(SolvePhase.CELEBRATION, kept.phase)
        assertEquals("mate-queen-3", kept.puzzleId)

        val reopened = kept.openReview()
        assertEquals(SolvePhase.REVIEW, reopened.phase)
        val closedByUi = reopened.closeReview()
        assertEquals(SolvePhase.CELEBRATION, closedByUi.phase)

        val leave = SolveFlow.systemBack(closedByUi)
        assertTrue(leave is SolveBackOutcome.Leave)
        assertEquals(NavTarget.Pack("mate1"), (leave as SolveBackOutcome.Leave).target)
    }

    @Test
    fun dailySolveBackGoesToDailyAndNextGoesHome() {
        val session = SolveSession("pawns", "maze-pawn-e2-e5", isDaily = true, phase = SolvePhase.REVIEW)
        val backFromReview = SolveFlow.systemBack(session)
        assertTrue(backFromReview is SolveBackOutcome.KeepSession)
        assertEquals(
            SolvePhase.CELEBRATION,
            (backFromReview as SolveBackOutcome.KeepSession).session.phase,
        )
        val leave = SolveFlow.systemBack(backFromReview.session)
        assertTrue(leave is SolveBackOutcome.Leave)
        assertEquals(NavTarget.Daily, (leave as SolveBackOutcome.Leave).target)

        assertEquals(
            NavTarget.Home,
            SolveFlow.nextTarget("pawns", nextPuzzleId = "maze-pawn-a2-a5", isDaily = true),
        )
        assertEquals(
            NavTarget.Puzzle("pawns", "maze-pawn-a2-a5"),
            SolveFlow.nextTarget("pawns", nextPuzzleId = "maze-pawn-a2-a5", isDaily = false),
        )
        assertEquals(
            NavTarget.Pack("pawns"),
            SolveFlow.nextTarget("pawns", nextPuzzleId = null, isDaily = false),
        )
    }

    @Test
    fun nextButtonLabelsAndDescriptionsAreContextCorrect() {
        val mates = repository.get("mate1")!!
        val pawns = repository.get("pawns")!!
        assertEquals("NEXT ▶", SolveFlow.nextButtonLabel(mates, isDaily = false, hasNext = true))
        assertEquals("DONE ▶", SolveFlow.nextButtonLabel(mates, isDaily = false, hasNext = false))
        assertEquals("DONE ▶", SolveFlow.nextButtonLabel(pawns, isDaily = false, hasNext = false))
        assertEquals("HOME ▶", SolveFlow.nextButtonLabel(pawns, isDaily = true, hasNext = true))
        assertEquals("Next puzzle!", SolveFlow.nextButtonSpoken(isDaily = false, hasNext = true))
        assertEquals("All done! Back to puzzles.", SolveFlow.nextButtonSpoken(isDaily = false, hasNext = false))
        assertEquals("Home!", SolveFlow.nextButtonSpoken(isDaily = true, hasNext = true))
        assertEquals("Next", SolveFlow.nextButtonShort(isDaily = false, hasNext = true))
        assertEquals("Done", SolveFlow.nextButtonShort(isDaily = false, hasNext = false))
        assertEquals("Home", SolveFlow.nextButtonShort(isDaily = true, hasNext = true))
        assertEquals("Go to next puzzle", SolveFlow.nextButtonOnClickLabel(isDaily = false, hasNext = true))
        assertEquals("Back to puzzles", SolveFlow.nextButtonOnClickLabel(isDaily = false, hasNext = false))
        assertEquals("Go home", SolveFlow.nextButtonOnClickLabel(isDaily = true, hasNext = true))
    }

    @Test
    fun nextPuzzleIdFollowsPackOrderAndEndsAtLast() {
        val mates = repository.get("mate1")!!
        assertEquals(mates.puzzles[1].id, nextPuzzleId(mates, mates.puzzles[0].id))
        assertNull(nextPuzzleId(mates, mates.puzzles.last().id))
        assertNull(nextPuzzleId(mates, "missing-puzzle"))
        assertNull(nextPuzzleId(null, "anything"))
    }

    @Test
    fun puzzleAndStickerBackTargetsPreserveOrigin() {
        assertEquals(NavTarget.Pack("knights"), SolveFlow.puzzleBackTarget("knights", isDaily = false))
        assertEquals(NavTarget.Daily, SolveFlow.puzzleBackTarget("knights", isDaily = true))
        assertEquals(NavTarget.Home, SolveFlow.stickersBackTarget(StickerOrigin.HOME))
        assertEquals(NavTarget.Daily, SolveFlow.stickersBackTarget(StickerOrigin.DAILY))
    }

    @Test
    fun parentGateHoldsForTwoSecondsAsAdvertised() {
        assertEquals(2000L, ParentGate.HOLD_MILLIS)
        assertTrue(ParentGate.COPY.contains("2 seconds"))
        assertTrue(ParentGate.HOLD_DESCRIPTION.contains("two seconds", ignoreCase = true))
    }

    @Test
    fun storedMoveAndFenRoundTripAndResetClearsThem() {
        val store = InMemoryProgressStore()
        val fen = "8/8/8/8/8/8/8/8 w - - 0 1"
        val solved = store.recordSolve(
            puzzleId = "mate-queen-3",
            stars = 3,
            lastMove = "e6e8",
            finalFen = fen,
        )
        assertEquals("e6e8", solved.lastMoves["mate-queen-3"])
        assertEquals(fen, solved.lastFens["mate-queen-3"])
        assertEquals("e6e8", parseUciMove("e6e8")?.let { lastMoveUci(it) })

        val reset = store.reset()
        assertTrue(reset.lastMoves.isEmpty())
        assertTrue(reset.lastFens.isEmpty())
        assertNull(parseUciMove("bad"))
    }
}
