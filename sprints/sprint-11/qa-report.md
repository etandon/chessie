# Sprint 11 QA Report — UX Polish & Solution Review (debug `9840166…65eb`)

**Verdict: PASS WITH OPEN ITEMS** — core P0 review flow passes for MATE1 and all other
kinds, navigation/Daily/persistence/gate/reset/font-2.0 evidence checks out, no confirmed
P0/P1 functional defect in evidenced flows. Not fully SHIP-ready: QA-22 TalkBack,
QA-23 voice/audio-off, QA-24 offline and QA-26 full-session log scan were not run;
QA-19 cold-start screenshots are reused; release assemble and some regression/UX §5
checks lack evidence. Statuses: PASS / PASS* (partial evidence) / FAIL / NOT RUN.

## Summary
| Area | Result | Evidence |
|---|---|---|
| Unit tests + 157 puzzle validation | PASS — 69 tests, 0 fail/err/skip (workspace results; not copied) | `gradle-test-build.log` |
| Debug APK build/install/launch | PASS — sha matches, install Success, Home smoke | `apk-sha256.txt`, `install.log`, `smoke-home.*` |
| Manifest / no INTERNET | PASS (debug merged; only DYNAMIC_RECEIVER_NOT_EXPORTED) | `manifest-permissions.txt` |
| Release assemble | NOT RUN — no release task/log | — |
| QA-11 MATE1 celebration | PASS* visual; spoken content not verified | `QA-11-celebration-mate.*`, `QA-11-logcat.txt` |
| QA-12 Review board / read-only | PASS — rings+arrow+king halo+ray+3 escape ✕; tap unchanged | `QA-12-review-board.*`, `QA-12-review-after-tap.*` |
| QA-13 Back → celebration, no re-record | PASS — prefs identical before/after | `QA-13-review-back.*`, `prefs-after-review-back.xml`, `prefs-after-solve.xml` |
| QA-14 Review Next → next puzzle | PASS — mate-queen-1 board (FEN 3k4/8/2K5/8/8/5Q2/8/8) | `QA-14-review-next.*` |
| QA-15 Celebration system Back → Pack | PASS — Pack shows 3 stars persisted | `QA-15-celebration-before-back.*`, `QA-15-celebration-back.*` |
| QA-16 System Back in Review → celebration | PASS — not Pack/skip | `QA-16-review-system-back.*` |
| QA-17 Review for all 5 kinds | PASS — capture/check/maze/tactic + mate; explanations nonblank; 0 `square-*` nodes | `QA-17-*-review.*`, `QA-12-review-board.*` |
| QA-18 Daily celebration/review/routing | PASS — daily block, HOME ▶, no new sticker (4/12 unchanged), streak 1, Back→Daily, replay prefs identical | `QA-18-daily-*`, `prefs-after-daily*.xml` |
| QA-19 Persistence cold start | PASS* — prefs survive; QA-19 screenshots are byte-identical copies of QA-18, no relaunch log | `QA-19-prefs.xml`, `QA-19-persist-*` |
| QA-20 Calm + high contrast | PASS* — settings checked true; contrast review marks clear; motion suppression not observed dynamically | `QA-20-settings-calm-contrast.*`, `QA-20-calm-celebration.*`, `QA-20-calm-contrast-review.*` |
| QA-21 360×640 at font 2.0 | PASS* — board 519px/2=259.5dp; buttons fit; Home scroll reaches Tactics; font 1.3 not run | `QA-21-font2-*` |
| QA-22 TalkBack walk | NOT RUN — no evidence | — |
| QA-23 Voice/sound off, replay | NOT RUN — no evidence, no ChessieAudio logs | — |
| QA-24 Offline/airplane flow | NOT RUN — manifest clean only | — |
| QA-25 Gate/reset/solved landing/intro/regression | PASS* — gate→Settings, reset/cancel/prefs, solved landing→review→DONE→Pack, intro 48dp/no TIM; timing & some regression unverified | `QA-25-*`, `prefs-*`, `reset-dialog2.xml` |
| QA-26 Crash/ANR scan | NOT RUN (full session) — available logs clean for app | `QA-11/12/16-logcat.txt` |

