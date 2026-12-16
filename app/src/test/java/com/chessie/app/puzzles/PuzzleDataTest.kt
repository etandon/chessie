package com.chessie.app.puzzles

import com.chessie.app.engine.Color
import com.chessie.app.engine.Move
import com.chessie.app.engine.PieceType
import com.chessie.app.engine.Position
import com.chessie.app.engine.Square
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.util.ArrayDeque

class PuzzleDataTest {

    private lateinit var repository: PuzzleRepository

    @Before
    fun loadRepository() {
        val file = listOf(
            File("src/main/assets/puzzles/puzzles.json"),
            File("app/src/main/assets/puzzles/puzzles.json"),
        ).firstOrNull { it.isFile } ?: throw AssertionError("puzzles.json not found")
        repository = file.inputStream().use { PuzzleRepository.fromStream(it) }
        assertNull(repository.loadError, repository.loadError)
    }

    @Test
    fun assetLoads() {
        assertEquals(1, repository.version)
        assertEquals(9, repository.packs.size)
        assertTrue(repository.loadError == null)
        for (pack in repository.packs) {
            assertTrue(pack.id.isNotBlank())
            assertTrue(pack.title.isNotBlank())
            assertTrue(pack.emoji.isNotBlank())
            assertTrue(pack.color.startsWith("#"))
            assertTrue(pack.puzzles.isNotEmpty())
        }
    }

    @Test
    fun countsMatchQaPlan() {
        assertEquals(1157, repository.allPuzzles.size)
        for (packId in listOf("pawns", "knights", "bishops", "rooks", "queens", "kings")) {
            val pack = repository.get(packId)!!
            assertEquals("$packId size", 12, pack.puzzles.size)
            assertEquals("$packId mazes", 6, pack.puzzles.count { it.kind == PuzzleKind.MAZE })
            assertEquals("$packId captures", 6, pack.puzzles.count { it.kind == PuzzleKind.CAPTURE })
        }
        assertEquals(15, repository.get("check")!!.puzzles.size)
        assertEquals(1050, repository.get("mate1")!!.puzzles.size)
        assertEquals(20, repository.get("tactics")!!.puzzles.size)
        assertNull(repository.get("does-not-exist"))
        assertNull(repository.getPuzzle("does-not-exist"))
    }

    @Test
    fun idsAreUniqueAndMatchKindPrefix() {
        val ids = repository.allPuzzles.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        val prefixes = mapOf(
            PuzzleKind.MAZE to "maze-",
            PuzzleKind.CAPTURE to "capture-",
            PuzzleKind.CHECK to "check-",
            PuzzleKind.MATE1 to "mate-",
            PuzzleKind.TACTIC to "tactic-",
        )
        for (puzzle in repository.allPuzzles) {
            assertTrue(
                "${puzzle.id} should start with ${prefixes[puzzle.kind]}",
                puzzle.id.startsWith(prefixes.getValue(puzzle.kind))
            )
            assertNotNull(repository.getPuzzle(puzzle.id))
        }
    }

    @Test
    fun everyFenParsesForWhite() {
        for (puzzle in repository.allPuzzles) {
            val position = puzzle.position
            assertNotNull("${puzzle.id} has an invalid FEN", position)
            assertEquals("${puzzle.id} side to move", Color.WHITE, position!!.sideToMove)
            assertEquals(puzzle.fen, position.toFen())
            assertTrue("${puzzle.id} instruction", puzzle.instruction.isNotBlank())
            assertTrue("${puzzle.id} hint", puzzle.hint.isNotBlank())
        }
    }

