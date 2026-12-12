package com.chessie.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.CircleShape
import com.chessie.app.ui.theme.Cocoa
import com.chessie.app.ui.theme.LocalReducedMotion
import com.chessie.app.ui.theme.Warm

@Composable
fun Mascot(
    dimension: Dp = 140.dp,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
) {
    val reduced = LocalReducedMotion.current
    val transition = rememberInfiniteTransition(label = "mascot")
    val bob by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "bob",
    )
    val density = LocalDensity.current
    val amplitude = if (animate && !reduced) with(density) { dimension.toPx() * 0.03f } else 0f
    Box(
        modifier = modifier
            .size(dimension)
            .graphicsLayer { translationY = (bob - 0.5f) * 2f * amplitude }
            .clip(CircleShape)
            .background(Warm),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "🦊",
            fontSize = (dimension.value * 0.56f).sp,
            color = Cocoa,
        )
    }
}
