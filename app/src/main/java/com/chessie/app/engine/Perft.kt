package com.chessie.app.engine

object Perft {
    fun nodes(position: Position, depth: Int): Long {
        require(depth >= 0) { "Perft depth must be non-negative" }
        if (depth == 0) return 1L
        val moves = position.legalMoves()
        if (depth == 1) return moves.size.toLong()
        var total = 0L
        for (move in moves) {
            total += nodes(position.applyUnchecked(move), depth - 1)
        }
        return total
    }
}
