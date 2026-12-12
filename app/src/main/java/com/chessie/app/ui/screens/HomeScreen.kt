package com.chessie.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import com.chessie.app.data.ProgressSnapshot
import com.chessie.app.ui.components.BigButton
import com.chessie.app.ui.components.Mascot
import com.chessie.app.ui.theme.Cocoa
import com.chessie.app.ui.theme.Cream
import com.chessie.app.ui.theme.Sunny
import com.chessie.app.ui.theme.Warm

@Composable
fun HomeScreen(
    progress: ProgressSnapshot,
    audio: ChessieAudio,
    onPlay: () -> Unit,
    onLockedWorld: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
            .padding(horizontal = 20.dp)
            .padding(top = 24.dp, bottom = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            StarPill(stars = progress.stars, onClick = {
                audio.speak("You have ${progress.stars} stars!")
            })
        }

        Spacer(Modifier.height(28.dp))
        Mascot(dimension = 144.dp)
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Chessie",
            color = Cocoa,
            fontSize = 34.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(20.dp))
        BigButton(
            text = "PLAY ▶",
            onClick = onPlay,
            modifier = Modifier
                .width(248.dp)
                .height(104.dp)
                .testTag("play-button"),
            fontSize = 34,
        )
        Spacer(Modifier.weight(1f))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            WorldCard(
                title = "Pawn Party",
                emoji = "🐣",
                subtitle = "12 puzzles",
                active = true,
                tag = "world-pawns",
                modifier = Modifier.weight(1f),
                onClick = onPlay,
            )
            WorldCard(
                title = "Jumping Knights",
                emoji = "🐴",
                subtitle = "Coming soon 🔒",
                active = false,
                tag = "world-knights",
                modifier = Modifier.weight(1f),
                onClick = onLockedWorld,
            )
            WorldCard(
                title = "Magic Bishops",
                emoji = "🎩",
                subtitle = "Coming soon 🔒",
                active = false,
                tag = "world-bishops",
                modifier = Modifier.weight(1f),
                onClick = onLockedWorld,
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun StarPill(stars: Int, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .testTag("star-count")
            .clip(RoundedCornerShape(22.dp))
            .background(Sunny)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp)
            .semantics { contentDescription = "You have $stars stars" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("⭐", fontSize = 17.sp)
        Spacer(Modifier.width(5.dp))
        Text(
            text = "$stars",
            color = Cocoa,
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun WorldCard(
    title: String,
    emoji: String,
    subtitle: String,
    active: Boolean,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val borderColor = if (active) Sunny else Cocoa.copy(alpha = 0.14f)
    val container = if (active) Warm else Color.White.copy(alpha = 0.55f)
    val description = if (active) "$title, $subtitle" else "$title, locked, coming soon"
    Column(
        modifier = modifier
            .height(136.dp)
            .alpha(if (active) 1f else 0.52f)
            .clip(RoundedCornerShape(20.dp))
            .background(container)
            .border(2.dp, borderColor, RoundedCornerShape(20.dp))
            .testTag(tag)
            .semantics { contentDescription = description }
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(emoji, fontSize = 30.sp)
        Spacer(Modifier.height(6.dp))
        Text(
            text = title,
            color = Cocoa,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            lineHeight = 14.sp,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = subtitle,
            color = Cocoa.copy(alpha = 0.78f),
            fontSize = 10.sp,
            textAlign = TextAlign.Center,
            maxLines = 2,
            lineHeight = 12.sp,
        )
    }
}
