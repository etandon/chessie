# Sprint 3 — "King in Check"

**Owner:** PM · **Dev:** dev · **Review:** QA + UX
**Exit rule:** check is unmistakable and never scary; 15 escapes and 5 first mates solvable unaided.

## 1. Goal and JTBD

Teach check, the three escapes, and mate vs stalemate; give the child a first mate with a nudge.

**JTBD:** *"When my king is in trouble, show me how to help him and let me do it myself, so I feel brave instead of worried."*

Loop: **Home → lesson → escape → escape → Checkmate! → first mate → stars.**

## 2. Scope

**MUST**
- **Lesson card** (once, replayable): 3 chapters, ~35 s, skippable — check, TIM demos, mate vs stalemate.
- **Two worlds** in a Home "King time" band: **King in Check** (15), **Checkmate!** (5).
- **Escapes:** king pre-selected, "Check!" banner, amber halo; any safe move wins. Tiles 1–9 show safe dots; 10–15 all king squares, with unsafe taps wobbling ("Still in check").
- **Mate:** only a mate wins; a legal non-mate undoes after 600 ms ("Good check! He can still escape.").
- **Hints** always available, cap 2 stars, auto after 2 misses. **Stars:** 3 clean, 2 hint or miss, 1 completion; replays never change.
- **Audio:** 8 spoken lines, no settings. Shipped flows and 137 puzzles untouched.

**SHOULD:** n/5 on locked Checkmate!; mate celebration copy; mating-piece glyph on mate tiles.

**WON'T:** mates 6–50, animated hints (S4); map, reset (S5); settings and audio depth (S6); dailies, stickers (S7); tactics, take/block/stalemate puzzles (S8); parent gate, profiles, TalkBack, tablets (S9); release (S10). No games, opponent, clocks, lives, ads, analytics, network, or new puzzle JSON.

## 3. Teaching check without fear

Check is **a call for help**, not an attack.

- Words: "in check", "help the king", "safe square". Never "attack", "danger", "kill", "lose", "trapped".
- Signal and face: amber halo, slow pulse, rising two-note chime, mascot leaning in; the king is **surprised, not scared** (raised brow, no tears). No red flash, siren, shake, or countdown. Safe squares are always offered.
- A wrong square is information: wobble, "Still in check", halo stays, no penalty beyond the star cap.

**"Ask TIM" framing** (chapter 2, three ≥56 dp chips):

| Letter | Kid word | Spoken line | Demo |
|---|---|---|---|
| **T** | Take it | "Take the checker with a piece." | `7k/8/8/4r3/8/8/1B6/4K3 w` → `b2e5` |
| **I** | In the way | "Put a piece in the way." | `4r2k/8/8/8/8/R7/8/4K3 w` → `a3e3` |
| **M** | Move | "Move the king to a safe square." | `4r2k/8/8/8/8/8/8/4K3 w` → `e1f1` |

Mascot: **"Ask TIM: Take, In the way, Move!"** Spoken once; chips stay tappable. Parent text says capture / block (interpose) / move. Chapter 3: `7k/6Q1/6K1/8/8/8/8/8 b` → "No escape and in check: checkmate, you win!"; `7k/5Q2/6K1/8/8/8/8/8 b` → "No escape but not in check: stalemate, a tie. That's okay."

## 4. User stories

**S1 — See it.** "Check!", amber halo and pulse on my king, enemy piece outlined. I know who needs help.

**S2 — Hear it.** A calm "Your king is in check! Find a safe move.", replayable, with parent text.

**S3 — Find a safe move.** The king is selected; dots show safe squares. One tap wins.

**S4 — Learn TIM.** Three chips replay Take, In the way, Move; a stuck child gets TIM before a square.

**S5 — Tell safe from unsafe.** Later escapes show every king square; an unsafe tap wobbles and the king stays.

**S6 — Mate vs stalemate.** No escape and in check means I win; no escape, no check is a tie.

**S7 — First mate with a hint.** The queen traps the king, confetti says "Checkmate!" A non-mate check slides back; a hint glows the queen, then the square.

**S8 — Revisit the lesson.** The pack header replays it free, any time; never blocks entry again.

## 5. Data, order, unlock

Existing packs; **`puzzles.json` stays byte-identical**. Order lives in code (`CHECK_WORLD_ORDER`, `MATE_INTRO_ORDER`); the other 45 mates stay loaded but hidden.

