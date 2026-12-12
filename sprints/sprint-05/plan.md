# Sprint 5 — "Adventure Map"

**Exit:** an 8-island journey from Pawn Party to Checkmate with no dead ends; a child always knows where to go next.

## 1. Goal and JTBD

S5 turns the menu into a place: islands, stars, and a fox showing where to go.

**JTBD:** *"When I open Chessie, show me how far I've travelled and where to go next, so I feel like I'm on an adventure, not picking a file."*

## 2. Scope

**MUST**
- One illustrated island per world (8), fixed path order, one portrait screen.
- States: open, next, completed, gated; locked/replayable puzzles inside a world.
- 1–3 star sockets, completed flag, total bank, next-island fox.
- Sequential unlock within a world (*n* after *n−1* has ≥1 star); replay keeps best stars.
- S3/S4's **5-escape gate** for Checkmate!, drawn as a 5-plank bridge.
- Smart **PLAY** → next unsolved puzzle; map remembers position.
- Parent reset behind a hold gate; no dashboard.
- Preserve 137 puzzles, S4's 50 mates/medals, 3/2/1 stars, force-stop.

**SHOULD:** Canvas island shapes (no new art), gentle waves/flag (static under reduced motion), completion crown, spoken island names.

**WON'T:** new JSON, engine, packs, or navigation library; S6 audio/settings; S7 dailies/streaks/stickers; S8 tactics; S9 profiles/full parent gate/accessibility/tablet; S10 release. No hard island gates beyond the bridge; no ads, network, timers, or failure.

## 3. The map model

Fixed order: **Pawns 12, Knights 12, Bishops 12, Rooks 12, Queens 12, Kings 12, Check 15, Checkmate 50.**

**Open vs gate.** Islands 1–7 stay open as in S2; only Checkmate! is gated by the 5-escape bridge. Hard gates would hide earned stars, and S2 allowed favourites; the path recommends, never coerces. The bridge fills one plank per distinct escaped check; at 5/5 the padlock drops and Checkmate! gets a **NEW** flag.

**Island stars.** Three sockets are journey progress, not the bank: 1 = first solve, 2 = at least half, 3 = all (12→1/6/12, 15→1/8/15, 50→1/25/50). They only fill; exact `solved/total` sits below and the bank (max 411) is the top-right pill. 100% adds a flag. Packs keep exact puzzle stars.

**Next.** Fox + Sunny ring mark the first open island with an unsolved puzzle. Exception: when the bridge completes and Checkmate! has 0 solved, it is next with **NEW** until its first solve. All solved → crown on Checkmate!, PLAY says "Play again!", completed islands remain open.

**Path.** Dotted serpentine 2×4; passed segments Sunny, future Cocoa 20%; the gated segment is the plank bridge.

## 4. User stories

1. **See the journey.** Eight islands, a path, my stars, Chessie at my place; I can point to where I am.
2. **Tap an island.** A big island opens its puzzles. A grey padlock wobbles; the fox points to Check: "Escape five checks first. Three done!" Guided, not scolded.
3. **Replay.** I replay any starred puzzle and can beat 2 stars with 3; my best never drops, pips never shrink.
4. **See stars.** The bank shows my total; sockets fill as I finish, a flag appears, solved stars pop in.
5. **Know what's next.** The fox sits on the next island; PLAY starts its next unsolved puzzle. When the bridge opens, Checkmate! glows NEW and the fox walks there.
6. **Not get lost.** Back from a pack or puzzle returns to the map at the same place; the next island is visible whenever the map opens. Force-stop loses no stars.
7. **Parent reset.** A grown-up holds "For grown-ups" 3 s, confirms with a second hold, progress restarts. Accidental taps do nothing.

## 5. UX constraints

