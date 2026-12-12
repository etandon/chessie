package com.chessie.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chessie.app.audio.ChessieAudio
import com.chessie.app.puzzles.Puzzle
import com.chessie.app.puzzles.PuzzleKind
import com.chessie.app.puzzles.PuzzlePack
import com.chessie.app.ui.components.ChessBoard
import com.chessie.app.ui.components.Mascot
import com.chessie.app.ui.components.StarIcon
import com.chessie.app.ui.theme.Cocoa
import com.chessie.app.ui.theme.Cream
import com.chessie.app.ui.theme.Sunny
import com.chessie.app.ui.theme.Warm
import com.chessie.app.viewmodel.PuzzleViewModel
import com.chessie.app.viewmodel.TapOutcome
import kotlinx.coroutines.delay

@Composable
fun PuzzleScreen(
    pack: PuzzlePack,
    puzzle: Puzzle,
    audio: ChessieAudio,
    onBack: () -> Unit,
    onSolved: (stars: Int) -> Unit,
) {
    val viewModel = remember(puzzle.id) { PuzzleViewModel(puzzle) }
    var hintPhase by remember { mutableIntStateOf(0) }
    val instruction = when (puzzle.kind) {
        PuzzleKind.MATE1 -> "Trap the black king in one move!"
        PuzzleKind.CHECK -> "Your king is in check! Find a safe move."
        else -> puzzle.instruction
    }

    LaunchedEffect(puzzle.id) {
        audio.speak(instruction, flush = true)
    }
    LaunchedEffect(viewModel.wobbleId) {
        if (viewModel.wobbleId > 0) audio.gentleRetry()
    }
    LaunchedEffect(viewModel.almostId) {
        if (viewModel.almostId > 0) audio.speak("Almost! The king got away. Look for a check.", flush = false)
    }
    LaunchedEffect(viewModel.hintRequest) {
        if (viewModel.hintRequest == 0) return@LaunchedEffect
        audio.speak(puzzle.hint, flush = false)
        hintPhase = 1
        delay(650)
        hintPhase = 2
        delay(1500)
        hintPhase = 0
    }
    LaunchedEffect(viewModel.solveStars) {
        val stars = viewModel.solveStars ?: return@LaunchedEffect
        audio.star()
        onSolved(stars)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val backInteraction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = backInteraction,
                        indication = null,
                        onClick = onBack,
                    )
                    .testTag("puzzle-back")
                    .semantics { contentDescription = "Back to puzzles" },
                contentAlignment = Alignment.Center,
            ) {
                Text("◀", fontSize = 24.sp, color = Cocoa)
            }
            Text(
                text = "${pack.emoji} ${pack.title}",
                color = Cocoa,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }

        InstructionCard(
            instruction = instruction,
            foundTargets = viewModel.foundTargets.size,
            totalTargets = if (viewModel.isCapture) puzzle.targets.size else 0,
            onSpeak = { audio.speak(instruction, flush = true) },
            modifier = Modifier.padding(horizontal = 14.dp),
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            val boardSize = minOf(maxWidth, maxHeight, 520.dp)
            ChessBoard(
                pieceAt = viewModel::pieceAt,
                selected = viewModel.selected,
                destinations = viewModel.destinations,
                ghostSquares = if (viewModel.isCapture) viewModel.foundTargets else emptySet(),
                checkSquare = if (puzzle.kind == PuzzleKind.CHECK && !viewModel.solved) {
                    viewModel.position.kingSquare(com.chessie.app.engine.Color.WHITE)
                } else {
                    null
                },
                attackFrom = if (puzzle.kind == PuzzleKind.CHECK && !viewModel.solved) {
                    viewModel.checkerSquare()
                } else {
                    null
                },
                lastMove = viewModel.lastMove,
                target = puzzle.target,
                hintSource = viewModel.hintSource,
                hintDestination = viewModel.hintDestination,
                hintPhase = hintPhase,
                wobbleId = viewModel.wobbleId,
                onSquareTap = { square ->
                    when (viewModel.tapSquare(square)) {
                        TapOutcome.MOVED -> audio.move()
                        TapOutcome.CAPTURED -> audio.capture()
                        else -> Unit
                    }
                },
                modifier = Modifier.size(boardSize),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(76.dp)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End,
        ) {
            val hintInteraction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(Sunny)
                    .clickable(
                        interactionSource = hintInteraction,
                        indication = null,
                        onClick = { viewModel.requestHint() },
                    )
                    .testTag("hint-button")
                    .semantics { contentDescription = "Hint" },
                contentAlignment = Alignment.Center,
            ) {
                Text("💡", fontSize = 30.sp)
            }
        }
    }
}

@Composable
private fun InstructionCard(
    instruction: String,
    foundTargets: Int,
    totalTargets: Int,
    onSpeak: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Warm)
            .padding(horizontal = 12.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Mascot(dimension = 40.dp)
            Spacer(Modifier.width(10.dp))
            Text(
                text = instruction,
                color = Cocoa,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
                maxLines = 4,
                lineHeight = 22.sp,
            )
            Spacer(Modifier.width(8.dp))
            SpeakerButton(onClick = onSpeak)
        }
        if (totalTargets > 0) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (index in 0 until totalTargets) {
                    StarIcon(
                        filled = index < foundTargets,
                        dimension = 24.dp,
                    )
                    Spacer(Modifier.width(4.dp))
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "$foundTargets of $totalTargets",
                    color = Cocoa,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun SpeakerButton(onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(52.dp)
            .clip(CircleShape)
            .background(Cream)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .testTag("speaker-button")
            .semantics { contentDescription = "Hear the instruction" },
        contentAlignment = Alignment.Center,
    ) {
        Text("🔊", fontSize = 24.sp)
    }
}
