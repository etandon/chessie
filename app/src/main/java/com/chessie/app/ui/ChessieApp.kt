package com.chessie.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chessie.app.audio.ChessieAudio
import com.chessie.app.data.ProgressSnapshot
import com.chessie.app.data.SharedPrefsProgressStore
import com.chessie.app.puzzles.PuzzleRepository
import com.chessie.app.ui.screens.CelebrationOverlay
import com.chessie.app.ui.screens.HomeScreen
import com.chessie.app.ui.screens.PackScreen
import com.chessie.app.ui.screens.PuzzleScreen
import com.chessie.app.ui.theme.Cocoa
import com.chessie.app.ui.theme.Cream

private sealed interface Screen {
    data object Home : Screen
    data class Pack(val packId: String) : Screen
    data class Puzzle(val packId: String, val puzzleId: String) : Screen
}

private data class CelebrationState(
    val packId: String,
    val puzzleId: String,
    val stars: Int,
)

private data class Praise(val text: String, val spoken: String)

private val PRAISES = listOf(
    Praise("Yay!", "Yay! You did it!"),
    Praise("High five!", "High five! Pawn power!"),
    Praise("Wow!", "Wow! Look at you go!"),
)

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun ChessieApp() {
    val context = LocalContext.current
    val repository = remember { PuzzleRepository.fromAssets(context) }
    val progressStore = remember { SharedPrefsProgressStore(context) }
    val audio = remember { ChessieAudio(context) }
    var progress by remember { mutableStateOf<ProgressSnapshot>(progressStore.snapshot()) }
    var screen by remember { mutableStateOf<Screen>(Screen.Home) }
    var celebration by remember { mutableStateOf<CelebrationState?>(null) }

    DisposableEffect(Unit) {
        onDispose { audio.shutdown() }
    }
    SideEffect {
        audio.soundEnabled = progress.sound
        audio.voiceEnabled = progress.voice
    }

    BackHandler(enabled = screen != Screen.Home || celebration != null) {
        val activeCelebration = celebration
        if (activeCelebration != null) {
            celebration = null
            screen = Screen.Pack(activeCelebration.packId)
        } else {
            when (val current = screen) {
                is Screen.Puzzle -> screen = Screen.Pack(current.packId)
                is Screen.Pack -> screen = Screen.Home
                Screen.Home -> Unit
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .semantics { testTagsAsResourceId = true },
    ) {
        if (repository.packs.isEmpty()) {
            PuzzleDataError(repository.loadError ?: "No puzzle packs found")
            return@Box
        }

        when (val current = screen) {
            Screen.Home -> {
                val pawnPack = repository.get("pawns")
                HomeScreen(
                    progress = progress,
                    audio = audio,
                    onPlay = {
                        if (pawnPack != null) {
                            audio.speak("Let's play!", flush = true)
                            screen = Screen.Pack(pawnPack.id)
                        }
                    },
                    onLockedWorld = {
                        audio.gentleRetry()
                        audio.speak("Coming soon!", flush = false)
                    },
                )
            }
            is Screen.Pack -> {
                val pack = repository.get(current.packId)
                if (pack == null) {
                    PuzzleDataError("Missing pack ${current.packId}")
                } else {
                    PackScreen(
                        pack = pack,
                        progress = progress,
                        audio = audio,
                        onBack = { screen = Screen.Home },
                        onPuzzle = { puzzle -> screen = Screen.Puzzle(pack.id, puzzle.id) },
                    )
                }
            }
            is Screen.Puzzle -> {
                val pack = repository.get(current.packId)
                val puzzle = repository.getPuzzle(current.puzzleId)
                if (pack == null || puzzle == null) {
                    PuzzleDataError("Missing puzzle ${current.puzzleId}")
                } else {
                    PuzzleScreen(
                        pack = pack,
                        puzzle = puzzle,
                        audio = audio,
                        onBack = { screen = Screen.Pack(pack.id) },
                        onSolved = { stars ->
                            progress = progressStore.recordSolve(puzzle.id, stars)
                            celebration = CelebrationState(pack.id, puzzle.id, stars)
                        },
                    )
                }
            }
        }

        celebration?.let { state ->
            val pack = repository.get(state.packId)
            val index = pack?.puzzles?.indexOfFirst { it.id == state.puzzleId } ?: -1
            val next = if (index >= 0) pack?.puzzles?.getOrNull(index + 1) else null
            val praise = PRAISES[(index.coerceAtLeast(0)) % PRAISES.size]
            CelebrationOverlay(
                stars = state.stars,
                praiseText = praise.text,
                spokenPraise = praise.spoken,
                hasNext = next != null,
                audio = audio,
                onNext = {
                    celebration = null
                    if (pack != null && next != null) {
                        screen = Screen.Puzzle(pack.id, next.id)
                    } else if (pack != null) {
                        screen = Screen.Pack(pack.id)
                    } else {
                        screen = Screen.Home
                    }
                },
            )
        }
    }
}

@Composable
private fun PuzzleDataError(message: String) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
    ) {
        Text(
            text = "Puzzle data unavailable",
            color = Cocoa,
            fontSize = 22.sp,
            textAlign = TextAlign.Center,
        )
        Text(
            text = message,
            color = Cocoa.copy(alpha = 0.7f),
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}
