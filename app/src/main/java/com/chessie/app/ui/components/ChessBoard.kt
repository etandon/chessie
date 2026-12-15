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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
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
import com.chessie.app.ui.theme.Cream
import com.chessie.app.ui.theme.LocalHighContrast
import com.chessie.app.ui.theme.LocalReducedMotion
import com.chessie.app.ui.theme.Sky
import com.chessie.app.ui.theme.Sunny
import com.chessie.app.ui.theme.WhitePiece

@Composable
fun ChessBoard(
    pieceAt: (Square) -> Piece?,
    selected: Square?,
    destinations: List<Move>,
    ghostSquares: Set<Square> = emptySet(),
    checkSquare: Square? = null,
    attackFrom: Square? = null,
    lastMove: Pair<Square, Square>?,
    target: Square?,
    hintSource: Square?,
    hintDestination: Square?,
    hintPhase: Int,
    wobbleId: Int,
    solutionArrows: List<Pair<Square, Square>> = emptyList(),
    solutionProgress: Float = 1f,
    missSquare: Square? = null,
    reviewMode: Boolean = false,
    reviewSource: Square? = null,
    escapeCrosses: List<Square> = emptyList(),
    onSquareTap: (Square) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val reduced = LocalReducedMotion.current
    val highContrast = LocalHighContrast.current
    val lightSquare = if (highContrast) androidx.compose.ui.graphics.Color(0xFFFFF6DC) else BoardLight
    val darkSquare = if (highContrast) androidx.compose.ui.graphics.Color(0xFF3F6B3A) else BoardDark
    val shake = remember { Animatable(0f) }
    LaunchedEffect(wobbleId) {
        if (wobbleId > 0 && !reduced) {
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
    val pulseRaw by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse",
    )

    val pulse = when {
        reviewMode -> 0f
        reduced -> 0.45f
        else -> pulseRaw
    }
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
                        color = if (dark) darkSquare else lightSquare,
                        topLeft = Offset(file * squareSize, (7 - rank) * squareSize),
                        size = Size(squareSize, squareSize),
                    )
                }
            }

            lastMove?.let { (from, to) ->
                if (reviewMode) {
                    for (square in listOf(from, to)) {
                        drawRect(
                            color = Sunny.copy(alpha = 0.40f),
                            topLeft = Offset(square.file * squareSize, (7 - square.rank) * squareSize),
                            size = Size(squareSize, squareSize),
                        )
                        val haloInset = squareSize * 0.035f
                        drawRect(
                            color = Cream.copy(alpha = 0.95f),
                            topLeft = Offset(
                                square.file * squareSize + haloInset,
                                (7 - square.rank) * squareSize + haloInset,
                            ),
                            size = Size(squareSize - haloInset * 2, squareSize - haloInset * 2),
                            style = Stroke(width = squareSize * 0.075f),
                        )
                        val cocoaInset = squareSize * 0.07f
                        drawRect(
                            color = Cocoa,
                            topLeft = Offset(
                                square.file * squareSize + cocoaInset,
                                (7 - square.rank) * squareSize + cocoaInset,
                            ),
                            size = Size(squareSize - cocoaInset * 2, squareSize - cocoaInset * 2),
                            style = Stroke(width = squareSize * 0.04f),
                        )
                    }
                } else {
                    val moveFill = if (highContrast) 0.46f else 0.34f
                    for (square in listOf(from, to)) {
                        drawRect(
                            color = Sunny.copy(alpha = moveFill),
                            topLeft = Offset(square.file * squareSize, (7 - square.rank) * squareSize),
                            size = Size(squareSize, squareSize),
                        )
                        val inset = squareSize * 0.035f
                        drawRect(
                            color = Cocoa.copy(alpha = 0.60f),
                            topLeft = Offset(
                                square.file * squareSize + inset,
                                (7 - square.rank) * squareSize + inset,
                            ),
                            size = Size(squareSize - inset * 2, squareSize - inset * 2),
                            style = Stroke(width = squareSize * 0.035f),
                        )
                    }
                }
            }

            reviewSource?.let { square ->
                val inset = squareSize * 0.04f
                drawRect(
                    color = Cream.copy(alpha = 0.95f),
                    topLeft = Offset(
                        square.file * squareSize + inset,
                        (7 - square.rank) * squareSize + inset,
                    ),
                    size = Size(squareSize - inset * 2, squareSize - inset * 2),
                    style = Stroke(width = squareSize * 0.085f),
                )
                val inner = squareSize * 0.075f
                drawRect(
                    color = Cocoa,
                    topLeft = Offset(
                        square.file * squareSize + inner,
                        (7 - square.rank) * squareSize + inner,
                    ),
                    size = Size(squareSize - inner * 2, squareSize - inner * 2),
                    style = Stroke(width = squareSize * 0.05f),
                )
            }

            if (!reviewMode) {
                missSquare?.let { square ->
                    val inset = squareSize * 0.03f
                    drawRect(
                        color = com.chessie.app.ui.theme.Berry,
                        topLeft = Offset(
                            square.file * squareSize + inset,
                            (7 - square.rank) * squareSize + inset,
                        ),
                        size = Size(squareSize - inset * 2, squareSize - inset * 2),
                        style = Stroke(width = squareSize * 0.065f),
                    )
                }
            }

            selected?.let { square ->
                val outerInset = squareSize * 0.015f
                drawRect(
                    color = Cocoa,
                    topLeft = Offset(
                        square.file * squareSize + outerInset,
                        (7 - square.rank) * squareSize + outerInset,
                    ),
                    size = Size(squareSize - outerInset * 2, squareSize - outerInset * 2),
                    style = Stroke(width = squareSize * 0.075f),
                )
                val inset = squareSize * 0.045f
                drawRect(
                    color = Sunny,
                    topLeft = Offset(
                        square.file * squareSize + inset,
                        (7 - square.rank) * squareSize + inset,
                    ),
                    size = Size(squareSize - inset * 2, squareSize - inset * 2),
                    style = Stroke(width = squareSize * 0.045f),
                )
            }

            for (move in destinations) {
                val centerPoint = center(move.to)
                if (pieceAt(move.to) != null) {
                    drawCircle(
                        color = Cocoa,
                        radius = squareSize * 0.39f,
                        center = centerPoint,
                        style = Stroke(width = squareSize * 0.085f),
                    )
                    drawCircle(
                        color = Berry,
                        radius = squareSize * 0.34f,
                        center = centerPoint,
                        style = Stroke(width = squareSize * 0.05f),
                    )
                } else {
                    drawCircle(
                        color = Cocoa.copy(alpha = 0.92f),
                        radius = squareSize * 0.16f,
                        center = centerPoint,
                    )
                }
            }

            if (attackFrom != null && checkSquare != null) {
                drawLine(
                    color = Cocoa.copy(alpha = 0.60f),
                    start = center(attackFrom),
                    end = center(checkSquare),
                    strokeWidth = squareSize * 0.045f,
                    pathEffect = PathEffect.dashPathEffect(
                        floatArrayOf(squareSize * 0.12f, squareSize * 0.08f),
                    ),
                )
            }

            checkSquare?.let { kingSquare ->
                val centerPoint = center(kingSquare)
                drawRect(
                    color = Sunny.copy(alpha = 0.22f),
                    topLeft = Offset(kingSquare.file * squareSize, (7 - kingSquare.rank) * squareSize),
                    size = Size(squareSize, squareSize),
                )
                drawCircle(
                    color = Sky.copy(alpha = 0.70f),
                    radius = squareSize * (0.42f + 0.03f * pulse),
                    center = centerPoint,
                    style = Stroke(width = squareSize * 0.05f),
                )
                drawRect(
                    color = Cocoa.copy(alpha = 0.55f),
                    topLeft = Offset(
                        kingSquare.file * squareSize + squareSize * 0.05f,
                        (7 - kingSquare.rank) * squareSize + squareSize * 0.05f,
                    ),
                    size = Size(squareSize * 0.90f, squareSize * 0.90f),
                    style = Stroke(width = squareSize * 0.035f),
                )
            }

            target?.let { targetSquare ->
                val centerPoint = center(targetSquare)
                drawRect(
                    color = Sunny.copy(alpha = 0.22f),
                    topLeft = Offset(targetSquare.file * squareSize, (7 - targetSquare.rank) * squareSize),
                    size = Size(squareSize, squareSize),
                )
                drawCircle(
                    color = Cocoa.copy(alpha = 0.55f),
                    radius = squareSize * (0.43f + 0.04f * pulse),
                    center = centerPoint,
                    style = Stroke(width = squareSize * 0.07f),
                )
                drawCircle(
                    color = Sky.copy(alpha = 0.65f + 0.25f * pulse),
                    radius = squareSize * (0.40f + 0.04f * pulse),
                    center = centerPoint,
                    style = Stroke(width = squareSize * 0.04f),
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
                    val isGhost = square in ghostSquares
                    val fill = if (piece.color == PieceColor.WHITE) WhitePiece else Cocoa
                    val outline = if (piece.color == PieceColor.WHITE) Cocoa else WhitePiece
                    val metrics = paint.fontMetrics
                    val baseline = centerPoint.y - (metrics.ascent + metrics.descent) / 2f
                    paint.alpha = if (isGhost) 90 else 255
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = squareSize * 0.038f
                    paint.color = outline.toArgb()
                    native.drawText(glyph, centerPoint.x, baseline, paint)
                    paint.style = Paint.Style.FILL
                    paint.color = fill.toArgb()
                    native.drawText(glyph, centerPoint.x, baseline, paint)
                    paint.alpha = 255
                    if (isGhost) {
                        drawCircle(
                            color = Sunny.copy(alpha = 0.9f),
                            radius = squareSize * 0.38f,
                            center = centerPoint,
                            style = Stroke(width = squareSize * 0.06f),
                        )
                    }
                }
            }

            if (solutionArrows.isNotEmpty()) {
                val perArrow = 1f / solutionArrows.size
                for ((index, arrow) in solutionArrows.withIndex()) {
                    val progress = ((solutionProgress - index * perArrow) / perArrow).coerceIn(0f, 1f)
                    if (progress <= 0f) continue
                    val start = center(arrow.first)
                    val destination = center(arrow.second)
                    val dx = destination.x - start.x
                    val dy = destination.y - start.y
                    val fullLength = kotlin.math.sqrt(dx * dx + dy * dy)
                    if (fullLength < 1f) continue
                    val ux = dx / fullLength
                    val uy = dy / fullLength
                    val arrowLength = (fullLength - squareSize * 0.22f).coerceAtLeast(squareSize * 0.25f)
                    val tip = Offset(start.x + ux * arrowLength * progress, start.y + uy * arrowLength * progress)
                    drawLine(
                        color = Cream.copy(alpha = 0.95f),
                        start = start,
                        end = tip,
                        strokeWidth = squareSize * 0.13f,
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = Cocoa,
                        start = start,
                        end = tip,
                        strokeWidth = squareSize * 0.075f,
                        cap = StrokeCap.Round,
                    )
                    val headLength = squareSize * 0.24f
                    val headWidth = squareSize * 0.19f
                    val base = Offset(tip.x - ux * headLength, tip.y - uy * headLength)
                    val headPath = Path().apply {
                        moveTo(tip.x, tip.y)
                        lineTo(base.x - uy * headWidth, base.y + ux * headWidth)
                        lineTo(base.x + uy * headWidth, base.y - ux * headWidth)
                        close()
                    }
                    drawPath(headPath, color = Cocoa)
                    drawPath(headPath, color = Cream.copy(alpha = 0.85f), style = Stroke(width = squareSize * 0.035f))
                }
            }

            for (square in escapeCrosses) {
                val centerPoint = center(square)
                val occupied = pieceAt(square) != null
                val crossCenter = if (occupied) {
                    Offset(centerPoint.x + squareSize * 0.27f, centerPoint.y - squareSize * 0.27f)
                } else {
                    centerPoint
                }
                val arm = squareSize * if (occupied) 0.12f else 0.16f
                val startA = Offset(crossCenter.x - arm, crossCenter.y - arm)
                val endA = Offset(crossCenter.x + arm, crossCenter.y + arm)
                val startB = Offset(crossCenter.x - arm, crossCenter.y + arm)
                val endB = Offset(crossCenter.x + arm, crossCenter.y - arm)
                drawLine(Cream.copy(alpha = 0.95f), startA, endA, strokeWidth = squareSize * 0.085f, cap = StrokeCap.Round)
                drawLine(Cream.copy(alpha = 0.95f), startB, endB, strokeWidth = squareSize * 0.085f, cap = StrokeCap.Round)
                drawLine(Cocoa, startA, endA, strokeWidth = squareSize * 0.05f, cap = StrokeCap.Round)
                drawLine(Cocoa, startB, endB, strokeWidth = squareSize * 0.05f, cap = StrokeCap.Round)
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

        if (!reviewMode) {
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
                            if (square in ghostSquares) append(", already captured")
                            if (square in destinationSquares) append(", can move here")
                            if (square == target) append(", star target")
                            if (square == checkSquare) append(", in check")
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
}

private fun glyphFor(type: PieceType): String = when (type) {
    PieceType.PAWN -> "♟"
    PieceType.KNIGHT -> "♞"
    PieceType.BISHOP -> "♝"
    PieceType.ROOK -> "♜"
    PieceType.QUEEN -> "♛"
    PieceType.KING -> "♚"
}

