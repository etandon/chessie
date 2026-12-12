package com.chessie.app.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chessie.app.audio.ChessieAudio
import com.chessie.app.ui.components.BigButton
import com.chessie.app.ui.components.Confetti
import com.chessie.app.ui.components.Mascot
import com.chessie.app.ui.components.StarRow
import com.chessie.app.ui.theme.Cocoa
import com.chessie.app.ui.theme.Cream
import com.chessie.app.ui.theme.Grass
import com.chessie.app.ui.theme.LocalReducedMotion

@Composable
fun CelebrationOverlay(
    stars: Int,
    title: String = "You did it!",
    detail: String? = null,
    praiseText: String,
    spokenPraise: String,
    hasNext: Boolean,
    doneLabel: String = "Pawn Party ▶",
    audio: ChessieAudio,
    onNext: () -> Unit,
) {
    val reduced = LocalReducedMotion.current
    val confetti = remember { Animatable(0f) }
    var nextReady by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!reduced) confetti.animateTo(1f, animationSpec = tween(1200, easing = LinearEasing))
        kotlinx.coroutines.delay(600)
        nextReady = true
    }
    LaunchedEffect(Unit) {
        val starWord = if (stars == 1) "star" else "stars"
        audio.speak("You did it! $stars $starWord! $spokenPraise", flush = true)
    }

    val scrimInteraction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Cocoa.copy(alpha = 0.45f))
            .clickable(interactionSource = scrimInteraction, indication = null) { },
        contentAlignment = Alignment.Center,
    ) {
        Confetti(progress = confetti.value, modifier = Modifier.fillMaxSize())

        Column(
            modifier = Modifier
                .widthIn(max = 340.dp)
                .fillMaxWidth(0.88f)
                .clip(RoundedCornerShape(32.dp))
                .background(Cream)
                .padding(horizontal = 22.dp, vertical = 22.dp)
                .testTag("celebration"),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Mascot(dimension = 112.dp)
            Spacer(Modifier.height(6.dp))
            Text(
                text = title,
                color = Cocoa,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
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
                    audio.speak(spokenPraise, flush = true)
                })
            }
            if (!detail.isNullOrBlank()) {
                Text(
                    text = detail,
                    color = Cocoa.copy(alpha = 0.76f),
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 17.sp,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
            }
            Spacer(Modifier.height(18.dp))
            BigButton(
                text = if (hasNext) "Next ▶" else doneLabel,
                onClick = onNext,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp)
                    .testTag("celebration-next"),
                containerColor = Grass,
                contentColor = Cocoa,
                fontSize = 24,
                enabled = nextReady,
            )
        }
    }
}

@Composable
private fun CelebrationSpeaker(onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.65f))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .testTag("celebration-speaker")
            .semantics { contentDescription = "Hear the praise" },
        contentAlignment = Alignment.Center,
    ) {
        Text("🔊", fontSize = 20.sp)
    }
}
