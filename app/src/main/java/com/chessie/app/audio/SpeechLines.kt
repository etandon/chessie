package com.chessie.app.audio

/**
 * Single source of truth for every spoken line that is built from data or
 * written as a literal in the UI. Spoken scripts use number words (never raw
 * digits), keep singular/plural grammar, and never include emoji or glyphs.
 * The inventory generator and `VoiceInventoryTest` both rely on this object,
 * so copy drift fails the build instead of silently falling back to TTS.
 */
object SpeechLines {
    const val LETS_PLAY = "Let's play!"
    const val GREETING = "Hi! I'm Chessie. Let's play!"
    const val TRY_ANOTHER = "Hmm. Try another square."
    const val ALMOST_TACTIC = "Almost! Look for a trick."
    const val ALMOST_CHECK = "Almost! The king got away. Look for a check."
    const val TOMORROW = "Tomorrow has a new puzzle!"
    const val FINISH_PREVIOUS = "Finish the one before!"
    const val MATE1_INSTRUCTION = "Trap the black king in one move!"
    const val CHECK_INSTRUCTION = "Your king is in check! Find a safe move."

    const val PRAISE_YAY_SPOKEN = "Yay! Super job!"
    const val PRAISE_HIGH_FIVE_SPOKEN = "High five! Great job!"
    const val PRAISE_WOW_SPOKEN = "Wow! Look at you go!"

    val SPOKEN_PRAISES: List<String> = listOf(
        PRAISE_YAY_SPOKEN,
        PRAISE_HIGH_FIVE_SPOKEN,
        PRAISE_WOW_SPOKEN,
    )

    /** Fixed literals spoken directly by call sites (pack titles are data-driven). */
    val STATIC_LINES: List<String> = listOf(
        LETS_PLAY,
        GREETING,
        TRY_ANOTHER,
        ALMOST_TACTIC,
        ALMOST_CHECK,
        TOMORROW,
        FINISH_PREVIOUS,
        MATE1_INSTRUCTION,
        CHECK_INSTRUCTION,
    )

    private val ONES = arrayOf(
        "zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine",
        "ten", "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen",
        "seventeen", "eighteen", "nineteen",
    )

    private val TENS = arrayOf(
        "", "", "twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety",
    )

    /** Number words for 0..99, hyphenated (for example "twenty-one"). */
    fun numberWords(n: Int): String {
        require(n in 0..99) { "numberWords supports 0..99, got $n" }
        if (n < 20) return ONES[n]
        val tens = TENS[n / 10]
        val ones = n % 10
        return if (ones == 0) tens else "$tens-${ONES[ones]}"
    }

    fun starCount(stars: Int): String = when {
        stars <= 0 -> "You have zero stars!"
        stars == 1 -> "You have one star!"
        stars in 2..99 -> "You have ${numberWords(stars)} stars!"
        else -> "You have so many stars!"
    }

    /** Bundled puzzle-number clips cover 1..50; higher puzzles use "Let's play!". */
    fun puzzleNumber(n: Int): String = when {
        n <= 1 -> "Puzzle one!"
        n <= 50 -> "Puzzle ${numberWords(n)}!"
        else -> LETS_PLAY
    }

    /** Locked Checkmate island: 0..5 solved safe-king puzzles. */
    fun escape(solvedKings: Int): String =
        "Escape ${numberWords(solvedKings.coerceIn(0, 5))} of five safe kings first!"

    fun celebrationLine(title: String, stars: Int, spokenPraise: String): String {
        val count = numberWords(stars.coerceIn(0, 99))
        val starWord = if (stars == 1) "star" else "stars"
        return "$title You got $count $starWord! $spokenPraise"
    }
}
