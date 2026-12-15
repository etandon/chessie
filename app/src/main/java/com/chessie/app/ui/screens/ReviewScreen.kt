package com.chessie.app.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chessie.app.audio.ChessieAudio
import com.chessie.app.engine.Color as PieceColor
import com.chessie.app.engine.Position
import com.chessie.app.engine.Square
import com.chessie.app.puzzles.Puzzle
import com.chessie.app.puzzles.PuzzleKind
import com.chessie.app.puzzles.PuzzlePack
import com.chessie.app.puzzles.buildBoardSummary
import com.chessie.app.puzzles.buildReviewLine
import com.chessie.app.puzzles.escapeCrossSquares
import com.chessie.app.puzzles.solveTitle
import com.chessie.app.ui.components.BigButton
import com.chessie.app.ui.components.ChessBoard
import com.chessie.app.ui.components.Mascot
import com.chessie.app.ui.components.StarRow
import com.chessie.app.ui.theme.Cocoa
import com.chessie.app.ui.theme.Cream
import com.chessie.app.ui.theme.Grass
import com.chessie.app.ui.theme.LocalReducedMotion
import com.chessie.app.ui.theme.Warm

/**
 * Full-screen, read-only solved-board review. Reused by the post-solve flow
 * (the PuzzleScreen keeps its solved ViewModel mounted) and by a reopened
 * solved puzzle's "See how you won" landing.
 */
@Composable
fun ReviewScreen(
    pack: PuzzlePack,
    puzzle: Puzzle,
    audio: ChessieAudio,
    position: Position,
    lastMove: Pair<Square, Square>?,
    foundTargets: Set<Square>,
    stars: Int,
    reviewNextLabel: String,
    reviewNextDescription: String,
    reviewNextOnClickLabel: String,
    onBack: () -> Unit,
    onNext: () -> Unit,
    backDescription: String = "Back to your stars",
) {
    val fontScale = LocalDensity.current.fontScale
    val reduced = LocalReducedMotion.current
    val reviewLine = remember(puzzle.id, lastMove) { buildReviewLine(puzzle, lastMove) }
    val boardSummary = remember(puzzle.id, lastMove) { buildBoardSummary(puzzle, lastMove) }
    val arrows = remember(puzzle.kind, lastMove) {
        if (puzzle.kind == PuzzleKind.CAPTURE) {
            emptyList()
        } else {
            lastMove?.let { listOf(it) } ?: emptyList()
        }
    }
    val escapeCrosses = remember(puzzle.id, position, lastMove) {
        escapeCrossSquares(puzzle, lastMove, position)
    }
    val blackKing = position.kingSquare(PieceColor.BLACK)
    val showKingCheck = puzzle.kind != PuzzleKind.CHECK &&
        blackKing != null &&
        position.isInCheck(PieceColor.BLACK)
    var replayToken by remember { mutableIntStateOf(0) }
    val replayProgress = remember { Animatable(1f) }

    LaunchedEffect(puzzle.id) {
        audio.speak(reviewLine.spoken, flush = true)
    }
    LaunchedEffect(replayToken) {
        if (replayToken == 0) return@LaunchedEffect
        if (reduced || arrows.isEmpty()) {
            replayProgress.snapTo(1f)
        } else {
            replayProgress.snapTo(0f)
            replayProgress.animateTo(1f, animationSpec = tween(durationMillis = 450))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
            .testTag("review-screen"),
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
                        onClickLabel = backDescription,
                        onClick = onBack,
                    )
                    .testTag("review-back")
                    .semantics {
                        role = Role.Button
                        contentDescription = backDescription
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text("◀", fontSize = 24.sp, color = Cocoa)
            }
            Text(
                text = solveTitle(puzzle.kind),
                color = Cocoa,
                fontSize = if (fontScale >= 1.5f) 16.sp else 24.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp)
                    .testTag("review-title")
                    .semantics {
                        heading()
                    },
            )
            StarRow(
                stars = stars,
                dimension = 20.dp,
                gap = 2.dp,
                modifier = Modifier
                    .testTag("review-stars")
                    .semantics { contentDescription = "$stars of 3 stars" },
            )
        }

        Column(
            modifier = Modifier
                .padding(horizontal = 14.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Warm)
                .padding(horizontal = 12.dp, vertical = 12.dp)
                .testTag("review-explanation")
                .semantics { liveRegion = LiveRegionMode.Polite },
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Mascot(dimension = 40.dp, animate = false)
                Spacer(Modifier.width(10.dp))
                Text(
                    text = reviewLine.text,
                    color = Cocoa,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 22.sp,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(max = 132.dp)
                        .verticalScroll(rememberScrollState()),
                )
                Spacer(Modifier.width(8.dp))
                ReviewSpeakerButton(onClick = {
                    audio.speak(reviewLine.spoken, flush = true)
                })
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            val boardSize = minOf(maxWidth, maxHeight, 520.dp)
            Box(
                modifier = Modifier
                    .size(boardSize)
                    .testTag("review-board")
                    .semantics { contentDescription = boardSummary },
                contentAlignment = Alignment.Center,
            ) {
                ChessBoard(
                    pieceAt = position::pieceAt,
                    selected = null,
                    destinations = emptyList(),
                    ghostSquares = if (puzzle.kind == PuzzleKind.CAPTURE) foundTargets else emptySet(),
                    checkSquare = if (showKingCheck) blackKing else null,
                    attackFrom = if (showKingCheck) lastMove?.second else null,
                    lastMove = lastMove,
                    target = if (puzzle.kind == PuzzleKind.MAZE) puzzle.target else null,
                    hintSource = null,
                    hintDestination = null,
                    hintPhase = 0,
                    wobbleId = 0,
                    solutionArrows = arrows,
                    solutionProgress = replayProgress.value,
                    reviewMode = true,
                    reviewSource = if (puzzle.kind == PuzzleKind.CAPTURE) puzzle.start else null,
                    escapeCrosses = escapeCrosses,
                    onSquareTap = {},
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 84.dp)
                .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val recycleInteraction = remember { MutableInteractionSource() }
            val compact = fontScale >= 1.5f
            Box(
                modifier = Modifier
                    .width(if (compact) 72.dp else 112.dp)
                    .height(72.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Warm)
                    .border(2.dp, Cocoa, RoundedCornerShape(24.dp))
                    .clickable(
                        interactionSource = recycleInteraction,
                        indication = null,
                        role = Role.Button,
                        onClickLabel = "Replay the winning move",
                        onClick = {
                            replayToken++
                            audio.speak(reviewLine.spoken, flush = true)
                        },
                    )
                    .testTag("review-replay")
                    .semantics {
                        role = Role.Button
                        contentDescription = "Show it again"
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (compact) "🔁" else "🔁 Again",
                    color = Cocoa,
                    fontSize = if (compact) 26.sp else 20.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                )
            }
            BigButton(
                text = reviewNextLabel,
                onClick = onNext,
                modifier = Modifier
                    .weight(1f)
                    .height(72.dp)
                    .testTag("review-next"),
                containerColor = Grass,
                contentColor = Cocoa,
                fontSize = 24,
                description = reviewNextDescription,
                onClickLabel = reviewNextOnClickLabel,
            )
        }
    }
}

@Composable
internal fun ReviewSpeakerButton(onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(Cream)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClickLabel = "Replay explanation",
                onClick = onClick,
            )
            .testTag("review-speaker")
            .semantics {
                role = Role.Button
                contentDescription = "Hear why you won"
            },
        contentAlignment = Alignment.Center,
    ) {
        Text("🔊", fontSize = 22.sp)
    }
}
