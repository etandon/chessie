# PM position — Sprint 12: a real voice for Chessie

**Bottom line:** ship **bundled, pre-rendered ElevenLabs clips with Android TTS only as a silent safety fallback**. Runtime cloud TTS is not acceptable in Chessie, even as an opt-in: it breaks the offline/no-INTERNET promise we make to parents. One warm voice, no voice picker this sprint.

## Options
1. **Runtime ElevenLabs API (reject).** Needs `INTERNET`, exposes a key in the app or a proxy, fails without network, adds latency/cost, and sends a child's app text to a third party. It contradicts PRIVACY.md, the store listing, and the manifest. ElevenLabs is a **development-time generator**, not a runtime dependency.
2. **Bundled pre-rendered clips + TTS fallback (recommended).** Generate at build/dev time, check hash-named assets into `app/src/main/assets/` (as TickTock Sky does), play locally, keep TTS as best-effort fallback. Fully offline, deterministic, fast, no new permission or SDK. Costs are APK size and a generator/regeneration workflow.
3. **Do nothing (reject).** System TTS varies by device/OEM and is the reason the user says the voice is bad. It stays only as failure fallback, not the primary voice.

## Recommendation & scope
**MUST**
- One chosen voice generated offline via a committed tool with an explicit `--generate` gate; API key read only from env at generation time and never committed or bundled.
- Every child-facing spoken string goes through `ChessieAudio` as a bundled clip: all static lines (instructions, hints, feedback, intro lessons, pack titles, celebration/praise/explanation/review lines, Settings greeting) and all bounded dynamic lines.
- Preserve `speak(text, flush)` semantics (flush interrupts, add queues), voice toggle, sound toggle, screen-back/shutdown cleanup, and best-effort behaviour when an asset/player/TTS fails.
- **Fallback policy:** missing asset or local playback error → same text through existing Android TTS (rate 0.94, pitch 1.05); blank/failed TTS stays silent. Never network, never stall the UI. Normal reachable flows must hit **0 fallbacks**; fallback is for corruption/unknown future copy.
- **Dynamic lines:** prefer complete pre-rendered sentences over runtime word splicing. Inventory exact ranges: `Puzzle N!` **1–50**, `Escape N of 5 safe kings first!` **0–5**, `You have N stars!` **0–471** (confirm 157×3 cap), and any other parameterized call sites. Generator/test must fail when copy or ranges drift from assets.
- No `INTERNET` permission, no network library/path, no ElevenLabs runtime code, no analytics, no API key/secret in git or APK. Update `docs/PRIVACY.md` and offline claims to say “bundled recorded voice; device TTS fallback only.”
- Keep 157 validated puzzles, all 69 existing unit tests green, add coverage for inventory completeness/fallback/player behaviour, assemble and install a debug APK, prove full flows in airplane mode.

**SHOULD**
- `Hear Chessie` in parent Settings plays the new voice; UX checks its label/description still makes sense.
- Dry-run script prints clip count, characters and credit cost; generation skips existing hashed assets and verifies decodable audio.
- Audio QA script checks duration/bitrate/peak/clipping/outliers; pronunciation override for “Chessie” if needed.
- Playback start ≤300 ms on emulator; no overlap, stale line after leaving a screen, or clipped ending.

**WON'T**
- No parent-selectable voice set, voice packs, previews, or kid-facing voice controls (**one voice only**; 3× assets breaks size and muddies Chessie's persona). Park as a parent-only future idea.
- No runtime/cloud TTS, no server, no new on-device neural engine/SDK, no accounts/telemetry.
- No new puzzles/gameplay/copy rewrite, no music/background audio, no tone changes; no Sprint 11 UX redesign.

## Voice & persona requirement
- One consistent **warm, gentle, playful-but-not-shrill** voice for Chessie the fox, unhurried for a 6-year-old, clear on piece names/“checkmate”/“Chessie”, encouraging on retries and hints (never mocking), celebratory without shouting. Same model/settings across every clip; no mid-sentence voice changes.
- Audition **Jade / Darian / Akshara** (I cannot listen; metadata is not quality evidence). UX/parent proxy listens to hero lines and picks one winner; if the winner fails listening on generated lines, swap candidate **before** bulk generation. Record choice + settings in the generator config.

## Constraints & budgets
- **APK:** baseline debug APK is **9.3 MB**. Hard cap **≤20 MB total**, voice payload **≤8 MB**; choose a compressed mono format supported at minSdk 26 (e.g. MP3/Ogg Opus, verified on device). No streaming/download-on-first-run.
- Privacy: local files only; no runtime network calls, no key in repo/APK, no third-party runtime service. Audio assets may be tools-generated; source line registry stays in repo.

## Success metrics / acceptance
- 100% of reachable spoken lines (static + dynamic combinations) resolve to a bundled clip; automated inventory check proves 0 gaps; runtime fallback tested only by fault injection.
- Airplane-mode QA passes across Home, all puzzle kinds, hint/wrong/almost, intros, celebration/review, Daily, Settings; 0 crashes, 0 use of TTS in normal flows, no permission diff.
- Tests/puzzle validation/build all green; APK/assets within budget; no key/network leakage in repo or manifest.
- Listening panel (UX + PM/parent proxy) rates chosen voice **≥4/5** for warmth, clarity and child pace, and confirms all hero/feedback lines are intelligible and consistent.

## Risks
- **I cannot judge audio:** require human listening before committing hundreds of clips; do not infer quality from file size or voice names.
- **Size/credits:** 600+ clips could blow the budget or credits; dry-run first, compress appropriately, keep star range exact, regenerate only missing hashes.
- **Overlapping Sprint 11:** its changes in `ChessieApp`, `PuzzleScreen`, `Celebration`, `SettingsScreen` are uncommitted and awaiting QA. Stack voice work cleanly and do not mix/regress it.
- **Fallback/voice switch:** asset misses or player errors can flip to robotic TTS; coverage tests, clear logging in QA, and clean flush/shutdown reduce risk.
- **Format/device:** verify decoder support and TTS-absent devices at API 26+; fallback must never become a failure state.

## Merge / release gate
1. Sprint 11 QA report has no open P0 and its accepted UX fixes are preserved on the merged branch.
2. Sprint 12 QA report **PASS**: airplane-mode matrix, inventory/fallback tests, 69+ tests, 157 puzzles, APK install, permission/key/network audit, size budget.
3. UX/parent listening sign-off on the single voice and Settings sample; Developer evidence committed (generator, inventory, test output, APK path).
4. Debate sign-off recorded (UX, Developer, QA, PM): unresolved objections explicitly accepted by PM or fixed. Then merge; **no merge while any P0 or key/offline violation is open**.

## Questions to the team
- **UX:** Which voice wins on warmth/clarity/pace and pronunciation of “Chessie”, piece names and praise? Does exact star count need to go to 471, or do you prefer a fixed line above a threshold? Is “Hear Chessie” enough without a voice picker?
- **QA:** What listening/ASR and waveform checks can you run without a human ear? Can you prove normal flows use 0 TTS fallback and test missing-asset, rapid-tap/flush, toggle-mid-clip, back/shutdown, process death, star 0/471, Escape 0/5, Puzzle 50?
- **Developer:** Confirm exact call-site inventory/dynamic ranges, star cap, total clips/characters/credit estimate before generation; chosen codec/bitrate and predicted MB at minSdk 26; player/flush design and latency; how you will stack on uncommitted Sprint 11 work and keep the key out of the repo.
