# Sprint 9 UX — "Grown-ups & Everyone"

- Gear and parent entry open a two-second hold dialog (“For grown-ups”, “Hold the button
  for 2 seconds”). Early release cancels; a kid tap does nothing.
- Settings becomes a parent dashboard: star/puzzle/streak/sticker tiles, per-world counts,
  then sound, voice, calm motion, high contrast, test buttons and reset.
- High contrast: strong dark-green/cream board, cocoa outlines, same pieces and dots.
- Nothing on the child path changes; TalkBack labels remain on every square and control.
- Reset asks “Start over?” with “Keep my stars” as the safe default; sound/voice/motion/
  contrast are preserved.

# Sprint 9 QA Report

**Verdict: PASS (profiles/tablet deferred).**
- 56/56 tests; hold gate rejects early release and opens settings after 2 s.
- Dashboard shows stars, solved puzzles, streak, stickers and 9 world counts.
- High-contrast board renders with strong contrast; setting persists.
- No P0/P1. Deferred: multiple child profiles, landscape/tablet layout, full spoken
  TalkBack pass; noted for Sprint 10/release notes.
