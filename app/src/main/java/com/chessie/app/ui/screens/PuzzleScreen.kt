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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chessie.app.audio.ChessieAudio
import com.chessie.app.audio.SpeechLines
import com.chessie.app.engine.Square
import com.chessie.app.puzzles.Puzzle
import com.chessie.app.puzzles.PuzzleKind
import com.chessie.app.puzzles.PuzzlePack
import com.chessie.app.puzzles.SolvedSnapshot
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
    onSolved: (SolvedSnapshot) -> Unit,
    reviewMode: Boolean = false,
    reviewNextLabel: String = "NEXT ▶",
    reviewNextDescription: String = "Next",
    reviewNextOnClickLabel: String = "Go to next puzzle",
    onReviewBack: () -> Unit = {},
    onReviewNext: () -> Unit = {},
) {
    val viewModel = remember(puzzle.id) { PuzzleViewModel(puzzle) }
    val fontScale = LocalDensity.current.fontScale
    var almostMessage by remember { mutableStateOf<String?>(null) }
    var hintVisible by remember { mutableStateOf(false) }
    var missMark by remember { mutableStateOf<Square?>(null) }
    val instruction = when (puzzle.kind) {
        PuzzleKind.MATE1 -> SpeechLines.MATE1_INSTRUCTION
        PuzzleKind.CHECK -> SpeechLines.CHECK_INSTRUCTION
        else -> puzzle.instruction
    }

    LaunchedEffect(puzzle.id) {
        // Queue behind a just-started navigation line ("Let's play!" / "Puzzle one!")
        // so that line is not clipped after ~50 ms; starts immediately when idle.
        audio.speak(instruction, flush = false)
    }
    LaunchedEffect(viewModel.wobbleId) {
        if (viewModel.wobbleId > 0) {
            audio.gentleRetry()
            missMark = viewModel.missSquare
            if (viewModel.misses % 2 == 1) {
                audio.speak(SpeechLines.TRY_ANOTHER, flush = true)
            }
            delay(500)
            missMark = null
        }
    }
    LaunchedEffect(viewModel.almostId) {
        if (viewModel.almostId > 0) {
            val line = when (puzzle.kind) {
                PuzzleKind.TACTIC -> SpeechLines.ALMOST_TACTIC
                else -> SpeechLines.ALMOST_CHECK
            }
            audio.speak(line, flush = true)
            almostMessage = "Almost! Try another move."
            delay(2000)
            almostMessage = null
        }
    }
    LaunchedEffect(viewModel.movesPlayed) {
        if (viewModel.movesPlayed > 0) almostMessage = null
    }
    LaunchedEffect(viewModel.hintRequest) {
        if (viewModel.hintRequest == 0) return@LaunchedEffect
        hintVisible = true
        audio.speak(puzzle.hint, flush = true)
    }
    LaunchedEffect(viewModel.solveStars) {
        val stars = viewModel.solveStars ?: return@LaunchedEffect
        hintVisible = false
        almostMessage = null
        missMark = null
        audio.star()
        onSolved(
            SolvedSnapshot(
                stars = stars,
                lastMove = viewModel.lastMove,
                position = viewModel.position,
                foundTargets = viewModel.foundTargets,
            )
        )
    }

    if (reviewMode) {
        ReviewScreen(
            pack = pack,
            puzzle = puzzle,
            audio = audio,
            position = viewModel.position,
            lastMove = viewModel.lastMove,
            foundTargets = viewModel.foundTargets,
            stars = viewModel.solveStars ?: 0,
            reviewNextLabel = reviewNextLabel,
            reviewNextDescription = reviewNextDescription,
            reviewNextOnClickLabel = reviewNextOnClickLabel,
            onBack = onReviewBack,
            onNext = onReviewNext,
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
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
                        role = Role.Button,
                        onClickLabel = "Back to puzzles",
                        onClick = onBack,
                    )
                    .testTag("puzzle-back")
                    .semantics {
                        role = Role.Button
                        contentDescription = "Back to puzzles"
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text("◀", fontSize = 24.sp, color = Cocoa)
            }
            Text(
                text = "${pack.emoji} ${pack.title}",
                color = Cocoa,
                fontSize = if (fontScale >= 1.5f) 14.sp else 20.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }

        InstructionCard(
            instruction = instruction,
            foundTargets = viewModel.foundTargets.size,
            totalTargets = if (viewModel.isCapture) puzzle.targets.size else 0,
            almostMessage = almostMessage,
            hintCaption = if (hintVisible) puzzle.hint else null,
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
                hintSource = if (hintVisible) viewModel.hintSource else null,
                hintDestination = if (hintVisible) viewModel.hintDestination else null,
                hintPhase = if (hintVisible) 2 else 0,
                wobbleId = viewModel.wobbleId,
                missSquare = missMark,
                onSquareTap = { square ->
                    hintVisible = false
                    almostMessage = null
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
                .heightIn(min = 76.dp)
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
                        role = Role.Button,
                        onClickLabel = "Show a hint",
                        onClick = { viewModel.requestHint() },
                    )
                    .testTag("hint-button")
                    .semantics {
                        role = Role.Button
                        contentDescription = "Hint"
                    },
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
    almostMessage: String?,
    hintCaption: String?,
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
                maxLines = 6,
                lineHeight = 22.sp,
            )
            Spacer(Modifier.width(8.dp))
            SpeakerButton(onClick = onSpeak)
        }
        almostMessage?.let { message ->
            Text(
                text = message,
                color = Cocoa,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .padding(top = 6.dp)
                    .testTag("almost-caption"),
            )
        }
        hintCaption?.let { caption ->
            Text(
                text = caption,
                color = Cocoa.copy(alpha = 0.82f),
                fontSize = 15.sp,
                lineHeight = 19.sp,
                modifier = Modifier
                    .padding(top = 6.dp)
                    .testTag("hint-caption"),
            )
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
private fun SpeakerButton(
    onClick: () -> Unit,
    tag: String = "speaker-button",
    description: String = "Hear the instruction",
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(52.dp)
            .clip(CircleShape)
            .background(Cream)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClickLabel = description,
                onClick = onClick,
            )
            .testTag(tag)
            .semantics {
                role = Role.Button
                contentDescription = description
            },
        contentAlignment = Alignment.Center,
    ) {
        Text("🔊", fontSize = 24.sp)
    }
}
