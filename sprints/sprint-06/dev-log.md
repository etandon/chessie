# Sprint 6 — Developer Log ("Sounds & Voices")

## Shipped
- **Settings panel** (`For grown-ups`, gear on the map): Sound effects, Chessie's voice,
  Calm motion, "Try a sound", "Hear Chessie", and reset. All controls are parent-sized
  (48 dp), labelled for TalkBack, and persisted.
- **Voice:** Android TextToSpeech already spoke every instruction/hint/praise; speech is
  now calmer (rate 0.94, pitch 1.05), fails silently when TTS is absent, and stops on
  dispose. Voice can be muted without losing captions.
- **Sound:** move, capture, star, gentle retry and celebration tones; one cue per action;
  no music or nagging. Sound can be muted.
- **Reduced motion:** `LocalReducedMotion` now flows through the app: mascot stops
  bouncing, board check/target rings stop pulsing, hint demo is static, celebration
  confetti is skipped, and the wobble is suppressed. Settings persist across restart.
- **Reset** clears progress, stars, intros and last pack but preserves sound, voice and
  Calm motion (PM requirement).
- **Home:** gear/settings entry next to the grown-ups link; no other map changes.

## Tests
`./gradlew :app:testDebugUnitTest --rerun-tasks` → **51 tests, 0 failures**.
Updated `ProgressStoreTest` for reduced-motion persistence and settings-preserving reset.

## Device verification
- Settings screen renders all three switches and test buttons; motion toggles persist
  after force-stop.
- Calm-motion celebration shows no confetti; stars and Next still work.
- Sound/voice toggles update the live audio layer; no crash when TTS is unavailable.
- Evidence: `sprints/sprint-06/evidence/s6-settings.png`,
  `s6-calm-celebration.png`.

## Deferred
- SoundPool + generated WAVs (ToneGenerator still used).
- Parent hold-to-enter gate and idle auto-close (S9 parent gate).
- Selectable Slow/Normal speech rate (fixed calm rate now).
- Animated "why" / plank-fill audio cues.
