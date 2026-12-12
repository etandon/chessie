# Sprint 6 QA Report — "Sounds & Voices"

**Verdict: PASS (with audio-polish deferrals).** 51/51 tests; settings and reduced-motion
verified on-device.

## UI
| Case | Result |
|---|---|
| Gear opens For grown-ups settings | PASS |
| Sound, voice, calm-motion switches | PASS |
| Calm motion persists after force-stop | PASS |
| Calm-motion celebration: no confetti, stars/Next intact | PASS |
| Reset clears stars but preserves sound/voice/motion | PASS (unit) |
| "Try a sound" / "Hear Chessie" controls | PASS (controls call audio; speech not captured) |
| Font/layout on settings | PASS |
| No INTERNET / offline | PASS |

## Defects
- No P0/P1/P2.
- P3: ToneGenerator instead of richer generated sounds; no hold-to-enter parent gate;
  speech rate is fixed calm rather than parent-selectable.

## Accessibility
- Switch labels + descriptions; 48 dp controls; captions remain when voice is muted.
- Reduced motion covers mascot, board pulse, confetti, wobble and intro demo.

## Release recommendation
Approve for internal testing. Audio richness and parent hold gate are S9/S10 polish.
