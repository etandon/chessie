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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chessie.app.audio.ChessieAudio
import com.chessie.app.audio.SpeechLines
import com.chessie.app.data.ProgressSnapshot
import com.chessie.app.puzzles.Puzzle
import com.chessie.app.puzzles.PuzzleKind
import com.chessie.app.puzzles.PuzzlePack
import com.chessie.app.ui.components.StarRow
import com.chessie.app.ui.theme.Berry
import com.chessie.app.ui.theme.Cocoa
import com.chessie.app.ui.theme.Cream
import com.chessie.app.ui.theme.Sky
import com.chessie.app.ui.theme.Sunny
import com.chessie.app.ui.theme.Warm

@Composable
fun PackScreen(
    pack: PuzzlePack,
    progress: ProgressSnapshot,
    audio: ChessieAudio,
    onBack: () -> Unit,
    onIntro: () -> Unit,
    onPuzzle: (Puzzle) -> Unit,
) {
    val fontScale = LocalDensity.current.fontScale
    Column(Modifier.fillMaxSize().background(Cream)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 72.dp)
                .padding(horizontal = 10.dp),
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
                        role = androidx.compose.ui.semantics.Role.Button,
                        onClickLabel = "Back to map",
                        onClick = onBack,
                    )
                    .testTag("pack-back")
                    .semantics { contentDescription = "Back" },
                contentAlignment = Alignment.Center,
            ) {
                Text("◀", fontSize = 24.sp, color = Cocoa)
            }
            Text(
                text = "${pack.emoji} ${pack.title}",
                color = Cocoa,
                fontSize = if (fontScale >= 1.5f) 12.sp else 24.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            val infoInteraction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(Sunny.copy(alpha = 0.35f))
                    .clickable(
                        interactionSource = infoInteraction,
                        indication = null,
                        role = androidx.compose.ui.semantics.Role.Button,
                        onClickLabel = "How does this piece move?",
                        onClick = onIntro,
                    )
                    .testTag("pack-info")
                    .semantics {
                        role = androidx.compose.ui.semantics.Role.Button
                        contentDescription = "How does this piece move?"
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text("ⓘ", fontSize = 26.sp, color = Cocoa, fontWeight = FontWeight.Bold)
            }
        }

        val sections = buildList {
            val mazes = pack.puzzles.filter { it.kind == PuzzleKind.MAZE }
            val captures = pack.puzzles.filter { it.kind == PuzzleKind.CAPTURE }
            val checks = pack.puzzles.filter { it.kind == PuzzleKind.CHECK }
            val mates = pack.puzzles.filter { it.kind == PuzzleKind.MATE1 }
            val tactics = pack.puzzles.filter { it.kind == PuzzleKind.TACTIC }
            if (mazes.isNotEmpty()) add(PackSection("⭐ MAZES", Sky, mazes))
            if (captures.isNotEmpty()) add(PackSection("🎯 CAPTURES", Berry, captures))
            if (checks.isNotEmpty()) add(PackSection("🛡️ SAFE KING", Sky, checks))
            mates.chunked(10).forEachIndexed { index, group ->
                val first = index * 10 + 1
                val last = first + group.size - 1
                add(PackSection("🎉 MATES $first–$last", Berry, group))
            }
            if (tactics.isNotEmpty()) add(PackSection("🧩 TRICKS", Berry, tactics))
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 0.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            var baseIndex = 0
            for (section in sections) {
                val sectionStart = baseIndex
                item(span = { GridItemSpan(3) }) {
                    SectionBand(section.label, section.accent)
                }
                itemsIndexed(section.puzzles) { index, puzzle ->
                    val globalIndex = sectionStart + index
                    StableTile(
                        index = globalIndex,
                        puzzle = puzzle,
                        stars = progress.completed[puzzle.id] ?: 0,
                        unlocked = isUnlocked(globalIndex, pack, progress),
                        onClick = {
                            if (isUnlocked(globalIndex, pack, progress)) {
                                onPuzzle(puzzle)
                                audio.speak(SpeechLines.puzzleNumber(globalIndex + 1), flush = true)
                            } else {
                                audio.gentleRetry()
                                audio.speak(SpeechLines.FINISH_PREVIOUS, flush = false)
                            }
                        },
                    )
                }
                baseIndex += section.puzzles.size
            }
        }
    }
}

private data class PackSection(
    val label: String,
    val accent: androidx.compose.ui.graphics.Color,
    val puzzles: List<Puzzle>,
)


private fun isUnlocked(index: Int, pack: PuzzlePack, progress: ProgressSnapshot): Boolean =
    index == 0 || (index in pack.puzzles.indices &&
        (progress.completed[pack.puzzles[index - 1].id] ?: 0) >= 1)

@Composable
private fun SectionBand(label: String, accent: androidx.compose.ui.graphics.Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(accent.copy(alpha = 0.18f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = Cocoa,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun StableTile(
    index: Int,
    puzzle: Puzzle,
    stars: Int,
    unlocked: Boolean,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(18.dp)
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
            .heightIn(min = 104.dp)
            .alpha(if (unlocked) 1f else 0.40f)
            .clip(shape)
            .background(if (completed) Warm else Cream)
            .border(if (completed) 3.dp else 1.5.dp, borderColor, shape)
            .testTag("puzzle-card-${puzzle.id}")
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = androidx.compose.ui.semantics.Role.Button,
                onClickLabel = "Open puzzle ${index + 1}",
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) { contentDescription = description }
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (unlocked) {
            Text(
                text = "${index + 1}",
                color = Cocoa,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
            Spacer(Modifier.height(4.dp))
            StarRow(stars = stars, dimension = 14.dp, gap = 2.dp)
        } else {
            Text("🔒", fontSize = 26.sp)
            Spacer(Modifier.height(4.dp))
            Text(
                text = "${index + 1}",
                color = Cocoa.copy(alpha = 0.65f),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
