package com.chessie.app.audio

import com.chessie.app.puzzles.PuzzleKind
import com.chessie.app.puzzles.solveTitle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeechLinesTest {

    @Test
    fun numberWordsCoverZeroToNinetyNine() {
        assertEquals("zero", SpeechLines.numberWords(0))
        assertEquals("one", SpeechLines.numberWords(1))
        assertEquals("ten", SpeechLines.numberWords(10))
        assertEquals("eleven", SpeechLines.numberWords(11))
        assertEquals("nineteen", SpeechLines.numberWords(19))
        assertEquals("twenty", SpeechLines.numberWords(20))
        assertEquals("twenty-one", SpeechLines.numberWords(21))
        assertEquals("forty", SpeechLines.numberWords(40))
        assertEquals("forty-seven", SpeechLines.numberWords(47))
        assertEquals("fifty", SpeechLines.numberWords(50))
        assertEquals("ninety-nine", SpeechLines.numberWords(99))
        for (n in 0..99) {
            val words = SpeechLines.numberWords(n)
            assertTrue("digits in $words", words.none { it.isDigit() })
            assertTrue(words.all { it.code in 0x20..0x7E })
            assertFalse(words.startsWith("-"))
            assertFalse(words.endsWith("-"))
        }
        assertEquals(100, (0..99).map { SpeechLines.numberWords(it) }.toSet().size)
    }

    @Test
    fun starCountGrammarAndFixedHighLine() {
        assertEquals("You have zero stars!", SpeechLines.starCount(0))
        assertEquals("You have one star!", SpeechLines.starCount(1))
        assertEquals("You have two stars!", SpeechLines.starCount(2))
        assertEquals("You have forty-seven stars!", SpeechLines.starCount(47))
        assertEquals("You have ninety-nine stars!", SpeechLines.starCount(99))
        assertEquals("You have so many stars!", SpeechLines.starCount(100))
        assertEquals("You have so many stars!", SpeechLines.starCount(471))
        assertFalse(SpeechLines.starCount(1).contains("stars"))
        assertTrue(SpeechLines.starCount(2).contains("stars"))
        assertEquals(101, (0..99).map { SpeechLines.starCount(it) }.toSet().size + 1)
        val higher = (100..471).map { SpeechLines.starCount(it) }.toSet()
        assertEquals(setOf("You have so many stars!"), higher)
    }

    @Test
    fun puzzleNumberAndEscapeUseWords() {
        assertEquals("Puzzle one!", SpeechLines.puzzleNumber(1))
        assertEquals("Puzzle forty-seven!", SpeechLines.puzzleNumber(47))
        assertEquals("Puzzle fifty!", SpeechLines.puzzleNumber(50))
        assertEquals("Puzzle one!", SpeechLines.puzzleNumber(0))
        assertEquals("Let's play!", SpeechLines.puzzleNumber(51))
        assertEquals("Let's play!", SpeechLines.puzzleNumber(1050))
        assertEquals("Escape zero of five safe kings first!", SpeechLines.escape(0))
        assertEquals("Escape three of five safe kings first!", SpeechLines.escape(3))
        assertEquals("Escape five of five safe kings first!", SpeechLines.escape(5))
        assertEquals("Escape zero of five safe kings first!", SpeechLines.escape(-2))
        assertEquals("Escape five of five safe kings first!", SpeechLines.escape(9))
        assertEquals(50, (1..50).map { SpeechLines.puzzleNumber(it) }.toSet().size)
        assertEquals(6, (0..5).map { SpeechLines.escape(it) }.toSet().size)
    }

    @Test
    fun celebrationCombosAreExactlyThirtySixAndAvoidDuplicateTitles() {
        val titles = PuzzleKind.entries.map { solveTitle(it) }.toSet()
        assertEquals(4, titles.size)
        assertEquals(3, SpeechLines.SPOKEN_PRAISES.size)
        val lines = LinkedHashSet<String>()
        for (title in titles) {
            for (stars in 1..3) {
                for (praise in SpeechLines.SPOKEN_PRAISES) {
                    val line = SpeechLines.celebrationLine(title, stars, praise)
                    lines += line
                    assertTrue(line.startsWith("$title You got "))
                    val numberWord = when (stars) {
                        1 -> "one"
                        2 -> "two"
                        else -> "three"
                    }
                    val starWord = if (stars == 1) "star" else "stars"
                    assertEquals("$title You got $numberWord $starWord! $praise", line)
                    assertTrue(line.none { it.isDigit() })
                }
            }
        }
        assertEquals(36, lines.size)
        assertEquals(
            "Checkmate! You got three stars! Yay! Super job!",
            SpeechLines.celebrationLine("Checkmate!", 3, SpeechLines.PRAISE_YAY_SPOKEN),
        )
        assertEquals(
            "You did it! You got one star! High five! Great job!",
            SpeechLines.celebrationLine("You did it!", 1, SpeechLines.PRAISE_HIGH_FIVE_SPOKEN),
        )
        for (line in lines) {
            val occurrences = Regex(Regex.escape("You did it!")).findAll(line).count()
            assertTrue("repeated title in: $line", occurrences <= 1)
            assertFalse("old duplicated praise: $line", line.contains("Yay! You did it!"))
        }
    }

    @Test
    fun copyFixesAndStaticLines() {
        assertEquals("Yay! Super job!", SpeechLines.PRAISE_YAY_SPOKEN)
        assertEquals("Let's play!", SpeechLines.LETS_PLAY)
        assertEquals("Hi! I'm Chessie. Let's play!", SpeechLines.GREETING)
        assertEquals("Hmm. Try another square.", SpeechLines.TRY_ANOTHER)
        assertEquals("Almost! Look for a trick.", SpeechLines.ALMOST_TACTIC)
        assertEquals("Almost! The king got away. Look for a check.", SpeechLines.ALMOST_CHECK)
        assertEquals("Tomorrow has a new puzzle!", SpeechLines.TOMORROW)
        assertEquals("Finish the one before!", SpeechLines.FINISH_PREVIOUS)
        assertEquals("Trap the black king in one move!", SpeechLines.MATE1_INSTRUCTION)
        assertEquals("Your king is in check! Find a safe move.", SpeechLines.CHECK_INSTRUCTION)
        for (line in SpeechLines.STATIC_LINES + SpeechLines.SPOKEN_PRAISES) {
            assertTrue(line.isNotBlank())
            assertTrue("bad chars in: $line", line.all { it.code in 0x20..0x7E })
            assertTrue("digit in: $line", line.none { it.isDigit() })
        }
    }
}