## Results per QA-11..QA-26
| ID | Status | Notes / evidence |
|---|---|---|
| QA-11 | PASS* | Celebration XML: `Checkmate!`, `3 of 3 stars`, praise, speaker, `celebration-review` + `celebration-next` both enabled; TTS synthesis request in log. Audible wording/quality not verified. |
| QA-12 | PASS | `review-title` text `Checkmate!`; `review-board` one node content-desc "Solved board. White queen moved from e6 to e8. Checkmate. The black king has no escape."; 0 square nodes; explanation exact; after-tap identical. Scores board summary ahead of squares; `clickable/focusable=false` — TalkBack behavior unverified. |
| QA-13 | PASS | Returns to same celebration (3 stars, Yay/High five variation); review-back prefs == after-solve prefs. Star-sound absence not logged. |
| QA-14 | PASS | Next opened mate-queen-1 fresh board, no celebration/review leftover. Multi-tap not tested. |
| QA-15 | PASS | System Back on celebration → Pack; mate-queen-3 and mate-queen-1 both 3 stars. Daily Back covered in QA-18 → Daily hub. |
| QA-16 | PASS | System Back in Review → celebration, not Pack. |
| QA-17 | PASS | All kinds show review + synthesized/asset explanation; capture ghosts + rings, maze star+arrow, check safe king, tactic asset line; all 0 square nodes. |
| QA-18 | PASS | Celebration: "A new start! Day one.", "Tomorrow has a new puzzle!", speaker, `👀 Look at it`, `HOME ▶`; Review: `HOME ▶`, board summary king d4→c3 star; Back → Daily hub (`✓ Done today`, PLAY AGAIN ▶); replay prefs identical (no double streak/sticker). New-sticker-card branch not positively exercised. |
| QA-19 | PASS* | Prefs retain 17 completed/51 stars/streak 1/stickers 4/`lastDaily 2026-12-14`/lastMoves. `QA-19-persist-home.png` == `QA-18-daily-home.png` (34s earlier) and daily likewise — no independent cold-start capture. |
| QA-20 | PASS* | `settings-motion`/`settings-contrast` checked=true; calm celebration no confetti frame; contrast review dark-green/cream keeps rings, halo, ray, arrow, ✕ distinct. No motion/Again-frames captured. |
| QA-21 | PASS* | 720×1280 @ 2.0 = 360×640dp, font 2.0; celebration buttons [105,866][615,994] / [105,1014][615,1158] reachable; Review header/footer fit, board [101,529][620,1048] = 259.5dp, replay icon-only 72dp, next 250×72dp; Home scrolled shows islands 5–9 above PLAY. Font 1.3 not separately captured. Explanation inner scroll clips last line mid-glyph in PNG (scrollable). |
| QA-22 | NOT RUN | XML supports one `review-board` node, content-desc labels, 0 squares, named buttons; no TalkBack event log/screenshots, no focus-order or focus-return-to-`celebration-review` evidence. |
| QA-23 | NOT RUN | No voice/sound-off evidence; logs only show TTS request in QA-11 (no `ChessieAudio`). |
| QA-24 | NOT RUN | No airplane-mode log/screenshot; debug merged manifest has no INTERNET. |
| QA-25 | PASS* | Home fresh 0 stars/all islands/PLAY; gate dialog copy 2s, early release leaves dialog; `settings-hold` shows Settings reached; reset dialog copy (stars/stickers/streaks cleared, settings stay), reset cancel prefs identical, reset clears progress and preserves sound/voice + rm/hc true; solved landing → stored Move Review (e6→e8) → `DONE ▶` → Pack; intro `Knights jump in an L`, no TIM, close/speaker 48dp; settings rows/toggles XML. Exact hold ms, sticker book, hint/miss/almost, pack info/back, puzzle speaker not evidenced. |
| QA-26 | NOT RUN | No full logcat; QA-11/12/16 logs have no `FATAL EXCEPTION`/`ANR in`/`Process: com.chessie.app`; unrelated GMS errors in QA-12. |

