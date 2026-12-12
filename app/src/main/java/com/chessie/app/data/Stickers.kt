package com.chessie.app.data

data class Sticker(
    val id: String,
    val emoji: String,
    val name: String,
    val how: String,
)

object Stickers {
    val all: List<Sticker> = listOf(
        Sticker("first", "🌟", "First Star", "Solve your first puzzle"),
        Sticker("five", "🖐️", "High Five", "Solve 5 puzzles"),
        Sticker("ten", "🎈", "Ten Balloons", "Solve 10 puzzles"),
        Sticker("twenty", "🚀", "Rocket", "Solve 20 puzzles"),
        Sticker("streak2", "🐣", "Two in a Row", "Play 2 days in a row"),
        Sticker("streak3", "🔥", "Warm Streak", "Play 3 days in a row"),
        Sticker("streak5", "🌈", "Rainbow Streak", "Play 5 days in a row"),
        Sticker("streak7", "👑", "Week Crown", "Play 7 days in a row"),
        Sticker("pawns", "🐥", "Pawn Party Pro", "Finish every pawn puzzle"),
        Sticker("knights", "🐴", "Knight Rider", "Finish every knight puzzle"),
        Sticker("check", "🛡️", "Safe King", "Finish every check escape"),
        Sticker("mate", "🎉", "Checkmate!", "Win your first mate"),
    )

    fun unlockedFor(completed: Map<String, Int>, streak: Int): Set<String> {
        val solved = completed.keys
        val out = LinkedHashSet<String>()
        if (solved.isNotEmpty()) out += "first"
        if (solved.size >= 5) out += "five"
        if (solved.size >= 10) out += "ten"
        if (solved.size >= 20) out += "twenty"
        if (streak >= 2) out += "streak2"
        if (streak >= 3) out += "streak3"
        if (streak >= 5) out += "streak5"
        if (streak >= 7) out += "streak7"
        if (solved.count { it.startsWith("maze-pawn") || it.startsWith("capture-pawn") } >= 12) out += "pawns"
        if (solved.count { it.startsWith("maze-knight") || it.startsWith("capture-knight") } >= 12) out += "knights"
        if (solved.count { it.startsWith("check-") } >= 15) out += "check"
        if (solved.any { it.startsWith("mate-") }) out += "mate"
        return out
    }
}
