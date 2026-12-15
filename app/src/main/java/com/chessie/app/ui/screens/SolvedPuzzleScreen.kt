package com.chessie.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chessie.app.audio.ChessieAudio
import com.chessie.app.data.ProgressSnapshot
import com.chessie.app.engine.Position
import com.chessie.app.puzzles.Puzzle
import com.chessie.app.puzzles.PuzzleKind
import com.chessie.app.puzzles.PuzzlePack
import com.chessie.app.puzzles.parseUciMove
import com.chessie.app.ui.components.BigButton
import com.chessie.app.ui.components.Mascot
import com.chessie.app.ui.components.StarRow
import com.chessie.app.ui.theme.Cocoa
import com.chessie.app.ui.theme.Cream
import com.chessie.app.ui.theme.Grass
import com.chessie.app.ui.theme.Sunny
import com.chessie.app.ui.theme.Warm

/**
 * Landing shown when a completed puzzle tile is reopened: offers a read-only
 * look at the stored winning position or a fresh replay from move one.
 */
@Composable
fun SolvedPuzzleScreen(
    pack: PuzzlePack,
    puzzle: Puzzle,
    progress: ProgressSnapshot,
    audio: ChessieAudio,
    onPlayAgain: () -> Unit,
    onBack: () -> Unit,
    onDone: () -> Unit,
) {
    var reviewing by remember(puzzle.id) { mutableStateOf(false) }
    val stars = progress.completed[puzzle.id] ?: 0
    val storedMove = remember(progress.lastMoves[puzzle.id], puzzle.id) {
        parseUciMove(progress.lastMoves[puzzle.id])
    }
    val initialPosition = puzzle.position
    val finalPosition = remember(
        puzzle.id,
        progress.lastFens[puzzle.id],
        progress.lastMoves[puzzle.id],
    ) {
        progress.lastFens[puzzle.id]?.let { fen ->
            runCatching { Position.fromFen(fen) }.getOrNull()
        } ?: storedMove?.let { (from, to) ->
            initialPosition?.let { start ->
                start.legalMovesFrom(from)
                    .firstOrNull { it.to == to }
                    ?.let { move -> start.applyUnchecked(move) }
            }
        }
    }
    val canReview = puzzle.kind == PuzzleKind.CAPTURE ||
        (storedMove != null && finalPosition != null)

    BackHandler(enabled = reviewing) {
        audio.stopSpeech()
        reviewing = false
    }

    if (reviewing && canReview) {
        val reviewPosition = finalPosition ?: initialPosition
        if (reviewPosition != null) {
            ReviewScreen(
                pack = pack,
                puzzle = puzzle,
                audio = audio,
                position = reviewPosition,
                lastMove = if (puzzle.kind == PuzzleKind.CAPTURE) null else storedMove,
                foundTargets = if (puzzle.kind == PuzzleKind.CAPTURE) puzzle.targets.toSet() else emptySet(),
                stars = stars,
                reviewNextLabel = "DONE ▶",
                reviewNextDescription = "Done",
                reviewNextOnClickLabel = "Back to puzzles",
                onBack = {
                    audio.stopSpeech()
                    reviewing = false
                },
                onNext = onDone,
                backDescription = "Back to solved card",
            )
            return
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream),
        contentAlignment = Alignment.Center,
    ) {
        val maxCardHeight = (maxHeight - 24.dp).coerceAtLeast(200.dp)
        Column(
            modifier = Modifier
                .widthIn(max = 340.dp)
                .fillMaxWidth(0.88f)
                .heightIn(max = maxCardHeight)
                .clip(RoundedCornerShape(32.dp))
                .background(Warm)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 20.dp)
                .testTag("solved-landing"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Mascot(dimension = 88.dp)
            Spacer(Modifier.height(6.dp))
            Text(
                text = "You solved this!",
                color = Cocoa,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(10.dp))
            StarRow(stars = stars, dimension = 42.dp, gap = 6.dp)
            Spacer(Modifier.height(18.dp))
            if (canReview) {
                BigButton(
                    text = "👀 See how you won",
                    onClick = { reviewing = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .testTag("solved-review"),
                    containerColor = Sunny,
                    contentColor = Cocoa,
                    fontSize = 21,
                    description = "See how you won",
                    onClickLabel = "Open review",
                    borderColor = Cocoa,
                )
                Spacer(Modifier.height(10.dp))
            }
            BigButton(
                text = "🔁 Play again ▶",
                onClick = onPlayAgain,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp)
                    .testTag("solved-replay"),
                containerColor = Grass,
                contentColor = Cocoa,
                fontSize = 23,
                description = "Play again",
                onClickLabel = "Play this puzzle again",
            )
            Spacer(Modifier.height(8.dp))
            BigButton(
                text = "◀ Back",
                onClick = onBack,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("solved-back"),
                containerColor = Cream,
                contentColor = Cocoa,
                fontSize = 20,
            )
        }
    }
}
