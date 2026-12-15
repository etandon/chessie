package com.chessie.app.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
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
import com.chessie.app.audio.ChessieAudio
import com.chessie.app.audio.SpeechLines
import com.chessie.app.data.ProgressSnapshot
import com.chessie.app.puzzles.ParentGate
import com.chessie.app.puzzles.PuzzlePack
import com.chessie.app.ui.components.BigButton
import com.chessie.app.ui.components.StarIcon
import com.chessie.app.ui.theme.Cocoa
import com.chessie.app.ui.theme.Cream
import com.chessie.app.ui.theme.Grass
import com.chessie.app.ui.theme.Sunny
import com.chessie.app.ui.theme.Warm
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    progress: ProgressSnapshot,
    packs: List<PuzzlePack>,
    nextPackId: String?,
    audio: ChessieAudio,
    onPlay: () -> Unit,
    onWorld: (String) -> Unit,
    onLockedWorld: (String) -> Unit,
    onSettings: () -> Unit,
    onDaily: () -> Unit,
    onStickers: () -> Unit,
    mapScroll: ScrollState = rememberScrollState(),
) {
    var showGate by remember { mutableStateOf(false) }
    val fontScale = LocalDensity.current.fontScale
    val checkSolved = packs.firstOrNull { it.id == "check" }
        ?.puzzles?.count { (progress.completed[it.id] ?: 0) > 0 } ?: 0
    val mateLocked = checkSolved < 5

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
            .padding(horizontal = 14.dp)
            .padding(top = 8.dp, bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val adultInteraction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(
                        interactionSource = adultInteraction,
                        indication = null,
                        role = Role.Button,
                        onClickLabel = "Open parent gate",
                    ) { showGate = true }
                    .testTag("parent-link")
                    .semantics {
                        role = Role.Button
                        contentDescription = "For grown-ups. Open settings."
                    }
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "For grown-ups",
                    color = Cocoa.copy(alpha = 0.80f),
                    fontSize = 12.sp,
                )
            }
            Spacer(Modifier.width(2.dp))
            val settingsInteraction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = settingsInteraction,
                        indication = null,
                        role = Role.Button,
                        onClickLabel = "Open parent gate",
                    ) { showGate = true }
                    .testTag("settings-button")
                    .semantics {
                        role = Role.Button
                        contentDescription = "Settings for grown-ups"
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text("⚙️", fontSize = 20.sp)
            }
            Spacer(Modifier.weight(1f))
            StarPill(stars = progress.stars, onClick = {
                audio.speak(SpeechLines.starCount(progress.stars), flush = true)
            })
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("🦊", fontSize = 26.sp)
            Spacer(Modifier.width(6.dp))
            Text(
                text = "Chessie's Adventure",
                color = Cocoa,
                fontSize = if (fontScale >= 1.5f) 14.sp else 22.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }

        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val dailyInteraction = remember { MutableInteractionSource() }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Warm)
                    .clickable(
                        interactionSource = dailyInteraction,
                        indication = null,
                        role = Role.Button,
                        onClickLabel = "Open daily puzzle",
                        onClick = onDaily,
                    )
                    .testTag("daily-button")
                    .semantics {
                        role = Role.Button
                        contentDescription = "Daily puzzle"
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text("☀️", fontSize = 17.sp)
                Spacer(Modifier.width(5.dp))
                Text("Daily Puzzle", color = Cocoa, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            Row(
                modifier = Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Sunny.copy(alpha = 0.3f))
                    .padding(horizontal = 10.dp)
                    .testTag("streak-count")
                    .semantics { contentDescription = "${progress.streak} day streak" },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("🔥", fontSize = 15.sp)
                Text("${progress.streak}", color = Cocoa, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
            val stickerInteraction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Sunny.copy(alpha = 0.3f))
                    .clickable(
                        interactionSource = stickerInteraction,
                        indication = null,
                        role = Role.Button,
                        onClickLabel = "Open sticker book",
                        onClick = onStickers,
                    )
                    .testTag("sticker-button")
                    .semantics {
                        role = Role.Button
                        contentDescription = "Sticker book"
                    },
                contentAlignment = Alignment.Center,
            ) { Text("📖", fontSize = 19.sp) }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            val islandHeight = when {
                fontScale >= 1.5f -> 112.dp
                fontScale >= 1.3f -> 108.dp
                else -> 96.dp
            }
            val rowUnit = islandHeight + 6.dp
            val rows = (packs.size + 1) / 2
            val contentHeight = maxOf(maxHeight, rowUnit * rows)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(mapScroll),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(contentHeight),
                ) {
                    MapPath(
                        islandCount = packs.size,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        for (row in 0 until rows) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                for (col in 0 until 2) {
                                    val index = row * 2 + col
                                    val pack = packs.getOrNull(index)
                                    if (pack != null) {
                                        val solved = pack.puzzles.count { (progress.completed[it.id] ?: 0) > 0 }
                                        val locked = pack.id == "mate1" && mateLocked
                                        IslandNode(
                                            pack = pack,
                                            number = index + 1,
                                            solved = solved,
                                            total = pack.puzzles.size,
                                            isNext = pack.id == nextPackId && !locked,
                                            isNew = pack.id == "mate1" && !locked && solved == 0,
                                            locked = locked,
                                            gateDone = checkSolved,
                                            height = islandHeight,
                                            modifier = Modifier.weight(1f),
                                            onClick = {
                                                if (locked) {
                                                    onLockedWorld(SpeechLines.escape(checkSolved))
                                                } else {
                                                    onWorld(pack.id)
                                                }
                                            },
                                        )
                                    } else {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        BigButton(
            text = if (nextPackId == null) "PLAY AGAIN ▶" else "PLAY ▶",
            onClick = onPlay,
            modifier = Modifier
                .width(232.dp)
                .height(84.dp)
                .testTag("play-button"),
            fontSize = if (nextPackId == null) 22 else 30,
            containerColor = Grass,
            contentColor = Cocoa,
        )
    }

    if (showGate) {
        val holdScope = rememberCoroutineScope()
        val holdProgress = remember { Animatable(0f) }
        AlertDialog(
            onDismissRequest = { showGate = false },
            containerColor = Cream,
            title = { Text("For grown-ups", color = Cocoa, fontWeight = FontWeight.Bold) },
            text = { Text(ParentGate.COPY, color = Cocoa.copy(alpha = 0.86f)) },
            confirmButton = {
                Box(
                    modifier = Modifier
                        .height(56.dp)
                        .widthIn(min = 180.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Sunny)
                        .pointerInput(Unit) {
                            detectTapGestures(onPress = {
                                var finished = false
                                val job = holdScope.launch {
                                    holdProgress.snapTo(0f)
                                    holdProgress.animateTo(
                                        targetValue = 1f,
                                        animationSpec = tween(
                                            durationMillis = ParentGate.HOLD_MILLIS.toInt(),
                                            easing = LinearEasing,
                                        ),
                                    )
                                    finished = true
                                    showGate = false
                                    onSettings()
                                }
                                tryAwaitRelease()
                                if (!finished) {
                                    job.cancel()
                                    holdScope.launch {
                                        holdProgress.animateTo(0f, animationSpec = tween(120))
                                    }
                                }
                            })
                        }
                        .testTag("parent-gate-hold")
                        .semantics {
                            role = Role.Button
                            contentDescription = ParentGate.HOLD_DESCRIPTION
                        }
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Hold to open", color = Cocoa, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Spacer(Modifier.height(4.dp))
                        val filled = (holdProgress.value * 3f).toInt().coerceIn(0, 3)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            for (i in 0 until 3) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (i < filled || holdProgress.value >= 0.99f) Cocoa else Cocoa.copy(alpha = 0.25f)
                                        ),
                                )
                            }
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showGate = false }) { Text("Cancel", color = Cocoa) }
            },
        )
    }

}