    @Test
    fun mazePuzzlesAreSolvableInPracticeMode() {
        for (puzzle in repository.allPuzzles.filter { it.kind == PuzzleKind.MAZE }) {
            val start = puzzle.start ?: throw AssertionError("${puzzle.id}: missing start")
            val target = puzzle.target ?: throw AssertionError("${puzzle.id}: missing target")
            val maxMoves = puzzle.maxMoves ?: throw AssertionError("${puzzle.id}: missing maxMoves")
            val position = puzzle.position!!
            val piece = position.pieceAt(start) ?: throw AssertionError("${puzzle.id}: no piece on start")
            assertEquals("${puzzle.id} piece color", Color.WHITE, piece.color)
            assertEquals("${puzzle.id} piece type", pieceType(puzzle.piece), piece.type)

            val distance = shortestMazeDistance(position, start, target, maxMoves)
            assertNotNull("${puzzle.id}: target not reachable in $maxMoves", distance)
            assertTrue("${puzzle.id}: path too long", distance!! <= maxMoves)
        }
        for (puzzle in repository.get("pawns")!!.puzzles.filter { it.kind == PuzzleKind.MAZE }) {
            assertEquals("${puzzle.id} maxMoves", 2, puzzle.maxMoves)
        }
    }

    @Test
    fun captureTargetsEqualLegalCaptures() {
        for (puzzle in repository.allPuzzles.filter { it.kind == PuzzleKind.CAPTURE }) {
            val start = puzzle.start ?: throw AssertionError("${puzzle.id}: missing start")
            val position = puzzle.position!!
            val legalCaptures = position.legalMovesFrom(start)
                .mapNotNull { move ->
                    val captured = position.pieceAt(move.to)
                    if (captured != null && captured.type != PieceType.KING) move.to.algebraic else null
                }
                .toSet()
            assertEquals("${puzzle.id} targets", legalCaptures, puzzle.targets.map { it.algebraic }.toSet())
            assertTrue("${puzzle.id} needs at least two targets", puzzle.targets.size >= 2)
            for (target in puzzle.targets) {
                val piece = position.pieceAt(target)
                assertNotNull("${puzzle.id}: no piece on target $target", piece)
                assertEquals("${puzzle.id}: target $target color", Color.BLACK, piece!!.color)
            }
            val targetNames = puzzle.targets.map { it.algebraic }.toSet()
            for (rank in 0..7) {
                for (file in 0..7) {
                    val square = Square(file, rank)
                    val piece = position.pieceAt(square) ?: continue
                    if (piece.color != Color.BLACK || piece.type == PieceType.KING) continue
                    if (square.algebraic in targetNames) continue
                    assertFalse(
                        "${puzzle.id}: decoy ${square.algebraic} is capturable",
                        square.algebraic in legalCaptures
                    )
                }
            }
        }
        val pawns = repository.get("pawns")!!.puzzles.associateBy { it.id }
        assertEquals(
            setOf("d5", "f5"),
            pawns.getValue("capture-pawn-1").targets.map { it.algebraic }.toSet()
        )
        assertEquals(
            setOf("c5", "e5"),
            pawns.getValue("capture-pawn-3").targets.map { it.algebraic }.toSet()
        )
    }

    @Test
    fun checkPuzzlesStartInCheckAndSolutionsAreLegal() {
        for (puzzle in repository.allPuzzles.filter { it.kind == PuzzleKind.CHECK }) {
            val position = puzzle.position!!
            assertTrue("${puzzle.id} should start in check", position.isInCheck(Color.WHITE))
            assertFalse("${puzzle.id} should not start mated", position.isCheckmate())
            assertTrue("${puzzle.id} should have escapes", position.legalMoves().isNotEmpty())
            val legal = position.legalMoves().map { it.toUci() }.toSet()
            assertTrue("${puzzle.id} has no solutions", puzzle.solutions.isNotEmpty())
            for (solution in puzzle.solutions) {
                assertTrue("${puzzle.id}: illegal save $solution", solution in legal)
                assertNotNull(position.apply(moveFromUci(position, solution)))
            }
        }
    }

    @Test
    fun mateInOneSolutionsAreAllMatingMoves() {
        for (puzzle in repository.allPuzzles.filter { it.kind == PuzzleKind.MATE1 }) {
            val position = puzzle.position!!
            assertFalse("${puzzle.id} starts in check", position.isInCheck(Color.WHITE))
            assertTrue("${puzzle.id} has no solutions", puzzle.solutions.isNotEmpty())

            val legal = position.legalMoves().associateBy { it.toUci() }
            for (solution in puzzle.solutions) {
                val move = legal[solution]
                assertNotNull("${puzzle.id}: illegal mate $solution", move)
                assertTrue(
                    "${puzzle.id}: $solution is not checkmate",
                    position.applyUnchecked(move!!).isCheckmate()
                )
            }

            val allMates = position.legalMoves()
                .filter { position.applyUnchecked(it).isCheckmate() }
                .map { it.toUci() }
                .toSet()
            assertEquals("${puzzle.id} mating move set", allMates, puzzle.solutions.toSet())
        }
    }

