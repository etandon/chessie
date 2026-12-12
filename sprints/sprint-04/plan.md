# Sprint 4 — "Mate in One"

**Exit:** all 50 mates solvable with hints; every accepted mate is real; the child asks for another.

## 1. Goal and JTBD

S3 proved the loop on five queens. S4 ships the flagship: all 50, easiest first, hints that teach, and a "why" that names the idea.

**JTBD:** *"When I trap the king, show me why it worked and let me try another, so I feel like a real chess player."*

Loop: Home → Checkmate! → solve → why → stars → next.

## 2. Scope

**MUST:** all 50 `mate1` in one pack, ordered per §3, tiles 1–5 unchanged; 10 groups of 5 with badges, sequential unlock, S3's 5-escape gate kept; 3-step hints (§5), auto after 2 misses; any legal checkmate accepted; "why" from the played move; celebration with confetti, mascot, stars, badge, Replay/Next; 3/2/1 stars, best-only, no failure; pack/Home counts.

**SHOULD:** rook "new hero" beat; finish copy at 50.

**WON'T:** adventure map/smart next (S5); settings/audio (S6); dailies/stickers (S7); tactics (S8); parent/accessibility (S9); release (S10). No JSON, engine, game, clock, lives, ads, or network changes.

## 3. Ordering 50 mates

Key: **piece count** (3→5) → **material** (rook before queen: fewer rays) → **mating moves** (more first: forgiving) → **legal moves** (fewer first). Tiles 1–5 are the exception: S3's pawn-free queen intro (q3 has two mates), frozen to protect progress.

Bands: 5 queen intro (26–32 legal, 1–2 mates); 12 rook (17–20, 1); 13 queen (21–32, 1/2/5); 10 rook+pawns (15–20, 1); 10 queen+pawns (22–30, 1–5). Black is always king + 0–2 pawns. The five-mate queens at 18–19 reward the intro.

Order (`q`/`r`; `qp`/`rp` add pawns; prefix `mate-`):
```
q3 q1 q2 q4 q5
r5 r8 r9 r10 r12
r1 r2 r4 r6 r7
r11 r3 q6 q7 q18
q15 q14 q10 q16 q17
q11 q12 q9 q13 q8
rp5 rp8 rp4 rp10 rp6
rp1 rp9 rp2 rp3 rp7
qp7 qp9 qp2 qp8 qp10
qp3 qp4 qp6 qp1 qp5
```
Badges per line: First Traps, Rook Roll, Rook Rocket, Rook & Queen, Queen's Net, Queen's Crown, Pawn Patrol, Pawn Power, Queen & Pawns, Mate Master. A group closes when all 5 have a star; state is derived, no new key. An S3 child opens with badge 1 lit.

## 4. User stories

1. **Solve.** Tap piece, see dots, tap mate; the king is trapped.
2. **Find the hero.** A wrong piece wobbles; nothing is lost.
3. **Hint 1.** The king pulses; "Which piece can check him?" No squares.
4. **Hint 2.** A ring marks the piece; "Where does it go?" I still choose.
5. **Hint 3.** A ghost marks the square; I tap piece then ghost.
6. **My mate.** A different mate is accepted and explained from my move.
7. **Why.** Check, covered escapes, "No escape. Checkmate!" Tap to skip.
8. **Come back.** I replay a favorite and beat my 2 stars; 23 of 50.

## 5. Hints that teach

| Step | Shows | Says |
|---|---|---|
| 1 | King pulse + "check?"; no white squares | "The king must be in check. Which piece can check him?" |
| 2 | Ring the mating piece | "This piece can trap him. Where does it go?" |
| 3 | Ghost on the mating square + arrow | "Tap the piece, then the glowing square." |

Each step reveals only the next decision. Progressive; after 2 **distinct** non-mates, auto step 2, then step 3 after 2 more; both count as hints. Illegal/empty taps never count. Display uses the first mating line; acceptance is computed. All 10 multi-mate puzzles share one from-square, so step 2 is clear. Spoken = text; no settings.

## 6. Stars

**3** = 0 hints, 0 misses. **2** = 1–2 hints/misses total. **1** = step 3, or 3+ hints/misses. No 0 or fail; confetti at every level. Persist `max(old,new)`; replays may raise 1→3, never lower; totals move by delta. Repeating a non-mate is free. Supersedes S3's "replays never change" (never lower).

## 7. Why it works

Computed from the played position, never the asset text:
1. Ray from the mating piece — "The rook checks the king."
2. ✕ on every empty escape square — "Every escape is covered." Truth: 0 black legal moves.
3. Grass flash + 🎉 — "No escape. Checkmate!"

Three 1.1s beats, tap to skip; reduced motion = static. Next unlocks after 1.2s. An unlisted mate gets its own ray.

## 8. Metrics, risks, DoD

**Metrics.** 50/50 legal and mating; 73 accepted lines; 10 multi; 0 non-mates accepted; 0 false "almost" on a mate. Kid: 5 in a row, ≤60s; after hint 1 only, 3/5 solve without step 3; hint use falls group 1→10; 10 badges; ≥3 replays. No crashes; survives force-stop; 137+15+5 regressions; font 2.0; offline.

**Risks → mitigations.** Grind → badge every 5. 32 choices → check clue, 2-miss auto-hint. Alternative mate rejected → compute `isCheckmate`, test every move. Lying why → derive from played move. Hints too strong → ladder; step 1 shows no squares. Non-mate feels like loss → "Good check!", 600ms undo, miss cap. Queen fatigue → rook at 6. S3 renumbering → 1–5 frozen, stars by ID.

**DoD.** 50 in order; 10 badges; ladder + auto; any mate accepted; computed why; played-move celebration; 3/2/1 + best; counts; tests/perft/APK green; kid-tested; tagged `sprint-04`.

## 9. Developer handoff

**Data.** `puzzles.json` is unchanged from S3 (202 puzzles; 50 mate1). Add `MATE_ORDER` and `MATE_GROUPS`; `mateWorld()` returns all 50, replacing S3's filter. `solutions` is exact today (73 lines) but advisory; accept `applyUnchecked(move).isCheckmate()`.

**State.** `MateState(hintLevel 0–3, hintsUsed, missedMoves: Set, playedMate, whyBeats, pendingUndo)`. `tapSquare(MATE1)`: mate → solve; legal non-mate → apply, "Good check!/Almost!", revert 600ms, miss if new; illegal/empty → wobble. `hint()` 1→2→3; auto at 2 misses; off during undo. `solve()`: stars, persist max, why from played position, badge if the group's fifth first star. Replay resets state, keeps best.

**Screens.** No new screen. `PackScreen`: 10 groups of 5, 3-column grid + medal strip, 1–50, stars/next/lock. `PuzzleScreen`: hint dots, `hintKing/hintFrom/hintGhost`. `Celebration`: stars, why, badge, Replay/Next. Home: n/50.

**Tests.** 50 valid (white to move, black not in check, one king each, ≥1 mate); 73 mates; 10 multi; listed = computed; order is a permutation; groups 10×5. Every legal move → exactly the mating moves solve. Hints: step 2 rings a mating from-square, step 3 ghosts a mating to-square, step 1 neither. Stars: matrix, repeat free, replay max, delta. Progress: unlock, badge at 5, S3 stars kept, 45 new. UI: 50-tile scroll, font 1.3/2.0, ≥44dp, reduced motion, 137+15+perft, APK, offline.

**Do not build:** S5 map/smart next; S6 settings; S7 dailies/stickers; S8 tactics; S9 parent/accessibility; S10 release.
