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
import androidx.compose.runtime.CompositionLocalProvider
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
import com.chessie.app.puzzles.DailyPuzzle
import com.chessie.app.puzzles.PuzzleKind
import com.chessie.app.puzzles.PuzzlePack
import com.chessie.app.puzzles.PuzzleRepository
import com.chessie.app.ui.screens.CelebrationOverlay
import com.chessie.app.ui.screens.DailyScreen
import com.chessie.app.ui.screens.HomeScreen
import com.chessie.app.ui.screens.PackScreen
import com.chessie.app.ui.screens.PieceIntroOverlay
import com.chessie.app.ui.screens.PuzzleScreen
import com.chessie.app.ui.screens.SettingsScreen
import com.chessie.app.ui.screens.StickerBookScreen
import com.chessie.app.ui.theme.Cocoa
import com.chessie.app.ui.theme.Cream
import com.chessie.app.ui.theme.LocalHighContrast
import com.chessie.app.ui.theme.LocalReducedMotion
import java.time.LocalDate

private sealed interface Screen {
    data object Home : Screen
    data class Pack(val packId: String) : Screen
    data class Puzzle(val packId: String, val puzzleId: String, val isDaily: Boolean = false) : Screen
    data object Settings : Screen
    data object Daily : Screen
    data object Stickers : Screen
}

private data class CelebrationState(
    val packId: String,
    val puzzleId: String,
    val stars: Int,
    val kind: PuzzleKind,
    val detail: String?,
    val isDaily: Boolean = false,
)

private data class Praise(val text: String, val spoken: String)

private val CHECK_ORDER = listOf(
    "check-1", "check-11", "check-6", "check-10", "check-14", "check-7", "check-13",
    "check-8", "check-2", "check-5", "check-15", "check-4", "check-3", "check-9", "check-12",
)

private val MATE_INTRO_ORDER = listOf(
    "mate-queen-3", "mate-queen-1", "mate-queen-2", "mate-queen-4", "mate-queen-5",
)

