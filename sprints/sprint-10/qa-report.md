# Sprint 10 QA Report — Release 1.0.0

**Verdict: SHIP FOR INTERNAL / FAMILY TESTING.** 56/56 tests; release APK installs and
launches; permission set contains no INTERNET; all ten sprint flows remain present.

| Check | Result |
|---|---|
| Unit tests | 56/56, 0 failures |
| Puzzle data | 157 validated; perft unchanged |
| Release APK | 6.3 MB, versionName 1.0.0, test-signed |
| Release AAB | 6.0 MB |
| Install + cold start | PASS (~0.63 s) |
| No INTERNET / offline | PASS |
| Map, daily, streak, stickers | PASS |
| Check, mate, tactics | PASS |
| Parent gate, dashboard, contrast | PASS |
| Crash/ANR during final run | none |

**Known gaps:** store signing, physical-device perf, profiles/tablet, full TalkBack speech
capture. None blocks family/internal use.

**Recommendation:** install `Chessie-1.0.0.apk`, play through the map with a child, then
add a Play signing key for public distribution.
