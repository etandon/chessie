package com.chessie.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.chessie.app.ui.theme.Cocoa
import com.chessie.app.ui.theme.Sunny
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun starPath(cx: Float, cy: Float, outerRadius: Float, points: Int = 5): Path {
    val innerRadius = outerRadius * 0.45f
    val path = Path()
    for (i in 0 until points * 2) {
        val radius = if (i % 2 == 0) outerRadius else innerRadius
        val angle = -PI / 2 + i * PI / points
        val x = cx + (radius * cos(angle)).toFloat()
        val y = cy + (radius * sin(angle)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

@Composable
fun StarIcon(
    filled: Boolean,
    dimension: Dp = 24.dp,
    modifier: Modifier = Modifier,
    fillColor: Color = Sunny,
    outlineColor: Color = Cocoa,
) {
    Canvas(modifier.size(dimension)) {
        val radius = size.minDimension * 0.46f
        val path = starPath(size.width / 2f, size.height / 2f, radius)
        if (filled) {
            drawPath(path, fillColor)
            drawPath(path, outlineColor, style = Stroke(width = dimension.toPx() * 0.07f))
        } else {
            drawPath(
                path,
                outlineColor.copy(alpha = 0.16f),
                style = Stroke(width = dimension.toPx() * 0.07f),
            )
        }
    }
}

@Composable
fun StarRow(
    stars: Int,
    modifier: Modifier = Modifier,
    dimension: Dp = 24.dp,
    gap: Dp = 4.dp,
) {
    Row(modifier) {
        for (index in 0 until 3) {
            StarIcon(
                filled = index < stars,
                dimension = dimension,
                modifier = Modifier.size(dimension),
            )
            if (index < 2) {
                Spacer(Modifier.size(gap))
            }
        }
    }
}

/**
 * Tiny confetti field. [progress] runs from 0 to 1 once.
 */
@Composable
fun Confetti(progress: Float, modifier: Modifier = Modifier) {
    val pieces = androidx.compose.runtime.remember {
        val random = java.util.Random(20261212L)
        val colors = listOf(Sunny, com.chessie.app.ui.theme.Grass, com.chessie.app.ui.theme.Sky, com.chessie.app.ui.theme.Berry)
        List(26) {
            ConfettiPiece(
                x = random.nextFloat(),
                delay = random.nextFloat() * 0.35f,
                speed = 0.75f + random.nextFloat() * 0.5f,
                size = 7f + random.nextFloat() * 9f,
                spin = (random.nextFloat() - 0.5f) * 720f,
                phase = random.nextFloat() * 6.28f,
                color = colors[random.nextInt(colors.size)],
            )
        }
    }
    Canvas(modifier) {
        for (piece in pieces) {
            val t = ((progress - piece.delay) / (1f - piece.delay)).coerceIn(0f, 1f)
            if (t <= 0f) continue
            val x = piece.x * size.width + sin(t * 7f + piece.phase) * size.width * 0.025f
            val y = -30f + t * (size.height + 60f) * piece.speed
            val w = piece.size
            val h = piece.size * 0.55f
            rotate(piece.spin * t, Offset(x, y)) {
                drawRect(
                    color = piece.color,
                    topLeft = Offset(x - w / 2f, y - h / 2f),
                    size = androidx.compose.ui.geometry.Size(w, h),
                )
            }
        }
    }
}

private data class ConfettiPiece(
    val x: Float,
    val delay: Float,
    val speed: Float,
    val size: Float,
    val spin: Float,
    val phase: Float,
    val color: Color,
)