## UX §5 acceptance checks
| Check | Result | Evidence / note |
|---|---|---|
| §5.1 All kinds: `Look at it` above Next/Done/Home, both enabled frame one | PASS* | All 5 celebrations; cl=true en=true; t=0 tap not timed |
| §5.1 Checkmate marks/explanation/spoken | PASS* | `QA-12-review-board.png` rings/arrow/halo/ray/3 in-bounds ✕; text exact; spoken "No way out!" NOT RUN |
| §5.1 Review content per kind | PASS | `QA-17-{capture,check,maze,tactic}-review.*` + mate; no hints/dots |
| §5.1 Read-only board | PASS | `QA-12-review-after-tap.*` identical to board; audio/tone unlogged |
| §5.1 Back while reviewing (UI + system) | PASS* | QA-13/16 → celebration; QA-15 → Pack; QA-18 → Daily; TalkBack focus return NOT RUN |
| §5.1 Next from Review | PASS* | QA-14 next puzzle; QA-25 DONE→Pack; QA-18 HOME; multi-tap untested |
| §5.1 Again replay + speaks / reduced-motion speech-only | NOT RUN | `review-replay` present/labelled; no Again capture or motion test |
| §5.1 No re-recording | PASS* | QA-13 prefs ≡ after-solve; daily replay prefs identical; reset-cancel identical; star sound unlogged |
| §5.1 Daily block/review/routing/replay | PASS* | QA-18 before/after/back/home/replay; new-sticker card branch unexercised |
| §5.1 Reduced motion | NOT RUN | Setting true + static calm screenshots; no animation/Again/instant-transition capture |
| §5.1 High contrast | PASS | `QA-20-calm-contrast-review.png` marks distinguishable |
| §5.1 Font 2.0 / 360×640 | PASS* | `QA-21-font2-*`; board 259.5dp; minor explanation clip/scroll note; font 1.3 not run |
| §5.1 TalkBack | NOT RUN | No QA-22; XML shows single board node/no squares/names |
| §5.2 Gate UX-02 | PASS* | Gate copy/Settings/reset confirm+cancel/prefs; 2.0s exact timing unmeasured; early release stays dialog; `prefs-after-gate-cancel.xml` 0 bytes; reset tags in source but absent from dumped dialog XML |
| §5.2 Celebration buttons UX-03 | PASS* | Both enabled in XML; no-delay code per dev-log; reduced-motion confetti not observed |
| §5.2 Labels/nav UX-04 | PASS* | Next/Done/Home labels in XML; Pack-end DONE in QA-25 solved review; daily Back→Daily; no separate Knights/Tricks pack-end capture |
| §5.2 Celebration voice UX-05 / Almost / Miss / Hints / Intro UX-09 | NOT RUN* | Intro overlay XML verified (speaker/close/TIM-free); audio, Almost caption, miss outline, persistent hints not evidenced |
| §5.2 Reopened solved UX-10 | PASS* | QA-25 landing/review/DONE; Play-again reset not separately captured; old-data fallback unit-level only |
| §5.2 Home map UX-11 / touch targets UX-13 | PASS | Home scrolled reaches 5–9 no PLAY overlap; 48–72dp targets in bounds (intro-close 126px=48dp etc.) |
| §5.2 Font 2.0 / contrast UX-14/16 | PASS* | QA-21; last-move normal play/hint marks not separately evidenced |
| §5.2 A11y roles UX-15 | PASS* | XML labels/roles/descriptions; visible pressed/focus states + full TalkBack untested |
| §5.2 Pack polish UX-17 / Settings voice-off UX-19 / Date UX-21 | NOT RUN | Deferred/partial per dev-log; no evidence files |
| §5.2 Daily hub UX-18 / Copy UX-20 | PASS* | Done chip/streak sentence/PLAY AGAIN; "High five!" not "Pawn power!"; week-strip single node deferred |
| §5.2 Regression suite | PASS* | All 69 tests green; app flows smoke/QA-11..25; some QA-25 subflows unevidenced |

