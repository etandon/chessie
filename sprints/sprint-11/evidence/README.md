# Sprint 11 QA Evidence — Index & Repro Notes

## Device / build
- **Device / serial:** `emulator-5586` per `sprint-11/dev-log.md` (QA plan named
  `emulator-5580`; attached serial differed). uiautomator XML has no serial/model field.
  Infer Pixel-class 1080×2400 px AVD at density 2.625 (411×914 dp): QA-11..20/25 screenshots
  are 1080×2400 and 56dp `review-back` measures 147px = 2.625 px/dp; logcat shows
  arm64-v8a + Google TTS (`GoogleTTSServiceImpl`). Exact AVD model not recorded.
- **QA-21 small screen:** screenshots/XML are 720×1280 px; 56dp `review-back` measures
  112px = 2.0 px/dp → exactly 360×640 dp, font scale 2.0 (QA-21 files `font2-*`;
  `review-replay` collapsed to 72×72 icon-only ⇒ font ≥1.5). Normal 1080×2400 restored
  afterwards (`home-normal2.xml`).
- **APK:** `chessie/app/build/outputs/apk/debug/app-debug.apk` (debug, 9,788,600 bytes)
- **sha256:** `984016613737fcb47173f896a918688989b75accefaf29b683b86be0c64b65eb`
  (matches `apk-sha256.txt` and the current workspace APK)
- **Package:** `com.chessie.app`; target/compile SDK 36; debug install `Success`
  (`install.log`).
- **Tests/build:** `gradle-test-build.log` shows `:app:testDebugUnitTest` +
  `:app:assembleDebug` `BUILD SUCCESSFUL in 15s` (41 tasks executed). Workspace test
  results at capture: 8 suites, 69 tests, 0 failures/errors/skipped (incl.
  `PuzzleDataTest` asserting 157 puzzles + `ReviewLogicTest`); raw XML not copied here.
  No release assemble log exists.

## Commands (reconstructed from qa-plan + evidence; shell history not captured)
```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk@17
export ANDROID_HOME=/opt/homebrew/share/android-commandlinetools
ADB=$ANDROID_HOME/platform-tools/adb
cd chessie
./gradlew :app:testDebugUnitTest :app:assembleDebug        # gradle-test-build.log
shasum -a 256 app/build/outputs/apk/debug/app-debug.apk > apk-sha256.txt
$ADB -s emulator-5586 install -r app/build/outputs/apk/debug/app-debug.apk  # install.log
$ADB -s emulator-5586 shell am force-stop com.chessie.app
$ADB -s emulator-5586 shell monkey -p com.chessie.app 1
$ADB -s emulator-5586 exec-out screencap -p > QA-XX-slug.png
$ADB -s emulator-5586 shell uiautomator dump /sdcard/ui.xml
$ADB -s emulator-5586 pull /sdcard/ui.xml QA-XX-slug.xml
$ADB -s emulator-5586 logcat -d > QA-XX-logcat.txt
# parent gate: long-press/swipe hold ~2s on parent link/gear; tap/short-hold for early release
# QA-21: wm size 720x1280 + density 2.0 (360x640dp), font_scale 2.0; restored afterwards
```
Exact taps/logcat filter flags were not logged. Logs contain `uiautomator` helper process
lines and system/GMS noise, not only `com.chessie.app`.

## Seeding method
Debug build progress state is a single SharedPreferences string `progress_v1` (JSON:
`completed`, `stars`, `stickers`, `settings`, `lastPack`, `reducedMotion`, `highContrast`,
`introSeen`, `streak`, `lastDaily`, `dailyDates`, `lastMoves`, `lastFens`). Two crafted
prefs snapshots were used (pushed into app `shared_prefs` via debug `run-as`; exact copy
command not logged), then state dumped back out for checks:
- `seed-mate-prefs.xml` — 15 stars, `check-1..5` completed (5/5 safe kings unlocks
  MATE1); all pack intros marked seen; `lastPack` empty.
- `seed-kinds-prefs.xml` — 36 stars, 13 completed (check-1..5, mate-queen-3/1,
  maze-pawn-a2/c2/f2/b2/d2/e2...), stickers `first,five,mate`, `lastPack=mate1`,
  intros seen, no daily streak.
Mid-session seeds/dumps (`kinds-*`, `daily-*`, `prefs-*`, `seed-*`) document
intermediate states. `dailyDates` uses `2026-12-14`; one daily solve gives
`streak=1`, stickers unchanged (4/12 before/after), replay identical prefs.

## Evidence index (149 files, grouped by QA case)
- **Setup / build / smoke (8):** `apk-sha256.txt`, `manifest-permissions.txt`,
  `gradle-test-build.log`, `install.log`, `smoke-home.png`, `smoke-home.xml`,
  `seed-mate-prefs.xml`, `seed-kinds-prefs.xml`.
- **QA-01..QA-10 (automated):** no dedicated files; `gradle-test-build.log` covers unit
  tests/assemble; `manifest-permissions.txt` covers no-INTERNET.
- **QA-11 MATE1 celebration (9):** `QA-11-{home-unlocked,pack-mate1,puzzle-mate-queen-3,celebration-mate}.{png,xml}`,
  `QA-11-logcat.txt`.
- **QA-12 Review (6):** `QA-12-review-board.{png,xml}`, `QA-12-review-after-tap.{png,xml}`,
  `QA-12-logcat.txt`, `prefs-after-solve.xml`.
