package com.chessie.app.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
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
import com.chessie.app.data.Stickers
import com.chessie.app.puzzles.DailyCelebration
import com.chessie.app.ui.components.BigButton
import com.chessie.app.ui.components.Confetti
import com.chessie.app.ui.components.Mascot
import com.chessie.app.ui.components.StarRow
import com.chessie.app.ui.theme.Cocoa
import com.chessie.app.ui.theme.Cream
import com.chessie.app.ui.theme.Grass
import com.chessie.app.ui.theme.LocalReducedMotion
import com.chessie.app.ui.theme.Sunny
import com.chessie.app.ui.theme.Warm

@Composable
fun CelebrationOverlay(
    stars: Int,
    title: String = "You did it!",
    detail: String? = null,
    praiseText: String,
    spokenPraise: String,
    hasNext: Boolean,
    doneLabel: String = "DONE ▶",
    audio: ChessieAudio,
    fresh: Boolean = true,
    daily: DailyCelebration? = null,
    onReview: () -> Unit,
    onNext: () -> Unit,
) {
    val reduced = LocalReducedMotion.current
    val fontScale = LocalDensity.current.fontScale
    val confetti = remember { Animatable(0f) }
    val starWord = if (stars == 1) "star" else "stars"
    val celebrationLine = "$title You got $stars $starWord! $spokenPraise"

    LaunchedEffect(Unit) {
        if (fresh) {
            if (!reduced) confetti.animateTo(1f, animationSpec = tween(1200, easing = LinearEasing))
        }
    }
    LaunchedEffect(Unit) {
        if (fresh) audio.speak(celebrationLine, flush = true)
    }

    val isHome = !hasNext && doneLabel.startsWith("HOME")
    val primaryDescription = when {
        hasNext -> "Next"
        isHome -> "Home"
        else -> "Done"
    }
    val primaryOnClickLabel = when {
        hasNext -> "Go to next puzzle"
        isHome -> "Go home"
        else -> "Back to puzzles"
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        val maxCardHeight = (maxHeight - 24.dp).coerceAtLeast(200.dp)
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(Cocoa.copy(alpha = 0.45f))
                .pointerInput(Unit) {
                    detectTapGestures { }
                },
        )
        if (fresh && !reduced) {
            Confetti(progress = confetti.value, modifier = Modifier.fillMaxSize())
        }

        Column(
            modifier = Modifier
                .widthIn(max = 340.dp)
                .fillMaxWidth(0.88f)
                .heightIn(max = maxCardHeight)
                .clip(RoundedCornerShape(32.dp))
                .background(Cream)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 20.dp)
                .testTag("celebration"),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Mascot(dimension = if (fontScale >= 1.5f) 64.dp else 88.dp)
            Spacer(Modifier.height(6.dp))
            Text(
                text = title,
                color = Cocoa,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics {
                    heading()
                    liveRegion = LiveRegionMode.Polite
                },
            )
            Spacer(Modifier.height(10.dp))
            StarRow(
                stars = stars,
                dimension = 46.dp,
                gap = 8.dp,
                modifier = Modifier.semantics { contentDescription = "$stars of 3 stars" },
            )
            Spacer(Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = praiseText,
                    color = Cocoa,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.size(8.dp))
                CelebrationSpeaker(onClick = {
                    audio.speak(celebrationLine, flush = true)
                })
            }
            if (!detail.isNullOrBlank()) {
                Text(
                    text = detail,
                    color = Cocoa.copy(alpha = 0.88f),
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp,
                    maxLines = 3,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
            if (daily != null) {
                DailyBlock(
                    daily = daily,
                    audio = audio,
                )
            }
            Spacer(Modifier.height(14.dp))
            BigButton(
                text = "👀 Look at it",
                onClick = onReview,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .testTag("celebration-review"),
                containerColor = Sunny,
                contentColor = Cocoa,
                fontSize = 22,
                description = "Look at it. See how you won.",
                onClickLabel = "Open review",
                borderColor = Cocoa,
            )
            Spacer(Modifier.height(10.dp))
            BigButton(
                text = if (hasNext) "NEXT ▶" else doneLabel,
                onClick = onNext,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp)
                    .testTag("celebration-next"),
                containerColor = Grass,
                contentColor = Cocoa,
                fontSize = 24,
                description = primaryDescription,
                onClickLabel = primaryOnClickLabel,
            )
        }
    }
}

@Composable
private fun DailyBlock(
    daily: DailyCelebration,
    audio: ChessieAudio,
) {
    val sticker = daily.newStickerId?.let { id -> Stickers.all.firstOrNull { it.id == id } }
    Spacer(Modifier.height(10.dp))
    Text(
        text = if (daily.streak >= 2) "🔥 ${daily.streak} days in a row!" else "A new start! Day one.",
        color = Cocoa,
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
    )
    if (sticker != null) {
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Sunny.copy(alpha = 0.45f))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Text(sticker.emoji, fontSize = 32.sp)
            Spacer(Modifier.size(10.dp))
            Column {
                Text("New sticker!", color = Cocoa, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(sticker.name, color = Cocoa, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
    Spacer(Modifier.height(10.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "Tomorrow has a new puzzle!",
            color = Cocoa,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.size(6.dp))
        TomorrowSpeaker(onClick = {
            audio.speak("Tomorrow has a new puzzle!", flush = true)
        })
    }
}

@Composable
private fun CelebrationSpeaker(onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.65f))
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClickLabel = "Replay praise",
                onClick = onClick,
            )
            .testTag("celebration-speaker")
            .semantics {
                role = Role.Button
                contentDescription = "Hear that again"
            },
        contentAlignment = Alignment.Center,
    ) {
        Text("🔊", fontSize = 20.sp)
    }
}

@Composable
private fun TomorrowSpeaker(onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(Warm)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClickLabel = "Hear about tomorrow",
                onClick = onClick,
            )
            .testTag("daily-speaker")
            .semantics {
                role = Role.Button
                contentDescription = "Hear about tomorrow"
            },
        contentAlignment = Alignment.Center,
    ) {
        Text("🔊", fontSize = 20.sp)
    }
}
