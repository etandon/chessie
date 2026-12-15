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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chessie.app.data.ProgressSnapshot
import com.chessie.app.data.Sticker
import com.chessie.app.data.Stickers
import com.chessie.app.puzzles.Puzzle
import com.chessie.app.puzzles.PuzzlePack
import com.chessie.app.ui.components.BigButton
import com.chessie.app.ui.components.StarIcon
import com.chessie.app.ui.theme.Cocoa
import com.chessie.app.ui.theme.Cream
import com.chessie.app.ui.theme.Grass
import com.chessie.app.ui.theme.Sunny
import com.chessie.app.ui.theme.Warm
import java.time.LocalDate

@Composable
fun DailyScreen(
    progress: ProgressSnapshot,
    today: LocalDate,
    pack: PuzzlePack?,
    puzzle: Puzzle?,
    onPlay: () -> Unit,
    onStickers: () -> Unit,
    onBack: () -> Unit,
) {
    val fontScale = LocalDensity.current.fontScale
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val back = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier.size(52.dp).clip(CircleShape)
                    .clickable(
                        interactionSource = back,
                        indication = null,
                        role = Role.Button,
                        onClickLabel = "Back to home",
                        onClick = onBack,
                    )
                    .testTag("daily-back").semantics {
                        role = Role.Button
                        contentDescription = "Back"
                    },
                contentAlignment = Alignment.Center,
            ) { Text("◀", fontSize = 22.sp, color = Cocoa) }
            Text(
                "Daily Puzzle",
                color = Cocoa,
                fontSize = if (fontScale >= 1.5f) 14.sp else 24.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
            Spacer(Modifier.weight(1f))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .background(Sunny.copy(alpha = 0.28f))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("streak-count")
                    .semantics { contentDescription = "${progress.streak} day streak" },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("🔥", fontSize = 15.sp)
                Spacer(Modifier.width(4.dp))
                Text("${progress.streak}", color = Cocoa, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = if (progress.streak >= 2) "🔥 ${progress.streak} days in a row!" else "A new start! Day one.",
                color = Cocoa,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
            )
            if (progress.lastDaily == today.toString()) {
                Text(
                    text = "✓ Done today",
                    color = Cocoa,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Sunny.copy(alpha = 0.45f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("daily-done"),
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (i in 6 downTo 0) {
                val date = today.minusDays(i.toLong())
                val done = date.toString() in progress.dailyDates
                val isToday = i == 0
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (done) Sunny.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.55f))
                        .border(
                            width = if (isToday) 2.dp else 1.dp,
                            color = if (isToday) Cocoa.copy(alpha = 0.55f) else Cocoa.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(12.dp),
                        )
                        .semantics { contentDescription = "Day ${6 - i + 1}, ${if (done) "done" else "not yet"}" },
                    contentAlignment = Alignment.Center,
                ) {
                    if (done) StarIcon(filled = true, dimension = 18.dp)
                    else Text("·", fontSize = 20.sp, color = Cocoa.copy(alpha = 0.3f))
                }
            }
        }
        Spacer(Modifier.height(18.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(Warm)
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = if (progress.lastDaily == today.toString()) "Today's puzzle — done!" else "Today's puzzle",
                color = Cocoa,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(6.dp))
            Text(pack?.emoji ?: "♟️", fontSize = 42.sp)
            Text(
                text = puzzle?.instruction ?: "No puzzle today",
                color = Cocoa,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                lineHeight = 21.sp,
            )
            Spacer(Modifier.height(14.dp))
            BigButton(
                text = if (progress.lastDaily == today.toString()) "PLAY AGAIN ▶" else "PLAY TODAY ▶",
                onClick = onPlay,
                modifier = Modifier.fillMaxWidth().height(64.dp).testTag("daily-play"),
                containerColor = Grass,
                contentColor = Cocoa,
                fontSize = 22,
            )
        }

        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Stickers", color = Cocoa, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            val stickerInteraction = remember { MutableInteractionSource() }
            Row(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Sunny.copy(alpha = 0.25f))
                    .clickable(
                        interactionSource = stickerInteraction,
                        indication = null,
                        role = Role.Button,
                        onClickLabel = "Open sticker book",
                        onClick = onStickers,
                    )
                    .padding(horizontal = 12.dp, vertical = 7.dp)
                    .testTag("sticker-button")
                    .semantics {
                        role = Role.Button
                        contentDescription = "Open sticker book"
                    },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("📖", fontSize = 16.sp)
                Spacer(Modifier.width(4.dp))
                Text("${progress.stickers.size}/12", color = Cocoa, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val recent = Stickers.all.filter { it.id in progress.stickers }.takeLast(5)
                .ifEmpty { Stickers.all.take(3) }
            for (sticker in recent) {
                val unlocked = sticker.id in progress.stickers
                val stickerTap = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (unlocked) Sunny.copy(alpha = 0.4f) else Color.White.copy(alpha = 0.5f))
                        .clickable(
                            interactionSource = stickerTap,
                            indication = null,
                            role = androidx.compose.ui.semantics.Role.Button,
                            onClickLabel = "Open sticker book",
                            onClick = onStickers,
                        )
                        .semantics {
                            contentDescription = if (unlocked) "Sticker: ${sticker.name}" else "Locked sticker"
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(if (unlocked) sticker.emoji else "🔒", fontSize = 22.sp)
                }
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
fun StickerBookScreen(
    progress: ProgressSnapshot,
    onBack: () -> Unit,
) {
    val fontScale = LocalDensity.current.fontScale
    Column(
        modifier = Modifier.fillMaxSize().background(Cream).padding(horizontal = 16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val back = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier.size(52.dp).clip(CircleShape)
                    .clickable(
                        interactionSource = back,
                        indication = null,
                        role = Role.Button,
                        onClickLabel = "Back",
                        onClick = onBack,
                    )
                    .testTag("stickers-back").semantics {
                        role = Role.Button
                        contentDescription = "Back"
                    },
                contentAlignment = Alignment.Center,
            ) { Text("◀", fontSize = 22.sp, color = Cocoa) }
            Text(
                "Sticker Book",
                color = Cocoa,
                fontSize = if (fontScale >= 1.5f) 14.sp else 24.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
            Spacer(Modifier.weight(1f))
            Text("${progress.stickers.size}/12", color = Cocoa, fontSize = 14.sp)
        }
        androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
            columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(3),
            modifier = Modifier.fillMaxWidth().weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 18.dp),
        ) {
            items(Stickers.all.size) { index ->
                val sticker = Stickers.all[index]
                val unlocked = sticker.id in progress.stickers
                StickerCard(sticker, unlocked)
            }
        }
    }
}

@Composable
private fun StickerCard(sticker: Sticker, unlocked: Boolean) {
    Column(
        modifier = Modifier
            .height(124.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (unlocked) Warm else Color.White.copy(alpha = 0.5f))
            .border(
                width = 1.5.dp,
                color = if (unlocked) Sunny else Cocoa.copy(alpha = 0.12f),
                shape = RoundedCornerShape(18.dp),
            )
            .padding(6.dp)
            .testTag("sticker-${sticker.id}")
            .semantics {
                contentDescription = if (unlocked) sticker.name else "Locked sticker, ${sticker.how}"
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(if (unlocked) sticker.emoji else "🔒", fontSize = 30.sp)
        Text(
            text = if (unlocked) sticker.name else "???",
            color = Cocoa,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            lineHeight = 14.sp,
        )
    }
}