- **QA-13 Review Back (3):** `QA-13-review-back.{png,xml}`, `prefs-after-review-back.xml`.
- **QA-14 Review Next (2):** `QA-14-review-next.{png,xml}`.
- **QA-15 Celebration Back (5):** `QA-15-celebration-{before-back,back}.{png,xml}`,
  `prefs-after-mate2.xml`.
- **QA-16 Review system Back (3):** `QA-16-review-system-back.{png,xml}`,
  `QA-16-logcat.txt`.
- **QA-17 all kinds (30):** `QA-17-{capture,check,maze,tactic}-{celebration,review}.{png,xml}`
  (16); helpers `kinds-home.xml`, `kinds-home2.xml`, `kinds-home3.xml`,
  `kinds-pack-check.xml`, `kinds-pack-pawns.xml`, `kinds-pack-pawns2.xml`,
  `kinds-pack-tactics.xml`, `kinds-capture-puzzle.xml`, `kinds-check-puzzle.xml`,
  `kinds-maze-puzzle.xml`, `kinds-maze-after-move.xml`, `kinds-maze-moved.xml`,
  `kinds-tactic-puzzle.xml`, `prefs-before-kinds.xml`.
- **QA-18 Daily (23):** `QA-18-daily-{before,after-solve,celebration,review,celebration-back,home,replay-celebration}.{png,xml}`,
  `QA-18-daily-back-to-celebration.xml`, `QA-18-daily-review2.xml`; helpers
  `daily-puzzle.xml`, `daily-moved.xml`, `daily-home.xml`, `prefs-after-daily.xml`,
  `daily-replay-puzzle.xml`, `daily-replay-moved.xml`, `prefs-after-daily-replay.xml`.
- **QA-19 Persistence (5):** `QA-19-persist-{home,daily}.{png,xml}`, `QA-19-prefs.xml`.
- **QA-20 Calm + contrast (12):** `QA-20-settings-calm-contrast.{png,xml}`,
  `QA-20-calm-celebration.{png,xml}`, `QA-20-calm-contrast-review.{png,xml}`; helpers
  `settings-before-toggle.xml`, `homes-for-settings.xml`, `homes-calm-contrast.xml`,
  `gate-for-settings.xml`, `pack-mate-cc.xml`, `puzzle-mate2-cc.xml`.
- **QA-21 360×640 / font 2.0 (10):** `QA-21-font2-{home,home-scrolled,celebration,review}.{png,xml}`,
  `QA-21-font2-pack.xml`, `QA-21-font2-puzzle.xml`.
- **QA-22 TalkBack:** none (NOT RUN).
- **QA-23 Voice/audio off:** none (NOT RUN).
- **QA-24 Offline/airplane:** none (NOT RUN); `manifest-permissions.txt` only shows debug
  merged manifest has no `INTERNET` (only `DYNAMIC_RECEIVER_NOT_EXPORTED`).
- **QA-25 Regression / gate / reset / solved / intro (33):**
  `QA-25-{after-reset,gate-dialog,gate-early-release,home-fresh,intro-knights,reset-dialog,settings-hold,solved-landing,solved-review,solved-review-done}.{png,xml}`;
  helpers `gate-early-immediate.png`, `gate-reset-test.xml`, `settings-reset-scroll.xml`,
  `settings-reset-scroll2.xml`, `prefs-before-reset.xml`, `prefs-after-reset.xml`,
  `prefs-after-reset-cancel.xml`, `after-reset-cancel.xml`,
  `prefs-after-gate-cancel.xml` (**0 bytes**), `reset-dialog2.xml`, `home-normal2.xml`,
  `pack-knights-after-intro.xml`, `home-after-intro.xml`.
- **QA-26 full log scan:** none (NOT RUN); available logs `QA-11/12/16-logcat.txt`.

## Evidence notes / duplicates
- Intentional identical captures: `QA-12-review-after-tap.*` == `QA-12-review-board.*`
  (read-only board proven); `prefs-after-review-back.xml` == `prefs-after-solve.xml`
  (no re-record); `QA-18-daily-home.xml` == `QA-19-persist-home.xml` ==
  `homes-calm-contrast.xml` == `homes-for-settings.xml`; `QA-18-daily-after-solve.xml`
  == `QA-18-daily-celebration-back.xml`; `QA-25-after-reset.xml` == `home-after-intro.xml`
  (fresh-home state); gate dialog XMLs identical (early release leaves dialog open);
  `prefs-after-reset-cancel.xml` == `prefs-before-reset.xml`.
- **Copied/duplicated rather than freshly captured:** `QA-19-persist-home.png` is
  byte-identical to `QA-18-daily-home.png` (captured 34s earlier, across a minute
  boundary); `QA-19-persist-daily.png` is identical to
  `QA-18-daily-celebration-back.png`; `QA-19-prefs.xml` == `prefs-after-daily.xml`.
  Persistence is shown by prefs, not by an independently captured cold-start screen.
- **Broken:** `prefs-after-gate-cancel.xml` is empty (0 bytes).
- `QA-11-logcat.txt` has Google TTS synthesis requests at 22:04:09; no `ChessieAudio`
  tag lines in any log. `QA-12-logcat.txt` contains unrelated GMS/Google system
  exceptions (no `FATAL EXCEPTION` / `ANR in` for `com.chessie.app`).
- Screenshot status-bar clocks match host capture time (e.g. 10:05 at 22:05); confirm
  file timestamps when checking recency.
