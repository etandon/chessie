package com.chessie.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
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
import com.chessie.app.audio.ChessieVoice
import com.chessie.app.audio.SpeechLines
import com.chessie.app.data.ProgressSnapshot
import com.chessie.app.data.SharedPrefsProgressStore
import com.chessie.app.puzzles.DailyPuzzle
import com.chessie.app.puzzles.DailyCelebration
import com.chessie.app.puzzles.NavTarget
import com.chessie.app.puzzles.PuzzleKind
import com.chessie.app.puzzles.PuzzlePack
import com.chessie.app.puzzles.PuzzleRepository
import com.chessie.app.puzzles.SolveBackOutcome
import com.chessie.app.puzzles.SolveFlow
import com.chessie.app.puzzles.SolvePhase
import com.chessie.app.puzzles.SolvedSnapshot
import com.chessie.app.puzzles.SolveSession
import com.chessie.app.puzzles.StickerOrigin
import com.chessie.app.puzzles.lastMoveUci
import com.chessie.app.puzzles.nextPuzzleId
import com.chessie.app.puzzles.solveTitle
import com.chessie.app.ui.screens.CelebrationOverlay
import com.chessie.app.ui.screens.DailyScreen
import com.chessie.app.ui.screens.HomeScreen
import com.chessie.app.ui.screens.PackScreen
import com.chessie.app.ui.screens.PieceIntroOverlay
import com.chessie.app.ui.screens.PuzzleScreen
import com.chessie.app.ui.screens.SettingsScreen
import com.chessie.app.ui.screens.SolvedPuzzleScreen
import com.chessie.app.ui.screens.StickerBookScreen
import com.chessie.app.ui.theme.Cocoa
import com.chessie.app.ui.theme.Cream
import com.chessie.app.ui.theme.LocalHighContrast
import com.chessie.app.ui.theme.LocalReducedMotion
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import java.time.LocalDate

private sealed interface Screen {
    data object Home : Screen
    data class Pack(val packId: String) : Screen
    data class Puzzle(
        val packId: String,
        val puzzleId: String,
        val isDaily: Boolean = false,
        val openSolved: Boolean = false,
    ) : Screen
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
    val phase: SolvePhase = SolvePhase.CELEBRATION,
    val fresh: Boolean = true,
    val daily: DailyCelebration? = null,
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
    Praise("Yay!", SpeechLines.PRAISE_YAY_SPOKEN),
    Praise("High five!", SpeechLines.PRAISE_HIGH_FIVE_SPOKEN),
    Praise("Wow!", SpeechLines.PRAISE_WOW_SPOKEN),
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
    var stickerOrigin by remember { mutableStateOf(StickerOrigin.HOME) }
    val homeMapScroll = rememberScrollState()
    var today by remember { mutableStateOf(LocalDate.now()) }
    val dailyRef = remember(today, repository) { DailyPuzzle.pick(today, repository.packs) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        today = LocalDate.now()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        audio.stopSpeech()
    }

    DisposableEffect(Unit) {
        onDispose { audio.shutdown() }
    }
    SideEffect {
        audio.soundEnabled = progress.sound
        audio.voiceEnabled = progress.voice
        audio.voice = ChessieVoice.fromId(progress.voiceId)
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
        audio.stopSpeech()
        progress = progressStore.setLastPack(packId)
        screen = Screen.Pack(packId)
        if (showIntro && packId != "pawns" && packId !in progress.introSeen) {
            introPackId = packId
        }
    }

