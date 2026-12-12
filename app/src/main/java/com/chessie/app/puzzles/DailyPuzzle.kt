package com.chessie.app.puzzles

import java.time.LocalDate

data class DailyRef(val packId: String, val puzzleId: String)

object DailyPuzzle {
    private val piecePacks = listOf("pawns", "knights", "bishops", "rooks", "queens", "kings")

    fun pick(date: LocalDate, packs: List<PuzzlePack>): DailyRef? {
        val all = packs.filter { it.id in piecePacks }
            .flatMap { pack -> pack.puzzles.map { pack.id to it } }
        if (all.isEmpty()) return null
        val index = Math.floorMod(date.toEpochDay(), all.size.toLong()).toInt()
        val (packId, puzzle) = all[index]
        return DailyRef(packId, puzzle.id)
    }
}
