package com.chessie.app.puzzles

import com.chessie.app.engine.Position
import com.chessie.app.engine.Square

enum class PuzzleKind(val wireName: String) {
    MAZE("maze"),
    CAPTURE("capture"),
    CHECK("check"),
    MATE1("mate1"),
    TACTIC("tactic");

    companion object {
        fun fromWire(value: String): PuzzleKind? =
            entries.firstOrNull { it.wireName == value }
    }
}

data class Puzzle(
    val id: String,
    val kind: PuzzleKind,
    val piece: String,
    val fen: String,
    val start: Square?,
    val target: Square?,
    val maxMoves: Int?,
    val targets: List<Square>,
    val solutions: List<String>,
    val instruction: String,
    val hint: String,
    val difficulty: Int,
    val explanation: String,
) {
    val position: Position? = runCatching { Position.fromFen(fen) }.getOrNull()
}

data class PuzzlePack(
    val id: String,
    val title: String,
    val emoji: String,
    val color: String,
    val description: String,
    val puzzles: List<Puzzle>,
)

/**
 * Loads the bundled puzzle asset. Parsing is deliberately forgiving: a missing
 * or malformed puzzle is skipped (and recorded in [loadError]) instead of
 * crashing the app. The shipped asset is validated by unit tests.
 */
class PuzzleRepository private constructor(
    val version: Int,
    val packs: List<PuzzlePack>,
    val loadError: String?,
) {
    private val packById = packs.associateBy { it.id }
    private val puzzleById = packs.flatMap { it.puzzles }.associateBy { it.id }

    fun get(packId: String): PuzzlePack? = packById[packId]

    fun getPuzzle(id: String): Puzzle? = puzzleById[id]

    val allPuzzles: List<Puzzle> get() = packs.flatMap { it.puzzles }

    companion object {
        const val ASSET_PATH = "puzzles/puzzles.json"

        fun empty(error: String? = null): PuzzleRepository =
            PuzzleRepository(version = 0, packs = emptyList(), loadError = error)

        fun fromJson(json: String): PuzzleRepository = try {
            val root = org.json.JSONObject(json)
            val version = root.optInt("version", 1)
            val packsJson = root.optJSONArray("packs")
                ?: return empty("Missing packs array")
            val packs = ArrayList<PuzzlePack>(packsJson.length())
            for (i in 0 until packsJson.length()) {
                val packJson = packsJson.optJSONObject(i) ?: continue
                val id = packJson.optString("id").takeIf { it.isNotBlank() } ?: continue
                val puzzlesJson = packJson.optJSONArray("puzzles") ?: continue
                val puzzles = ArrayList<Puzzle>(puzzlesJson.length())
                for (j in 0 until puzzlesJson.length()) {
                    val puzzleJson = puzzlesJson.optJSONObject(j) ?: continue
                    parsePuzzle(puzzleJson)?.let { puzzles.add(it) }
                }
                packs.add(
                    PuzzlePack(
                        id = id,
                        title = packJson.optString("title", id),
                        emoji = packJson.optString("emoji", "🐣"),
                        color = packJson.optString("color", "#FFD166"),
                        description = packJson.optString("description", ""),
                        puzzles = puzzles,
                    )
                )
            }
            PuzzleRepository(version, packs, null)
        } catch (t: Throwable) {
            empty("Could not read puzzle data: ${t.message}")
        }

        fun fromStream(input: java.io.InputStream): PuzzleRepository =
            runCatching {
                input.bufferedReader(Charsets.UTF_8).use { fromJson(it.readText()) }
            }.getOrElse { empty("Could not read puzzle data: ${it.message}") }

        fun fromAssets(context: android.content.Context): PuzzleRepository =
            runCatching {
                context.assets.open(ASSET_PATH).use { fromStream(it) }
            }.getOrElse { empty("Could not open $ASSET_PATH: ${it.message}") }

        private fun parsePuzzle(json: org.json.JSONObject): Puzzle? {
            val id = json.optString("id").takeIf { it.isNotBlank() } ?: return null
            val kind = PuzzleKind.fromWire(json.optString("kind")) ?: return null
            val fen = json.optString("fen").takeIf { it.isNotBlank() } ?: return null
            if (runCatching { Position.fromFen(fen) }.isFailure) return null

            val targets = ArrayList<Square>()
            json.optJSONArray("targets")?.let { array ->
                for (i in 0 until array.length()) {
                    Square.parseOrNull(array.optString(i))?.let { targets.add(it) }
                }
            }
            val solutions = ArrayList<String>()
            json.optJSONArray("solutions")?.let { array ->
                for (i in 0 until array.length()) {
                    val solution = array.optString(i)
                    if (solution.isNotBlank()) solutions.add(solution)
                }
            }

            return Puzzle(
                id = id,
                kind = kind,
                piece = json.optString("piece", "pawn"),
                fen = fen,
                start = Square.parseOrNull(json.optString("start")),
                target = Square.parseOrNull(json.optString("target")),
                maxMoves = json.opt("maxMoves")?.let { if (it is Number) it.toInt() else null },
                targets = targets,
                solutions = solutions,
                instruction = json.optString("instruction", ""),
                hint = json.optString("hint", ""),
                difficulty = json.optInt("difficulty", 1),
                explanation = json.optString("explanation", ""),
            )
        }
    }
}