    fun openPuzzle(
        packId: String,
        puzzleId: String,
        isDaily: Boolean = false,
        openSolved: Boolean = false,
    ) {
        audio.stopSpeech()
        progress = progressStore.setLastPack(packId)
        screen = Screen.Puzzle(packId, puzzleId, isDaily, openSolved)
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

    fun navigateTo(target: NavTarget) {
        audio.stopSpeech()
        when (target) {
            is NavTarget.Puzzle -> openPuzzle(target.packId, target.puzzleId, target.isDaily, target.openSolved)
            is NavTarget.Pack -> screen = Screen.Pack(target.packId)
            NavTarget.Daily -> screen = Screen.Daily
            NavTarget.Home -> screen = Screen.Home
        }
    }

    fun finishSolve(state: CelebrationState) {
        audio.stopSpeech()
        val pack = displayPack(state.packId)
        val target = if (pack == null) {
            NavTarget.Home
        } else {
            SolveFlow.nextTarget(
                packId = state.packId,
                nextPuzzleId = nextPuzzleId(pack, state.puzzleId),
                isDaily = state.isDaily,
            )
        }
        celebration = null
        navigateTo(target)
    }

    BackHandler(enabled = screen != Screen.Home || celebration != null || introPackId != null) {
        audio.stopSpeech()
        val activeIntro = introPackId
        val activeCelebration = celebration
        if (activeIntro != null) {
            progress = progressStore.markIntroSeen(activeIntro)
            introPackId = null
        } else if (activeCelebration != null) {
            val session = SolveSession(
                packId = activeCelebration.packId,
                puzzleId = activeCelebration.puzzleId,
                isDaily = activeCelebration.isDaily,
                phase = activeCelebration.phase,
            )
            when (val outcome = SolveFlow.systemBack(session)) {
                is SolveBackOutcome.KeepSession -> {
                    celebration = activeCelebration.copy(
                        phase = outcome.session.phase,
                        fresh = false,
                    )
                }
                is SolveBackOutcome.Leave -> {
                    celebration = null
                    navigateTo(outcome.target)
                }
            }
        } else {
            when (val current = screen) {
                is Screen.Puzzle -> navigateTo(SolveFlow.puzzleBackTarget(current.packId, current.isDaily))
                is Screen.Pack -> screen = Screen.Home
                Screen.Settings, Screen.Daily -> screen = Screen.Home
                Screen.Stickers -> navigateTo(SolveFlow.stickersBackTarget(stickerOrigin))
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
                        startNextPuzzle()
                        audio.speak(SpeechLines.LETS_PLAY, flush = true)
                    },
                    onWorld = { packId ->
                        openPack(packId)
                        audio.speak(displayPack(packId)?.title ?: SpeechLines.LETS_PLAY, flush = true)
                    },
                    onLockedWorld = { message ->
                        audio.gentleRetry()
                        audio.speak(message, flush = true)
                    },
                    onSettings = {
                        audio.stopSpeech()
                        screen = Screen.Settings
                    },
                    onDaily = {
                        audio.stopSpeech()
                        screen = Screen.Daily
                    },
                    onStickers = {
                        audio.stopSpeech()
                        stickerOrigin = StickerOrigin.HOME
                        screen = Screen.Stickers
                    },
                    mapScroll = homeMapScroll,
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
                        onBack = {
                            audio.stopSpeech()
                            screen = Screen.Home
                        },
                        onIntro = {
                            audio.stopSpeech()
                            introPackId = pack.id
                        },
                        onPuzzle = { puzzle ->
                            openPuzzle(
                                packId = pack.id,
                                puzzleId = puzzle.id,
                                openSolved = (progress.completed[puzzle.id] ?: 0) > 0,
                            )
                        },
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
                    onStickers = {
                        audio.stopSpeech()
                        stickerOrigin = StickerOrigin.DAILY
                        screen = Screen.Stickers
                    },
                    onBack = {
                        audio.stopSpeech()
                        screen = Screen.Home
                    },
                )
            }
            Screen.Stickers -> {
                StickerBookScreen(
                    progress = progress,
                    onBack = { navigateTo(SolveFlow.stickersBackTarget(stickerOrigin)) },
                )
            }
            Screen.Settings -> {
                SettingsScreen(
                    progress = progress,
                    packs = homePacks,
                    audio = audio,
                    onSound = { progress = progressStore.setSound(it) },
                    onVoice = { progress = progressStore.setVoice(it) },
                    onVoiceId = {
                        progress = progressStore.setVoiceId(it)
                        audio.voice = ChessieVoice.fromId(it)
                        audio.speak(SpeechLines.GREETING, flush = true)
                    },
                    onMotion = { progress = progressStore.setReducedMotion(it) },
                    onContrast = { progress = progressStore.setHighContrast(it) },
                    onReset = {
                        audio.stopSpeech()
                        progress = progressStore.reset()
                        screen = Screen.Home
                        celebration = null
                        introPackId = null
                    },
                    onBack = {
                        audio.stopSpeech()
                        screen = Screen.Home
                    },
                )
            }
            is Screen.Puzzle -> {
                val pack = displayPack(current.packId)
                val puzzle = repository.getPuzzle(current.puzzleId)
                if (pack == null || puzzle == null) {
                    PuzzleDataError("Missing puzzle ${current.puzzleId}")
                } else if (current.openSolved) {
                    SolvedPuzzleScreen(
                        pack = pack,
                        puzzle = puzzle,
                        progress = progress,
                        audio = audio,
                        onPlayAgain = {
                            audio.stopSpeech()
                            screen = Screen.Puzzle(pack.id, puzzle.id, current.isDaily, openSolved = false)
                        },
                        onBack = {
                            navigateTo(SolveFlow.puzzleBackTarget(pack.id, current.isDaily))
                        },
                        onDone = {
                            navigateTo(SolveFlow.nextTarget(pack.id, nextPuzzleId = null, isDaily = current.isDaily))
                        },
                    )
                } else {
                    val active = celebration
                    val isReview = active != null &&
                        active.phase == SolvePhase.REVIEW &&
                        active.packId == pack.id &&
                        active.puzzleId == puzzle.id
                    val hasNext = nextPuzzleId(pack, puzzle.id) != null
                    val isDaily = active?.isDaily ?: current.isDaily
                    val reviewNextLabel = SolveFlow.nextButtonLabel(pack, isDaily, hasNext)
                    val reviewNextDescription = SolveFlow.nextButtonShort(isDaily, hasNext)
                    val reviewNextOnClickLabel = SolveFlow.nextButtonOnClickLabel(isDaily, hasNext)
                    PuzzleScreen(
                        pack = pack,
                        puzzle = puzzle,
                        audio = audio,
                        onBack = {
                            navigateTo(SolveFlow.puzzleBackTarget(pack.id, current.isDaily))
                        },
                        onSolved = { snapshot: SolvedSnapshot ->
                            progress = progressStore.recordSolve(
                                puzzleId = puzzle.id,
                                stars = snapshot.stars,
                                lastMove = lastMoveUci(snapshot.lastMove),
                                finalFen = snapshot.position.toFen(),
                            )
                            var dailyExtra: DailyCelebration? = null
                            if (current.isDaily) {
                                val beforeDaily = progress
                                progress = progressStore.recordDailySolve(today.toString())
                                val newSticker = (progress.stickers - beforeDaily.stickers).firstOrNull()
                                dailyExtra = DailyCelebration(
                                    streak = progress.streak,
                                    newStickerId = newSticker,
                                )
                            }
                            celebration = CelebrationState(
                                packId = pack.id,
                                puzzleId = puzzle.id,
                                stars = snapshot.stars,
                                kind = puzzle.kind,
                                detail = if (
                                    (puzzle.kind == PuzzleKind.MATE1 || puzzle.kind == PuzzleKind.TACTIC) &&
                                    puzzle.explanation.isNotBlank()
                                ) {
                                    puzzle.explanation
                                } else {
                                    null
                                },
                                isDaily = current.isDaily,
                                phase = SolvePhase.CELEBRATION,
                                fresh = true,
                                daily = dailyExtra,
                            )
                        },
                        reviewMode = isReview,
                        reviewNextLabel = reviewNextLabel,
                        reviewNextDescription = reviewNextDescription,
                        reviewNextOnClickLabel = reviewNextOnClickLabel,
                        onReviewBack = {
                            audio.stopSpeech()
                            celebration = celebration?.let {
                                it.copy(phase = SolvePhase.CELEBRATION, fresh = false)
                            }
                        },
                        onReviewNext = {
                            celebration?.let { finishSolve(it) }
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
                    audio = audio,
                    onClose = {
                        audio.stopSpeech()
                        progress = progressStore.markIntroSeen(packId)
                        introPackId = null
                    },
                    onTry = {
                        audio.stopSpeech()
                        progress = progressStore.markIntroSeen(packId)
                        introPackId = null
                        val puzzle = nextUnfinished(packId)
                        if (puzzle != null) openPuzzle(packId, puzzle.id)
                    },
                )
            }
        }

        celebration?.let { state ->
            if (state.phase == SolvePhase.CELEBRATION) {
                val pack = displayPack(state.packId)
                val index = pack?.puzzles?.indexOfFirst { it.id == state.puzzleId } ?: -1
                val nextId = nextPuzzleId(pack, state.puzzleId)
                val praise = PRAISES[(index.coerceAtLeast(0)) % PRAISES.size]
                val title = solveTitle(state.kind)
                val hasNext = nextId != null && !state.isDaily
                CelebrationOverlay(
                    stars = state.stars,
                    title = title,
                    detail = state.detail,
                    praiseText = praise.text,
                    spokenPraise = praise.spoken,
                    hasNext = hasNext,
                    doneLabel = SolveFlow.nextButtonLabel(pack, state.isDaily, hasNext),
                    audio = audio,
                    fresh = state.fresh,
                    daily = state.daily,
                    onReview = {
                        audio.stopSpeech()
                        celebration = state.copy(phase = SolvePhase.REVIEW)
                    },
                    onNext = {
                        finishSolve(state)
                    },
                )
            }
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
