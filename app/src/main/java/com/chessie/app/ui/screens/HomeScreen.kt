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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import com.chessie.app.data.ProgressSnapshot
import com.chessie.app.puzzles.PuzzlePack
import com.chessie.app.ui.components.BigButton
import com.chessie.app.ui.components.Mascot
import com.chessie.app.ui.theme.Cocoa
import com.chessie.app.ui.theme.Cream
import com.chessie.app.ui.theme.Sunny
import com.chessie.app.ui.theme.Warm

@Composable
fun HomeScreen(
    progress: ProgressSnapshot,
    packs: List<PuzzlePack>,
    nextPackId: String?,
    audio: ChessieAudio,
    onPlay: () -> Unit,
    onWorld: (String) -> Unit,
    onLockedWorld: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
            .padding(horizontal = 18.dp)
            .padding(top = 16.dp, bottom = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            StarPill(stars = progress.stars, onClick = {
                audio.speak("You have ${progress.stars} stars!")
            })
        }

        Spacer(Modifier.height(10.dp))
        Mascot(dimension = 104.dp)
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Chessie",
            color = Cocoa,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(10.dp))
        BigButton(
            text = "PLAY ▶",
            onClick = onPlay,
            modifier = Modifier
                .width(232.dp)
                .height(84.dp)
                .testTag("play-button"),
            fontSize = 30,
        )
        Spacer(Modifier.height(14.dp))

        val checkSolved = packs.firstOrNull { it.id == "check" }
            ?.puzzles?.count { (progress.completed[it.id] ?: 0) > 0 } ?: 0
        val mateLocked = checkSolved < 5
        val rows = packs.chunked(3)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            for ((rowIndex, row) in rows.withIndex()) {
                if (rowIndex == 2) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "THE KING'S STORY",
                            color = Cocoa.copy(alpha = 0.72f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.width(8.dp))
                        Box(
                            Modifier
                                .weight(1f)
                                .height(1.dp)
                                .background(Cocoa.copy(alpha = 0.12f)),
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    for (pack in row) {
                        val completed = pack.puzzles.count { (progress.completed[it.id] ?: 0) > 0 }
                        WorldCard(
                            pack = pack,
                            completed = completed,
                            total = pack.puzzles.size,
                            isNext = pack.id == nextPackId && !(pack.id == "mate1" && mateLocked),
                            isNew = pack.id == "mate1" && completed == 0 && !mateLocked,
                            locked = pack.id == "mate1" && mateLocked,
                            lockProgress = if (pack.id == "mate1") "$checkSolved of 5 escapes" else "",
                            modifier = Modifier.weight(1f),
                            onClick = {
                                if (pack.id == "mate1" && mateLocked) {
                                    onLockedWorld("Escape $checkSolved of 5 checks first!")
                                } else {
                                    onWorld(pack.id)
                                }
                            },
                        )
                    }
                }
            }
        }
        Spacer(Modifier.weight(1f))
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
            .padding(horizontal = 14.dp, vertical = 7.dp)
            .semantics { contentDescription = "You have $stars stars" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("⭐", fontSize = 17.sp)
        Spacer(Modifier.width(5.dp))
        Text(
            text = "$stars",
            color = Cocoa,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun WorldCard(
    pack: PuzzlePack,
    completed: Int,
    total: Int,
    isNext: Boolean,
    isNew: Boolean = false,
    locked: Boolean = false,
    lockProgress: String = "",
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val accent = accentFor(pack.id)
    val description = buildString {
        append(pack.title)
        append(", $completed of $total puzzles")
        if (isNext) append(", next")
        if (isNew) append(", new")
        if (locked) append(", locked, $lockProgress")
    }
    Column(
        modifier = modifier
            .heightIn(min = 108.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(if (isNext) Warm else Color.White.copy(alpha = 0.72f))
            .border(
                width = if (isNext) 3.dp else 1.5.dp,
                color = if (isNext) Sunny else Cocoa.copy(alpha = 0.16f),
                shape = RoundedCornerShape(20.dp),
            )
            .testTag("world-${pack.id}")
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .semantics { contentDescription = description }
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Text(pack.emoji, fontSize = 28.sp)
            if (locked || isNext || isNew) {
                Spacer(Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .background(
                            if (locked) Cocoa.copy(alpha = 0.75f) else Sunny,
                            RoundedCornerShape(8.dp),
                        )
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                ) {
                    Text(
                        text = when {
                            locked -> "🔒"
                            isNext -> "▶"
                            else -> "NEW"
                        },
                        fontSize = if (isNew) 7.sp else 9.sp,
                        color = if (locked) Sunny else Cocoa,
                    )
                }
            }
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = pack.title,
            color = Cocoa,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            lineHeight = 13.sp,
        )
        Spacer(Modifier.height(5.dp))
        if (locked) {
            Text(lockProgress, fontSize = 9.sp, color = Cocoa.copy(alpha = 0.8f), textAlign = TextAlign.Center)
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                for (index in 0 until total.coerceAtMost(12)) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (index < completed) accent else Cocoa.copy(alpha = 0.14f)),
                    )
                }
            }
            if (total > 12) {
                Text("$completed/$total", fontSize = 9.sp, color = Cocoa.copy(alpha = 0.7f))
            }
        }
    }
}

private fun accentFor(packId: String): Color = when (packId) {
    "pawns" -> Color(0xFFFFD166)
    "knights" -> Color(0xFF7BC8F6)
    "bishops" -> Color(0xFFB39DDB)
    "rooks" -> Color(0xFF90C7A0)
    "queens" -> Color(0xFFF7A8C4)
    else -> Color(0xFFF2B880)
}