**Escapes (15; 6 safe → 5 → 4 → 3; straight before diagonal; distant checker first).**
Phase A, safe dots only, 9 tiles: `check-1, check-11, check-6, check-10, check-14, check-7` (rook); `check-13` (bishop); `check-8, check-2` (queen).
Phase B, all king squares, 6 tiles: `check-5` (5 safe); `check-15` (4); `check-4, check-3` (3); `check-9, check-12` (3 of 8).

**Mates (5, easiest first):** `mate-queen-3` (two accepted mates, a forgiving first), `mate-queen-1`, `mate-queen-2`, `mate-queen-4`, `mate-queen-5`. All queen and king vs king, one move.

**Unlock:** King in Check opens at launch; tiles 1→15 sequential (tile *n* after *n−1* has a star). Checkmate! stays locked until 5 escapes have a star ("Escape 5 checks first, 3 of 5!"), then 1→5. Home adds a two-card King time row; PLAY resumes the last world.

## 6. Metrics, risks, DoD

- **Kid, unaided:** escape a check 3/3, ≤ 60 s, 0 hints; point at the king 3/3; first mate with one hint 3/3.
- **Understanding:** mate vs stalemate 2/3.
- **Correctness:** 0 illegal or unsafe moves; 137 bytes unchanged; 15 FENs truly check; all 6 mate solutions mate.
- **Stars and tone:** 3/2/1 exact, survives force-stop, replays never inflate; 0 red flashes or "danger" strings.
- **Regression:** pawn flow and 6 piece worlds unchanged; no clipping at font 1.3.

**Risks.** King-move-only escapes mean TIM is taught, not drilled → lesson owns Take and In the way with live demos, pack says "Move the king", take/block packs logged for S4/S8. Unsafe squares overwhelm (check-9/12: 5 of 8) → Phase A hides them for 9 puzzles, Phase B follows 9 wins, and the 2nd miss auto-hints. Check reads as failure → warm halo, rising chime, surprised king, "help" wording, kid-test day 2. Mate frustrates (26–32 legal moves) → hint glows queen then square, non-mate undoes gently, forgiving first mate.

**DoD:** lesson skippable, replayable, seen persisted; 15 + 5 in order; banner, halo, both dot phases; mate accept/undo; hint and 2-miss escalation; stars persist; 8 lines, muted playable; gate and n/5; 137 and pawn regressions; tests, perft, APK green, offline, no `INTERNET`; kid-tested, tagged `sprint-03`.

## 7. Developer handoff

1. **Engine:** add `Position.attackedSquaresForKing()` (or `pseudoMovesFrom`) to separate legal from legal-but-unsafe king squares. No rule changes; perft exact; `apply` strict.
2. **Repository:** no schema change. Add `checkWorld()` and `mateIntro()` ordered lists; filter mate1 to those 5 ids in Home, pack, next, PLAY.
3. **`PuzzleViewModel`:** handle `CHECK` and `MATE1` in `tapSquare` (today `else -> IGNORED`). New state: `checkActive`, `unsafeSquares`, `phase`, `mateAttempts`, `pendingUndo`. CHECK: safe dot solves; unsafe → `registerMiss()`, wobble, no move. MATE1: apply; `isCheckmate` → solve, else revert after 600 ms with a miss.
4. **Hints:** CHECK → king and nearest safe square (tiles ≥10 may show TIM first). MATE1 → glow mating piece, then `solutions.first()`. `hintsUsed` caps at 2 stars, never below 1.
5. **New `ui/screens/KingLesson.kt`:** `KingLesson`, `TimChips`, `EscapeDemoCanvas`, `MateStalematePair`; reuse `Mascot`, `ChessBoard`, `Theme` (Sunny halo, Berry accent only). Skip always visible.
6. **`ChessieApp`:** `Screen.KingLesson` before the first escape; reuse `introSeen["check"]`, no new ProgressStore keys; gate Checkmate! on 5 check ids with stars.
7. **`HomeScreen`:** keep the 2×3 grid, append two wide King time cards (≥88 dp). **`PackScreen`:** one band per pack ("ESCAPES 1–15", "MATES 1–5"), continuous numbering, ⓘ replays it.
8. **Audio and tests:** 8 lines and a soft two-note chime. Test 15 FENs in check with one white king, solutions safe after, expected safe/unsafe sets, both `e6e8`/`e6c8`, undo, hint cap, gate at 5, 137 and pawn regressions.
9. **Do not build:** mates 6–50, take/block data, map, settings, dailies, tactics, parent, release.