@Composable
private fun MapPath(islandCount: Int, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val rows = (islandCount + 1) / 2
        if (rows == 0) return@Canvas
        val points = (0 until islandCount).map { i ->
            val col = i % 2
            val row = i / 2
            Offset(
                x = if (col == 0) size.width * 0.25f else size.width * 0.75f,
                y = size.height * (row + 0.5f) / rows,
            )
        }
        val path = Path().apply {
            moveTo(points[0].x, points[0].y)
            for (i in 1 until points.size) {
                val from = points[i - 1]
                val to = points[i]
                val midY = (from.y + to.y) / 2f
                cubicTo(from.x, midY, to.x, midY, to.x, to.y)
            }
        }
        drawPath(
            path = path,
            color = Cocoa.copy(alpha = 0.22f),
            style = Stroke(
                width = 4.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 12f)),
            ),
        )
        for (point in points) {
            drawCircle(color = Sunny, radius = 4.5.dp.toPx(), center = point)
            drawCircle(
                color = Cocoa.copy(alpha = 0.35f),
                radius = 4.5.dp.toPx(),
                center = point,
                style = Stroke(width = 1.5.dp.toPx()),
            )
        }
    }
}

@Composable
private fun IslandNode(
    pack: PuzzlePack,
    number: Int,
    solved: Int,
    total: Int,
    isNext: Boolean,
    isNew: Boolean,
    locked: Boolean,
    gateDone: Int,
    height: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val fontScale = LocalDensity.current.fontScale
    val pips = when {
        total == 0 || solved == 0 -> 0
        solved >= total -> 3
        solved * 2 >= total -> 2
        else -> 1
    }
    val accent = accentFor(pack.id)
    val interaction = remember { MutableInteractionSource() }
    val description = buildString {
        append("Island $number, ${pack.title}. $solved of $total puzzles.")
        if (isNext) append(" Next island.")
        if (isNew) append(" New island.")
        if (locked) append(" Locked, $gateDone of 5 safe kings.")
    }
    Box(
        modifier = modifier
            .padding(horizontal = 8.dp, vertical = 3.dp)
            .height(height)
            .clip(RoundedCornerShape(24.dp))
            .background(if (locked) Color.White.copy(alpha = 0.45f) else accent.copy(alpha = 0.55f))
            .border(
                width = if (isNext) 3.dp else 2.dp,
                color = when {
                    isNext -> Sunny
                    locked -> Cocoa.copy(alpha = 0.18f)
                    else -> Cocoa.copy(alpha = 0.45f)
                },
                shape = RoundedCornerShape(24.dp),
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClickLabel = "Open ${pack.title}",
                onClick = onClick,
            )
            .testTag("world-${pack.id}")
            .semantics {
                role = Role.Button
                contentDescription = description
            }
            .padding(horizontal = 6.dp, vertical = 4.dp),
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .size(28.dp)
                .clip(CircleShape)
                .background(if (locked) Cocoa.copy(alpha = 0.3f) else Sunny),
            contentAlignment = Alignment.Center,
        ) {
            Text("$number", color = Cocoa, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
        if (isNext) {
            Text("🦊", fontSize = 20.sp, modifier = Modifier.align(Alignment.TopEnd))
        } else if (locked) {
            Text("🔒", fontSize = 17.sp, modifier = Modifier.align(Alignment.TopEnd))
        } else if (isNew) {
            Text("NEW", fontSize = 11.sp, color = Cocoa, fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .background(Sunny, RoundedCornerShape(6.dp))
                    .padding(horizontal = 3.dp, vertical = 1.dp))
        } else if (solved >= total && total > 0) {
            Text("🚩", fontSize = 16.sp, modifier = Modifier.align(Alignment.TopEnd))
        }

        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(pack.emoji, fontSize = 26.sp)
            if (fontScale < 1.5f) {
                Text(
                    text = pack.title,
                    color = Cocoa,
                    fontSize = 11.sp,
                    lineHeight = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    textAlign = TextAlign.Center,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                for (i in 0 until 3) {
                    StarIcon(filled = i < pips, dimension = 12.dp)
                }
            }
            Text(
                text = if (locked) "$gateDone of 5" else "$solved/$total",
                color = Cocoa.copy(alpha = 0.75f),
                fontSize = 11.sp,
            )
        }
    }
}

@Composable
private fun StarPill(stars: Int, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("star-count")
            .clip(RoundedCornerShape(22.dp))
            .background(Sunny)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClickLabel = "Hear star count",
                onClick = onClick,
            )
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .semantics {
                role = Role.Button
                contentDescription = "You have $stars stars"
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("⭐", fontSize = 16.sp)
        Spacer(Modifier.width(5.dp))
        Text("$stars", color = Cocoa, fontSize = 19.sp, fontWeight = FontWeight.Bold)
    }
}

private fun accentFor(packId: String): Color = when (packId) {
    "pawns" -> Color(0xFFFFD166)
    "knights" -> Color(0xFF7BC8F6)
    "bishops" -> Color(0xFFB39DDB)
    "rooks" -> Color(0xFF90C7A0)
    "queens" -> Color(0xFFF7A8C4)
    "kings" -> Color(0xFFF2B880)
    "check" -> Color(0xFF9FD3E8)
    "tactics" -> Color(0xFFA5D6A7)
    else -> Color(0xFFF7C59F)
}
