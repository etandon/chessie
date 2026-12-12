package com.chessie.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chessie.app.audio.ChessieAudio
import com.chessie.app.data.ProgressSnapshot
import com.chessie.app.puzzles.PuzzlePack
import com.chessie.app.ui.theme.Cocoa
import com.chessie.app.ui.theme.Cream
import com.chessie.app.ui.theme.Grass
import com.chessie.app.ui.theme.Sunny
import androidx.compose.material3.AlertDialog

@Composable
fun SettingsScreen(
    progress: ProgressSnapshot,
    packs: List<PuzzlePack>,
    audio: ChessieAudio,
    onSound: (Boolean) -> Unit,
    onVoice: (Boolean) -> Unit,
    onMotion: (Boolean) -> Unit,
    onContrast: (Boolean) -> Unit,
    onReset: () -> Unit,
    onBack: () -> Unit,
) {
    var showReset by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(64.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val back = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .clickable(interactionSource = back, indication = null, onClick = onBack)
                    .testTag("settings-back")
                    .semantics { contentDescription = "Back" },
                contentAlignment = Alignment.Center,
            ) {
                Text("◀", fontSize = 22.sp, color = Cocoa)
            }
            Text("For grown-ups", color = Cocoa, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }
        Text(
            "Chessie is calm, offline, and ad-free. You can change how she sounds.",
            color = Cocoa.copy(alpha = 0.72f),
            fontSize = 13.sp,
            lineHeight = 18.sp,
        )
        Spacer(Modifier.height(14.dp))
        Text("Progress", color = Cocoa, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("⭐", "${progress.stars}", "stars", Modifier.weight(1f))
            StatTile("🧩", "${progress.completed.size}", "puzzles", Modifier.weight(1f))
            StatTile("🔥", "${progress.streak}", "day streak", Modifier.weight(1f))
            StatTile("🏅", "${progress.stickers.size}/12", "stickers", Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        for (pack in packs) {
            val solved = pack.puzzles.count { (progress.completed[it.id] ?: 0) > 0 }
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(pack.emoji, fontSize = 13.sp)
                Spacer(Modifier.width(6.dp))
                Text(pack.title, color = Cocoa.copy(alpha = 0.78f), fontSize = 12.sp, modifier = Modifier.weight(1f))
                Text("$solved/${pack.puzzles.size}", color = Cocoa.copy(alpha = 0.7f), fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(18.dp))
        SettingRow(
            title = "Sound effects",
            detail = "Moves, captures, stars",
            checked = progress.sound,
            tag = "settings-sound",
            onChecked = onSound,
        )
        SettingRow(
            title = "Chessie's voice",
            detail = "Spoken instructions and praise",
            checked = progress.voice,
            tag = "settings-voice",
            onChecked = onVoice,
        )
        SettingRow(
            title = "Calm motion",
            detail = "No bouncing, pulsing or confetti",
            checked = progress.reducedMotion,
            tag = "settings-motion",
            onChecked = onMotion,
        )
        SettingRow(
            title = "High-contrast board",
            detail = "Darker squares and stronger outlines",
            checked = progress.highContrast,
            tag = "settings-contrast",
            onChecked = onContrast,
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TextButton(
                onClick = { audio.star() },
                modifier = Modifier.testTag("settings-test-sound"),
            ) { Text("Try a sound", color = Cocoa) }
            TextButton(
                onClick = { audio.speak("Hi! I'm Chessie. Let's play!", flush = true) },
                modifier = Modifier.testTag("settings-test-voice"),
            ) { Text("Hear Chessie", color = Cocoa) }
        }
        Spacer(Modifier.height(18.dp))
        TextButton(
            onClick = { showReset = true },
            modifier = Modifier.testTag("settings-reset"),
        ) { Text("Start the adventure over", color = Cocoa.copy(alpha = 0.7f)) }
        Spacer(Modifier.height(16.dp))
        Text(
            "No ads. No accounts. No internet needed.",
            color = Cocoa.copy(alpha = 0.45f),
            fontSize = 11.sp,
            modifier = Modifier.padding(bottom = 18.dp),
        )
    }

    if (showReset) {
        AlertDialog(
            onDismissRequest = { showReset = false },
            containerColor = Cream,
            title = { Text("Start over?", color = Cocoa) },
            text = { Text("This clears every star. Sound and voice settings stay.", color = Cocoa.copy(alpha = 0.8f)) },
            confirmButton = {
                TextButton(onClick = { showReset = false; onReset() }) { Text("Start over", color = Cocoa) }
            },
            dismissButton = {
                TextButton(onClick = { showReset = false }) { Text("Keep my stars", color = Cocoa) }
            },
        )
    }
}

@Composable
private fun StatTile(emoji: String, value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Sunny.copy(alpha = 0.16f))
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(emoji, fontSize = 16.sp)
        Text(value, color = Cocoa, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Text(label, color = Cocoa.copy(alpha = 0.65f), fontSize = 9.sp)
    }
}

@Composable
private fun SettingRow(
    title: String,
    detail: String,
    checked: Boolean,
    tag: String,
    onChecked: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Sunny.copy(alpha = 0.18f))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Cocoa, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Text(detail, color = Cocoa.copy(alpha = 0.65f), fontSize = 12.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChecked,
            modifier = Modifier.testTag(tag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = Cream,
                checkedTrackColor = Grass,
                uncheckedThumbColor = Cream,
                uncheckedTrackColor = Cocoa.copy(alpha = 0.25f),
            ),
        )
    }
}
