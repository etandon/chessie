package com.chessie.app.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.chessie.app.engine.Color as PieceColor
import com.chessie.app.engine.Move
import com.chessie.app.engine.Piece
import com.chessie.app.engine.PieceType
import com.chessie.app.engine.Square
import com.chessie.app.ui.theme.Berry
import com.chessie.app.ui.theme.BoardDark
import com.chessie.app.ui.theme.BoardLight
import com.chessie.app.ui.theme.Cocoa
import com.chessie.app.ui.theme.Sky
import com.chessie.app.ui.theme.Sunny
import com.chessie.app.ui.theme.WhitePiece

@Composable
fun ChessBoard(
    pieceAt: (Square) -> Piece?,
    selected: Square?,
    destinations: List<Move>,
    lastMove: Pair<Square, Square>?,
    target: Square?,
    hintSource: Square?,
    hintDestination: Square?,
    hintPhase: Int,
    wobbleId: Int,
    onSquareTap: (Square) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val shake = remember { Animatable(0f) }
    LaunchedEffect(wobbleId) {
        if (wobbleId > 0) {
            shake.snapTo(0f)
            shake.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 350
                    0f at 0
                    -6f at 45
                    6f at 110
                    -4f at 180
                    4f at 250
                    0f at 350
                },
            )
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "board-pulse")
    val pulse by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse",
    )

    val destinationSquares = destinations.map { it.to }.toSet()

    Box(
        modifier = modifier.graphicsLayer {
            translationX = shake.value * density.density
        }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val squareSize = size.width / 8f
            fun center(square: Square): Offset = Offset(
                x = (square.file + 0.5f) * squareSize,
                y = (7 - square.rank + 0.5f) * squareSize,
            )

            for (rank in 0..7) {
                for (file in 0..7) {
                    val dark = (file + rank) % 2 == 0
                    drawRect(
                        color = if (dark) BoardDark else BoardLight,
                        topLeft = Offset(file * squareSize, (7 - rank) * squareSize),
                        size = Size(squareSize, squareSize),
                    )
                }
            }

            lastMove?.let { (from, to) ->
                for (square in listOf(from, to)) {
                    drawRect(
                        color = Sunny.copy(alpha = 0.20f),
                        topLeft = Offset(square.file * squareSize, (7 - square.rank) * squareSize),
                        size = Size(squareSize, squareSize),
                    )
                }
            }

            selected?.let { square ->
                val inset = squareSize * 0.04f
                drawRect(
                    color = Sunny,
                    topLeft = Offset(
                        square.file * squareSize + inset,
                        (7 - square.rank) * squareSize + inset,
                    ),
                    size = Size(squareSize - inset * 2, squareSize - inset * 2),
                    style = Stroke(width = squareSize * 0.065f),
                )
            }

            for (move in destinations) {
                val centerPoint = center(move.to)
                if (pieceAt(move.to) != null) {
                    drawCircle(
                        color = Berry.copy(alpha = 0.72f),
                        radius = squareSize * 0.36f,
                        center = centerPoint,
                        style = Stroke(width = squareSize * 0.055f),
                    )
                    val diagonal = squareSize * 0.30f
                    for (corner in listOf(
                        Offset(-diagonal, -diagonal),
                        Offset(diagonal, -diagonal),
                        Offset(-diagonal, diagonal),
                        Offset(diagonal, diagonal),
                    )) {
                        drawCircle(
                            color = Sunny,
                            radius = squareSize * 0.035f,
                            center = centerPoint + corner,
                        )
                    }
                } else {
                    drawCircle(
                        color = Cocoa.copy(alpha = 0.55f),
                        radius = squareSize * 0.15f,
                        center = centerPoint,
                    )
                }
            }

            target?.let { targetSquare ->
                val centerPoint = center(targetSquare)
                drawRect(
                    color = Sunny.copy(alpha = 0.22f),
                    topLeft = Offset(targetSquare.file * squareSize, (7 - targetSquare.rank) * squareSize),
                    size = Size(squareSize, squareSize),
                )
                drawCircle(
                    color = Sky.copy(alpha = 0.35f + 0.35f * pulse),
                    radius = squareSize * (0.40f + 0.04f * pulse),
                    center = centerPoint,
                    style = Stroke(width = squareSize * 0.045f),
                )
                val star = starPath(
                    cx = centerPoint.x,
                    cy = centerPoint.y,
                    outerRadius = squareSize * 0.30f,
                )
                drawPath(star, color = Sunny)
                drawPath(star, color = Cocoa, style = Stroke(width = squareSize * 0.035f))
            }

            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textAlign = Paint.Align.CENTER
                textSize = squareSize * 0.78f
                typeface = Typeface.create("serif", Typeface.BOLD)
            }
            val native = drawContext.canvas.nativeCanvas
            for (rank in 0..7) {
                for (file in 0..7) {
                    val square = Square(file, rank)
                    val piece = pieceAt(square) ?: continue
                    val centerPoint = center(square)
                    val glyph = glyphFor(piece.type)
                    val fill = if (piece.color == PieceColor.WHITE) WhitePiece else Cocoa
                    val outline = if (piece.color == PieceColor.WHITE) Cocoa else WhitePiece
                    val metrics = paint.fontMetrics
                    val baseline = centerPoint.y - (metrics.ascent + metrics.descent) / 2f
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = squareSize * 0.038f
                    paint.color = outline.toArgb()
                    native.drawText(glyph, centerPoint.x, baseline, paint)
                    paint.style = Paint.Style.FILL
                    paint.color = fill.toArgb()
                    native.drawText(glyph, centerPoint.x, baseline, paint)
                }
            }

            if (hintPhase > 0 && hintSource != null) {
                val centerPoint = center(hintSource)
                drawCircle(
                    color = Sky.copy(alpha = 0.45f + 0.35f * pulse),
                    radius = squareSize * (0.42f + 0.05f * pulse),
                    center = centerPoint,
                    style = Stroke(width = squareSize * 0.055f),
                )
            }
            if (hintPhase > 1 && hintDestination != null) {
                val centerPoint = center(hintDestination)
                val occupied = pieceAt(hintDestination) != null
                val hintColor = Sky.copy(alpha = 0.50f + 0.30f * pulse)
                val hintRadius = squareSize * (0.20f + 0.04f * pulse)
                if (occupied) {
                    drawCircle(
                        color = hintColor,
                        radius = squareSize * 0.36f,
                        center = centerPoint,
                        style = Stroke(width = squareSize * 0.06f),
                    )
                } else {
                    drawCircle(color = hintColor, radius = hintRadius, center = centerPoint)
                }
            }
        }

        Column(Modifier.fillMaxSize()) {
            for (row in 0..7) {
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    for (file in 0..7) {
                        val rank = 7 - row
                        val square = Square(file, rank)
                        val piece = pieceAt(square)
                        val description = buildString {
                            append(square.algebraic)
                            if (piece == null) {
                                append(", empty")
                            } else {
                                append(", ")
                                append(if (piece.color == PieceColor.WHITE) "white " else "black ")
                                append(piece.type.name.lowercase())
                            }
                            if (square == selected) append(", selected")
                            if (square in destinationSquares) append(", can move here")
                            if (square == target) append(", star target")
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("square-${square.algebraic}")
                                .semantics { contentDescription = description }
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) { onSquareTap(square) },
                        )
                    }
                }
            }
        }
    }
}

private fun glyphFor(type: PieceType): String = when (type) {
    PieceType.PAWN -> "♟"
    PieceType.KNIGHT -> "♞"
    PieceType.BISHOP -> "♝"
    PieceType.ROOK -> "♜"
    PieceType.QUEEN -> "♛"
    PieceType.KING -> "♚"
}

