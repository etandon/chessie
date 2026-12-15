package com.chessie.app.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chessie.app.audio.ChessieAudio
import com.chessie.app.engine.PieceType
import com.chessie.app.engine.Square
import com.chessie.app.puzzles.PuzzlePack
import com.chessie.app.ui.components.BigButton
import com.chessie.app.ui.components.Mascot
import com.chessie.app.ui.theme.Berry
import com.chessie.app.ui.theme.BoardDark
import com.chessie.app.ui.theme.BoardLight
import com.chessie.app.ui.theme.Cocoa
import com.chessie.app.ui.theme.Cream
import com.chessie.app.ui.theme.Grass
import com.chessie.app.ui.theme.LocalHighContrast
import com.chessie.app.ui.theme.LocalReducedMotion
import com.chessie.app.ui.theme.Sky
import com.chessie.app.ui.theme.Sunny
import com.chessie.app.ui.theme.WhitePiece

data class PieceLesson(
    val packId: String,
    val piece: PieceType,
    val title: String,
    val caption: String,
    val spoken: String,
    val highlights: List<Square>,
)

fun lessonFor(packId: String): PieceLesson? = when (packId) {
    "pawns" -> PieceLesson(
        "pawns", PieceType.PAWN, "Pawns march forward",
        "One step ahead. They take diagonally!",
        "Pawns march forward one square. They take diagonally!",
        listOf(sq("d4"), sq("f4"), sq("d5"), sq("e5"), sq("f5")),
    )
    "knights" -> PieceLesson(
        "knights", PieceType.KNIGHT, "Knights jump in an L",
        "Two squares, then one to the side.",
        "The knight jumps in an L. Two squares, then one to the side!",
        listOf(sq("c5"), sq("g5"), sq("d6"), sq("f6"), sq("d2"), sq("f2"), sq("c3"), sq("g3")),
    )
    "bishops" -> PieceLesson(
        "bishops", PieceType.BISHOP, "Bishops zoom diagonally",
        "They slide on one color, corner to corner.",
        "Bishops zoom along the diagonals. They stay on one color!",
        diagonalRays(),
    )
    "rooks" -> PieceLesson(
        "rooks", PieceType.ROOK, "Rooks roll straight",
        "Across or up and down, as far as they like.",
        "Rooks roll in straight lines. Across, or up and down!",
        straightRays(),
    )
    "queens" -> PieceLesson(
        "queens", PieceType.QUEEN, "The queen goes almost anywhere",
        "Straight or diagonal. She is super fast!",
        "The queen slides straight or diagonally. She is super fast!",
        diagonalRays() + straightRays(),
    )
    "kings" -> PieceLesson(
        "kings", PieceType.KING, "Kings take one small step",
        "One square in any direction. Careful!",
        "The king takes one small step in any direction. Careful!",
        kingNeighbours(),
    )
    "check" -> PieceLesson(
        "check", PieceType.KING, "Check! Help the king",
        "Move, block, or take the checker!",
        "Your king is in check! Move away, block the checker, or take it.",
        kingNeighbours(),
    )
    "mate1" -> PieceLesson(
        "mate1", PieceType.QUEEN, "Checkmate!",
        "Check plus no escape. You win!",
        "Checkmate! The king is in check and has no escape. You win!",
        straightRays() + diagonalRays(),
    )
    "tactics" -> PieceLesson(
        "tactics", PieceType.KNIGHT, "Tricky tricks!",
        "Free piece, fork, or back-rank mate?",
        "Look for a free piece, a fork, or a back-rank mate!",
        listOf(sq("c5"), sq("g5"), sq("d6"), sq("f6"), sq("d2"), sq("f2"), sq("c3"), sq("g3")),
    )
    else -> null
}

private fun sq(name: String): Square = Square.parse(name)!!

private fun diagonalRays(): List<Square> {
    val out = ArrayList<Square>()
    for (d in listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1)) {
        for (step in 1..3) {
            val f = 4 + d.first * step
            val r = 4 + d.second * step
            if (f in 0..7 && r in 0..7) out.add(Square(f, r))
        }
    }
    return out
}

private fun straightRays(): List<Square> {
    val out = ArrayList<Square>()
    for (d in listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)) {
        for (step in 1..3) {
            val f = 4 + d.first * step
            val r = 4 + d.second * step
            if (f in 0..7 && r in 0..7) out.add(Square(f, r))
        }
    }
    return out
}

private fun kingNeighbours(): List<Square> {
    val out = ArrayList<Square>()
    for (df in -1..1) for (dr in -1..1) {
        if (df == 0 && dr == 0) continue
        out.add(Square(4 + df, 4 + dr))
    }
    return out
}