- **Never text-only.** Every island has art, emoji, state glyph: padlock = gated, fox + ring = next, flag = done, sockets = progress. Names are secondary; tapping speaks name and count. Never colour alone (S9 deepens).
- **Big targets.** Island ≥104 dp, whole node tappable, ≥12 dp gaps; PLAY 84, back 56, reset 48 separated ≥24. No control under 48 dp; no drag, multi-touch, or long-press (except the adult gate).
- **No scrolling trap.** 8 fit 360×640 at font ≤1.3 in four rows. At font 2.0/shorter screens, one vertical scroll; PLAY/bank pinned; next island visible on open. No horizontal paging, carousel, or nested scroll.
- **Portrait.** 360×640–430×932; manifest is portrait. Landscape/tablet is S9. Respect insets; one decision per screen; no timers/text. Motion ≤400 ms; reduced motion static.

## 6. Metrics, risks, DoD

**Metrics.** Kid: finds/taps next island 3/3 ≤10 s; picks one first try 3/3; replays 3/3; "more stars = more done" 2/3. System: all 8 islands/137 puzzles reachable; gate at 5; next correct in every state; bank = sum of best; 0 loss after force-stop; 0 resets/20 sessions; font 2.0, 48 dp, tests/perft/APK green.

**Risks → mitigations.** Menu feel → path, fox, bridge, visible state changes. Sockets vs bank → unlabelled progress; speech names counts; bank stays top-right. Cramped → 2×4, shrink illustration first, scroll fallback. Open islands weaken journey → strong next highlight. Gate dead end → padlock sends fox to Check and names progress. Accidental reset → two holds, "Keep stars" default.

**DoD.** 8 islands/path/states/stars/flag/fox; bridge; sequential unlock + replay; smart PLAY; gated reset; no text-only state; fits portrait; 137/S4 regressions; tests, perft, APK green; offline; kid-tested; tagged `sprint-05`.

## 7. Developer handoff

**Data.** `WorldPath.kt`: `ISLAND_PATH = listOf("pawns","knights","bishops","rooks","queens","kings","check","mate1")` and

```kotlin
data class IslandView(val id: String, val solved: Int, val total: Int,
  val starsEarned: Int, val pips: Int, val completed: Boolean,
  val open: Boolean, val gateDone: Int, val gateTotal: Int,
  val isNext: Boolean, val isNew: Boolean)
fun mapIslands(packs: List<PuzzlePack>, p: ProgressSnapshot): List<IslandView>
```

Derive from `ProgressSnapshot`; no new keys. `gateDone` = check stars, `gateTotal` = 5; `pips` per §3; `isNew` = gate met and mate 0. Share `PackScreen.isUnlocked`; puzzle order stays `displayPack`.

**Composables/state.** Evolve `HomeScreen`; keep `testTag("play-button")`. Extract `IslandNode`, `MapPath` (Canvas), `IslandStars`, `NextFox`, `StarBank`, `ParentResetGate`. Normalized `BoxWithConstraints` positions (serpentine 2×4), measured centres for path; no pixel constants. `ChessieApp` computes `mapIslands`, hoists scroll/auto-focus in `rememberSaveable`. PLAY → `isNext.nextUnfinished`; none → last island. Back → map. Reset → `progressStore.reset()` then restore `sound`/`voice`.

**Persistence.** Only reset semantics change. Pips/flags/next derive, so no migration. Reset clears `completed`, `stars`, `lastPack`, `introSeen`; intros replay.

**Tests.** `WorldProgressTest`: order; pips 0/1/half/all; gate at 5; next rules (unmet → check; met + mate 0 → isNew; done → none); bank sum. `MapLayoutTest`: in-bounds/order/≥12 dp gaps; all visible at 360×640/font 1.3; next visible at 2.0. `ProgressStoreTest`: reset keeps sound/voice; replay max. UI: 8 nodes, island→pack, locked tap pulses Check, back scroll, PLAY frontier, 48 dp, descriptions, reduced motion, font 2.0, 137/S4 regressions, perft, APK. Shots: fonts 1.0/2.0, gate 3/5, NEW, flag.

**Do not build:** S6 settings/audio, S7 dailies/streaks/stickers, S8 tactics, S9 profiles/full parent gate/accessibility/tablet, S10 release.
