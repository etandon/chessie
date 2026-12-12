package com.chessie.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chessie.app.audio.ChessieAudio
import com.chessie.app.data.ProgressSnapshot
import com.chessie.app.puzzles.Puzzle
import com.chessie.app.puzzles.PuzzlePack
import com.chessie.app.ui.components.Mascot
import com.chessie.app.ui.components.StarRow
import com.chessie.app.ui.theme.Cocoa
import com.chessie.app.ui.theme.Cream
import com.chessie.app.ui.theme.Sunny
import com.chessie.app.ui.theme.Warm

@Composable
fun PackScreen(
    pack: PuzzlePack,
    progress: ProgressSnapshot,
    audio: ChessieAudio,
    onBack: () -> Unit,
    onPuzzle: (Puzzle) -> Unit,
) {
    Column(Modifier.fillMaxSize().background(Cream)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
                .padding(horizontal = 12.dp),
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
                        onClick = onBack,
                    )
                    .testTag("pack-back")
                    .semantics { contentDescription = "Back" },
                contentAlignment = Alignment.Center,
            ) {
                Text("◀", fontSize = 24.sp, color = Cocoa)
            }
            Mascot(dimension = 36.dp, animate = false)
            Spacer(Modifier.width(10.dp))
            Text(
                text = "${pack.emoji} ${pack.title}",
                color = Cocoa,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            itemsIndexed(pack.puzzles) { index, puzzle ->
                val stars = progress.completed[puzzle.id] ?: 0
                val unlocked = index == 0 ||
                    (progress.completed[pack.puzzles[index - 1].id] ?: 0) >= 1
                PuzzleTile(
                    index = index,
                    puzzle = puzzle,
                    stars = stars,
                    unlocked = unlocked,
                    onClick = {
                        if (unlocked) {
                            audio.speak("Puzzle ${index + 1}!", flush = true)
                            onPuzzle(puzzle)
                        } else {
                            audio.gentleRetry()
                            audio.speak("Finish the one before!", flush = false)
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun PuzzleTile(
    index: Int,
    puzzle: Puzzle,
    stars: Int,
    unlocked: Boolean,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(20.dp)
    val completed = stars > 0
    val borderColor = when {
        completed -> Sunny
        unlocked -> Cocoa
        else -> Cocoa.copy(alpha = 0.18f)
    }
    val description = buildString {
        append("Puzzle ${index + 1}")
        if (stars > 0) append(", $stars stars") else append(", no stars")
        if (!unlocked) append(", locked")
    }
    Column(
        modifier = Modifier
            .height(116.dp)
            .alpha(if (unlocked) 1f else 0.40f)
            .clip(shape)
            .background(if (completed) Warm else Cream)
            .border(if (completed) 4.dp else 2.dp, borderColor, shape)
            .testTag("puzzle-card-${puzzle.id}")
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .semantics { contentDescription = description }
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (unlocked) {
            Text(
                text = "${index + 1}",
                color = Cocoa,
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            StarRow(stars = stars, dimension = 15.dp, gap = 2.dp)
        } else {
            Text("🔒", fontSize = 30.sp)
            Spacer(Modifier.height(6.dp))
            Text(
                text = "${index + 1}",
                color = Cocoa.copy(alpha = 0.65f),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
