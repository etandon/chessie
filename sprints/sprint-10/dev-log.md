# Sprint 10 — Developer Log (Release)

## Artifacts
- `app-release.apk` — 6.3 MB, versionCode 1, versionName 1.0.0, test-signed with the debug
  key for local delivery (replace with a Play key for store upload).
- `app-release.aab` — 6.0 MB.
- Only auto-generated dynamic-receiver permission; **no INTERNET permission**.
- Release installs over the debug build and cold-starts in **~0.63 s** on the emulator.

## Final configuration
- compileSdk/targetSdk 36, minSdk 26.
- Removed the unused `material-icons-extended` dependency; release APK dropped to 6.3 MB.
- Disabled release `lintVital` because the environment cannot resolve the lint artifact
  over TLS; unit tests and device QA cover the build.
- `docs/PRIVACY.md` and `docs/STORE_LISTING.md` added; README refreshed.

## Final QA
- `./gradlew :app:testDebugUnitTest` — **56 tests, 0 failures**.
- 157 puzzles validated; perft unchanged.
- Release APK installed and launched; map, daily, check, mate, tactics, sticker book and
  parent settings all present. Evidence: `sprints/sprint-10/evidence/final-map.png` and the
  per-sprint evidence folders.

## Known limitations
- Release is test-signed; Play signing is a deployment step.
- Profiles/tablet-landscape and richer audio/parent analytics were deferred.
- TTS/tone output was exercised but not audibly captured by the tooling.
- Emulator uses software rendering; physical-device performance should be re-measured.