## Defects / observations
No P0/P1 functional defects confirmed in evidenced flows.
| ID | Sev | Steps | Expected / Actual | Evidence |
|---|---|---|---|---|
| QO-01 | P3 (cosmetic) | Set font 2.0, open MATE1 Review | Explanation scrolls/wraps cleanly / card clips final `Checkmate!` line mid-glyph in still frame (inner text is scrollable, no scroll cue) | `QA-21-font2-review.png`, `.xml` |

## Open items / not verified
- **QI-01 (High):** QA-22 TalkBack walk absent — focus order, board node speech, labels,
  and focus return to `celebration-review` unverified. XML does show `review-board` as one
  node with summary and 0 squares, but `focusable=false` nodes need a real TalkBack pass.
- **QI-02 (High):** QA-23 audio/voice-off unverified; only a TTS synthesis request in
  QA-11 logcat, no `ChessieAudio` lines or spoken-content/quality check; Again/celebration
  speech wording ("No way out!", kind titles) not confirmed audibly.
- **QI-03 (High):** QA-24 offline/airplane-mode full flow not run (manifest no-INTERNET
  passes statically).
- **QI-04 (Med):** QA-26 full-session logcat absent; only QA-11/12/16 logs available
  (clean for `com.chessie.app`).
- **QI-05 (Med):** QA-19 cold-start evidence is byte-identical reuses of QA-18 captures;
  re-capture after force-stop/relaunch with log/timestamp proof.
- **QI-06 (Med):** Parent gate exact 2.0s hold timing/early-release cancellation not
  measured/logged; `prefs-after-gate-cancel.xml` is 0 bytes. Settings reached after a hold
  and early release keeps dialog open are shown; `ParentGate.HOLD_MILLIS=2000` is unit-only.
  Reset dialog `reset-confirm`/`reset-cancel` tags exist in source but are absent from
  uiautomator dialog XML.
- **QI-07 (Low):** Release assemble/install not evidenced (debug only).
- **QI-08 (Low):** QA-21 font scale 1.3 not separately captured (font 2.0/360×640 passed);
  Again/reduced-motion animation behavior only code-claimed.
- **QI-09 (Low):** QA-25 regression partial: sticker book, hint/miss/Almost, pack info/back,
  puzzle speaker/back, and old-data solved fallback lack emulator evidence.
- **QI-10 (Low):** Evidence hygiene: 149 files; QA-22/23/24/26 missing; broken/duplicate
  files listed in `evidence/README.md`.

## Known gaps / deferred
Per `dev-log.md`: legacy pressed/focus polish; Settings voice-off speaker hiding/TTS
notice; Pack polish (header count/restored scroll/✓ badge/locked copy); Daily week-strip
merged semantics/newest sticker ordering; process-death/`rememberSaveable` restoration;
full high-contrast tint pass for hint/check/target overlays; broad TalkBack focus return.

## Recommendation
Accept the Sprint 11 review feature as functionally sound on the evidenced flows (MATE1 +
all kinds, Daily, Back/Next matrix, no re-record, solved landing, gate/reset, 360×640 font
2.0, no INTERNET). Before tagging a release, run QA-22 TalkBack, QA-23 audio/voice-off,
QA-24 offline, QA-26 full logcat, re-capture QA-19 cold start + gate timing/prefs cancel,
and log release assemble; optionally soften Review explanation clipping at font 2.0.