    @Test
    fun tacticSolutionsAreLegalAndWinMaterialOrMate() {
        val tactics = repository.allPuzzles.filter { it.kind == PuzzleKind.TACTIC }
        assertEquals(20, tactics.size)
        for (puzzle in tactics) {
            val position = puzzle.position!!
            assertFalse("${puzzle.id} starts in check", position.isInCheck(Color.WHITE))
            assertTrue("${puzzle.id} has no solution", puzzle.solutions.isNotEmpty())
            for (solution in puzzle.solutions) {
                val move = position.legalMoves().firstOrNull { it.toUci() == solution }
                assertNotNull("${puzzle.id}: illegal tactic $solution", move)
                val beforeTarget = position.pieceAt(move!!.to)
                val after = position.applyUnchecked(move)
                when {
                    puzzle.id.startsWith("tactic-backrank") ->
                        assertTrue("${puzzle.id}: not mate", after.isCheckmate())
                    puzzle.id.startsWith("tactic-fork") ->
                        assertTrue("${puzzle.id}: fork does not check", after.isInCheck(Color.BLACK) || after.isCheckmate())
                    else -> {
                        assertNotNull("${puzzle.id}: nothing captured", beforeTarget)
                        assertEquals(
                            "${puzzle.id}: target was not replaced by a white piece",
                            Color.WHITE,
                            after.pieceAt(move.to)?.color,
                        )
                    }
                }
            }
        }
    }

    @Test
    fun onlyCheckPuzzlesStartInCheck() {
        for (puzzle in repository.allPuzzles) {
            if (puzzle.kind == PuzzleKind.CHECK) continue
            assertFalse(
                "${puzzle.id} should not start in check",
                puzzle.position!!.isInCheck(Color.WHITE)
            )
        }
    }

    private fun moveFromUci(position: Position, uci: String): Move {
        val from = Square.parse(uci.substring(0, 2))!!
        val to = Square.parse(uci.substring(2, 4))!!
        val promotion = when (uci.getOrNull(4)) {
            'q' -> PieceType.QUEEN
            'r' -> PieceType.ROOK
            'b' -> PieceType.BISHOP
            'n' -> PieceType.KNIGHT
            else -> null
        }
        return Move(from, to, promotion)
    }

    private fun pieceType(name: String): PieceType = when (name.lowercase()) {
        "pawn" -> PieceType.PAWN
        "knight" -> PieceType.KNIGHT
        "bishop" -> PieceType.BISHOP
        "rook" -> PieceType.ROOK
        "queen" -> PieceType.QUEEN
        "king" -> PieceType.KING
        else -> throw AssertionError("Unknown piece $name")
    }

    private data class MazeNode(
        val position: Position,
        val square: Square,
        val depth: Int,
    )

    /**
     * BFS in practice mode: after each White move the side to move is reset to
     * White so the same piece can move again.
     */
    private fun shortestMazeDistance(
        startPosition: Position,
        start: Square,
        target: Square,
        maxMoves: Int,
    ): Int? {
        if (start == target) return 0
        val queue = ArrayDeque<MazeNode>()
        val seen = HashSet<Square>()
        queue.add(MazeNode(startPosition.withSideToMove(Color.WHITE), start, 0))
        seen.add(start)
        while (queue.isNotEmpty()) {
            val node = queue.removeFirst()
            if (node.depth >= maxMoves) continue
            for (move in node.position.legalMovesFrom(node.square)) {
                val child = node.position.applyUnchecked(move).withSideToMove(Color.WHITE)
                if (move.to == target) return node.depth + 1
                if (seen.add(move.to)) {
                    queue.add(MazeNode(child, move.to, node.depth + 1))
                }
            }
        }
        return null
    }
}