private fun pieceCount(fen: String): Int = fen.takeWhile { it != ' ' }.count { it.isLetter() }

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
    var introPackId by remember { mutableStateOf<String?>(null) }
    val today = remember { LocalDate.now() }
    val dailyRef = remember(repository) { DailyPuzzle.pick(today, repository.packs) }

    DisposableEffect(Unit) {
        onDispose { audio.shutdown() }
    }
    SideEffect {
        audio.soundEnabled = progress.sound
        audio.voiceEnabled = progress.voice
    }

    fun displayPack(packId: String): PuzzlePack? {
        val pack = repository.get(packId) ?: return null
        val order = when (packId) {
            "check" -> CHECK_ORDER
            "mate1" -> MATE_INTRO_ORDER
            else -> return pack
        }
        val ordered = order.mapNotNull { id -> pack.puzzles.firstOrNull { it.id == id } }
        if (packId == "mate1") {
            val rest = pack.puzzles
                .filterNot { it.id in order }
                .sortedWith(compareBy({ pieceCount(it.fen) }, { -it.solutions.size }))
            return pack.copy(puzzles = ordered + rest)
        }
        return pack.copy(puzzles = ordered.ifEmpty { pack.puzzles.take(5) })
    }

    fun openPack(packId: String, showIntro: Boolean = true) {
        progress = progressStore.setLastPack(packId)
        screen = Screen.Pack(packId)
        if (showIntro && packId != "pawns" && packId !in progress.introSeen) {
            introPackId = packId
        }
    }

    fun openPuzzle(packId: String, puzzleId: String, isDaily: Boolean = false) {
        progress = progressStore.setLastPack(packId)
        screen = Screen.Puzzle(packId, puzzleId, isDaily)
    }

    fun nextUnfinished(packId: String) = displayPack(packId)?.let { pack ->
        pack.puzzles.firstOrNull { (progress.completed[it.id] ?: 0) == 0 } ?: pack.puzzles.lastOrNull()
    }

    fun worldPacks(): List<PuzzlePack> = listOfNotNull(
        "pawns", "knights", "bishops", "rooks", "queens", "kings", "check", "mate1", "tactics",
    ).mapNotNull { displayPack(it) }

    fun startNextPuzzle() {
        val checkDone = displayPack("check")?.puzzles
            ?.count { (progress.completed[it.id] ?: 0) > 0 } ?: 0
        val candidate = worldPacks().firstOrNull { pack ->
            (pack.id != "mate1" || checkDone >= 5) &&
                pack.puzzles.any { (progress.completed[it.id] ?: 0) == 0 }
        } ?: worldPacks().lastOrNull()
        val packId = candidate?.id ?: return
        val puzzle = nextUnfinished(packId) ?: return
        openPuzzle(packId, puzzle.id)
    }

    BackHandler(enabled = screen != Screen.Home || celebration != null || introPackId != null) {
        val activeIntro = introPackId
        val activeCelebration = celebration
        if (activeIntro != null) {
            progress = progressStore.markIntroSeen(activeIntro)
            introPackId = null
        } else if (activeCelebration != null) {
            celebration = null
            screen = Screen.Pack(activeCelebration.packId)
        } else {
            when (val current = screen) {
                is Screen.Puzzle -> screen = Screen.Pack(current.packId)
                is Screen.Pack -> screen = Screen.Home
                Screen.Settings, Screen.Daily, Screen.Stickers -> screen = Screen.Home
                Screen.Home -> Unit
            }
        }
    }

    CompositionLocalProvider(
        LocalReducedMotion provides progress.reducedMotion,
        LocalHighContrast provides progress.highContrast,
    ) {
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
        val homePacks = worldPacks()
        val nextPackId = homePacks.firstOrNull { pack ->
            pack.puzzles.any { (progress.completed[it.id] ?: 0) == 0 }
        }?.id

        when (val current = screen) {
            Screen.Home -> {
                HomeScreen(
                    progress = progress,
                    packs = homePacks,
                    nextPackId = nextPackId,
                    audio = audio,
                    onPlay = {
                        audio.speak("Let's play!", flush = true)
                        startNextPuzzle()
                    },
                    onWorld = { packId ->
                        audio.speak(displayPack(packId)?.title ?: "Let's play!", flush = true)
                        openPack(packId)
                    },
                    onLockedWorld = { message ->
                        audio.gentleRetry()
                        audio.speak(message, flush = true)
                    },
                    onSettings = { screen = Screen.Settings },
                    onDaily = { screen = Screen.Daily },
                    onStickers = { screen = Screen.Stickers },
                    onReset = {
                        progress = progressStore.reset()
                        screen = Screen.Home
                        celebration = null
                        introPackId = null
                        audio.speak("A new adventure!", flush = true)
                    },
                )
            }
            is Screen.Pack -> {
                val pack = displayPack(current.packId)
                if (pack == null) {
                    PuzzleDataError("Missing pack ${current.packId}")
                } else {
                    PackScreen(
                        pack = pack,
                        progress = progress,
                        audio = audio,
                        onBack = { screen = Screen.Home },
                        onIntro = { introPackId = pack.id },
                        onPuzzle = { puzzle -> openPuzzle(pack.id, puzzle.id) },
                    )
                }
            }
            Screen.Daily -> {
                val daily = dailyRef
                val pack = daily?.let { displayPack(it.packId) }
                val puzzle = daily?.let { repository.getPuzzle(it.puzzleId) }
                DailyScreen(
                    progress = progress,
                    today = today,
                    pack = pack,
                    puzzle = puzzle,
                    onPlay = {
                        if (daily != null) openPuzzle(daily.packId, daily.puzzleId, isDaily = true)
                    },
                    onStickers = { screen = Screen.Stickers },
                    onBack = { screen = Screen.Home },
                )
            }
            Screen.Stickers -> {
                StickerBookScreen(progress = progress, onBack = { screen = Screen.Home })
            }
            Screen.Settings -> {
                SettingsScreen(
                    progress = progress,
                    packs = homePacks,
                    audio = audio,
                    onSound = { progress = progressStore.setSound(it) },
                    onVoice = { progress = progressStore.setVoice(it) },
                    onMotion = { progress = progressStore.setReducedMotion(it) },
                    onContrast = { progress = progressStore.setHighContrast(it) },
                    onReset = {
                        progress = progressStore.reset()
                        screen = Screen.Home
                        celebration = null
                        introPackId = null
                    },
                    onBack = { screen = Screen.Home },
                )
            }
            is Screen.Puzzle -> {
                val pack = displayPack(current.packId)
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
                            if (current.isDaily) {
                                progress = progressStore.recordDailySolve(today.toString())
                            }
                            celebration = CelebrationState(
                                pack.id,
                                puzzle.id,
                                stars,
                                puzzle.kind,
                                if (puzzle.kind == PuzzleKind.MATE1 || puzzle.kind == PuzzleKind.TACTIC) puzzle.explanation else null,
                                current.isDaily,
                            )
                        },
                    )
                }
            }
        }

        introPackId?.let { packId ->
            val pack = displayPack(packId)
            if (pack != null) {
                PieceIntroOverlay(
                    pack = pack,
                    onClose = {
                        progress = progressStore.markIntroSeen(packId)
                        introPackId = null
                    },
                    onTry = {
                        progress = progressStore.markIntroSeen(packId)
                        introPackId = null
                        val puzzle = nextUnfinished(packId)
                        if (puzzle != null) openPuzzle(packId, puzzle.id)
                    },
                )
            }
        }

        celebration?.let { state ->
            val pack = displayPack(state.packId)
            val index = pack?.puzzles?.indexOfFirst { it.id == state.puzzleId } ?: -1
            val next = if (index >= 0) pack?.puzzles?.getOrNull(index + 1) else null
            val praise = PRAISES[(index.coerceAtLeast(0)) % PRAISES.size]
            val title = when (state.kind) {
                PuzzleKind.MATE1 -> "Checkmate!"
                PuzzleKind.CHECK -> "Safe king!"
                PuzzleKind.TACTIC -> "Tricky trick!"
                else -> "You did it!"
            }
            CelebrationOverlay(
                stars = state.stars,
                title = title,
                detail = state.detail,
                praiseText = praise.text,
                spokenPraise = praise.spoken,
                hasNext = next != null && !state.isDaily,
                doneLabel = if (state.isDaily) "Home ▶" else "Pawn Party ▶",
                audio = audio,
                onNext = {
                    celebration = null
                    if (state.isDaily) {
                        screen = Screen.Home
                    } else if (pack != null && next != null) {
                        openPuzzle(pack.id, next.id)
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