@Composable
fun PieceIntroOverlay(
    pack: PuzzlePack,
    audio: ChessieAudio,
    onClose: () -> Unit,
    onTry: () -> Unit,
) {
    val lesson = lessonFor(pack.id) ?: run {
        onClose()
        return
    }
    LaunchedEffect(pack.id) {
        // Queue behind the pack-title line that just started on the way here.
        audio.speak(lesson.spoken, flush = false)
    }
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(Cocoa.copy(alpha = 0.45f))
                .pointerInput(Unit) {
                    detectTapGestures { }
                },
        )
        Column(
            modifier = Modifier
                .widthIn(max = 340.dp)
                .fillMaxWidth(0.90f)
                .clip(RoundedCornerShape(28.dp))
                .background(Cream)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 16.dp)
                .testTag("piece-intro-${pack.id}"),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                val close = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = close,
                            indication = null,
                            role = Role.Button,
                            onClickLabel = "Close lesson",
                            onClick = onClose,
                        )
                        .testTag("intro-close")
                        .semantics {
                            role = Role.Button
                            contentDescription = "Close"
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("✕", fontSize = 20.sp, color = Cocoa.copy(alpha = 0.7f))
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Mascot(dimension = 40.dp, animate = false)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = lesson.title,
                    color = Cocoa,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 24.sp,
                    modifier = Modifier.weight(1f),
                )
                val introSpeakerInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Cream)
                        .clickable(
                            interactionSource = introSpeakerInteraction,
                            indication = null,
                            role = Role.Button,
                            onClickLabel = "Replay lesson",
                            onClick = {
                                audio.speak(lesson.spoken, flush = true)
                            },
                        )
                        .testTag("intro-speaker")
                        .semantics {
                            role = Role.Button
                            contentDescription = "Hear the lesson"
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("🔊", fontSize = 22.sp)
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = lesson.caption,
                color = Cocoa.copy(alpha = 0.86f),
                fontSize = 16.sp,
                textAlign = TextAlign.Center,
                lineHeight = 21.sp,
            )
            Spacer(Modifier.height(10.dp))
            PieceDemo(
                lesson = lesson,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp),
            )
            Spacer(Modifier.height(12.dp))
            BigButton(
                text = "Try it! ▶",
                onClick = onTry,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .testTag("intro-try"),
                containerColor = Grass,
                contentColor = Cocoa,
                fontSize = 22,
            )
        }
    }
}

@Composable
private fun PieceDemo(lesson: PieceLesson, modifier: Modifier = Modifier) {
    val reduced = LocalReducedMotion.current
    val highContrast = LocalHighContrast.current
    val lightSquare = if (highContrast) Color(0xFFFFF6DC) else BoardLight
    val darkSquare = if (highContrast) Color(0xFF3F6B3A) else BoardDark
    val transition = rememberInfiniteTransition(label = "piece-demo")
    val pulseRaw by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(800),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "demo-pulse",
    )
    val pulse = if (reduced) 0.45f else pulseRaw
    Box(modifier) {
        Canvas(Modifier.fillMaxSize()) {
            val side = size.minDimension
            val square = side / 8f
            val top = (size.height - side) / 2f
            val left = (size.width - side) / 2f
            for (rank in 0..7) {
                for (file in 0..7) {
                    val dark = (file + rank) % 2 == 0
                    drawRect(
                        color = if (dark) darkSquare else lightSquare,
                        topLeft = Offset(left + file * square, top + (7 - rank) * square),
                        size = Size(square, square),
                    )
                }
            }
            for (highlight in lesson.highlights) {
                drawCircle(
                    color = Sky.copy(alpha = 0.45f + 0.35f * pulse),
                    radius = square * (0.20f + 0.05f * pulse),
                    center = Offset(
                        left + (highlight.file + 0.5f) * square,
                        top + (7 - highlight.rank + 0.5f) * square,
                    ),
                )
            }
            // Center square marker.
            drawRect(
                color = Sunny.copy(alpha = 0.28f),
                topLeft = Offset(left + 4 * square, top + 3 * square),
                size = Size(square, square),
            )
            val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                textAlign = android.graphics.Paint.Align.CENTER
                textSize = square * 0.82f
                typeface = android.graphics.Typeface.create("serif", android.graphics.Typeface.BOLD)
            }
            val cx = left + 4.5f * square
            val cy = top + (7 - 4 + 0.5f) * square
            val baseline = cy - (paint.fontMetrics.ascent + paint.fontMetrics.descent) / 2f
            val glyph = when (lesson.piece) {
                PieceType.PAWN -> "♟"
                PieceType.KNIGHT -> "♞"
                PieceType.BISHOP -> "♝"
                PieceType.ROOK -> "♜"
                PieceType.QUEEN -> "♛"
                PieceType.KING -> "♚"
            }
            paint.style = android.graphics.Paint.Style.STROKE
            paint.strokeWidth = square * 0.045f
            paint.color = Cocoa.toArgb()
            drawContext.canvas.nativeCanvas.drawText(glyph, cx, baseline, paint)
            paint.style = android.graphics.Paint.Style.FILL
            paint.color = WhitePiece.toArgb()
            drawContext.canvas.nativeCanvas.drawText(glyph, cx, baseline, paint)
        }
    }
}

@Composable
fun PieceIntroDot(lesson: PieceLesson, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(10.dp)
            .clip(CircleShape)
            .background(Berry),
    )
}
