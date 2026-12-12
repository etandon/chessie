# How the Chessie sprints run

Four roles work in sequence, one sprint at a time:

| Role | Owns | Writes |
|---|---|---|
| Product Manager | goal, scope, user stories, priorities, success metrics | `sprints/sprint-XX/plan.md` |
| UX | flows, wireframes, copy + spoken lines, interaction/a11y rules | `sprints/sprint-XX/ux.md` |
| QA | risk-based test plan, exact engine/UI cases, release gate | `sprints/sprint-XX/qa-plan.md` |
| Developer | engine, UI, data, audio, persistence; builds and tests | `sprints/sprint-XX/dev-log.md`, `app/**` |

QA also executes the plan after the build and writes
`sprints/sprint-XX/qa-report.md` with evidence screenshots. The sprint is only done
when the PM's Definition of Done, QA's gate, and the UX acceptance checks all pass.

## Folder shape

```
sprints/sprint-01/
  plan.md          PM
  ux.md            UX
  qa-plan.md       QA, before build
  dev-log.md       Developer
  qa-report.md     QA, after build
  evidence/        screenshots, uiautomator dumps, test output
```

The app itself is a single evolving Android project in `app/`; each sprint snapshots
its work in its own folder, commit, and `sprint-XX` git tag. This keeps a playable,
coherent product instead of ten disconnected apps, while every sprint remains
independently inspectable.

## Cadence

1. **Plan (parallel):** PM, UX, QA write their docs from the roadmap + prior sprint.
2. **Build:** developer implements only the sprint slice; tests and APK must be green.
3. **Verify:** QA runs the test matrix on the emulator and writes a report.
4. **Polish:** fix P0/P1 findings, re-run, update docs.
5. **Ship:** commit + tag `sprint-XX`; demo screenshots in `evidence/`.

## Non-negotiables

- Correct chess rules first; every puzzle is machine-validated twice.
- Tap-tap only; no reading required; no failure states; no timers.
- Offline, no ads, no accounts, no network permission.
- Every sprint ends with an installable APK, green tests, and a kid-usable slice.
