# Session handoff — 2026-11-23

## State
- Spec: `SPEC.md`. Plan: `tasks/plan.md`. Tasks: `tasks/todo.md`. **Quality bar: `CONSTRAINTS.md` (read it first).** Agent rules: `CLAUDE.md`.
- Done: T1 (baseline), T3 (ItemKey), T2 (Room 2.6.1 + Hilt-provided `AppDatabase`, placeholder `lists` table; schema export in `app/schemas/`). Skeleton applied, minSdk 26, dark-only purple theme, no `INTERNET` permission, `./scripts/check.sh full` green, emulator boots and launches the app.
- Uncommitted: everything (the skeleton copy, `SPEC.md`, `tasks/`, T1 edits). Nothing is committed yet.

## Supervisor answers
- 2026-11-23: Room approved; reorder is hand-rolled (no library); minSdk 26 per SPEC.

## Lessons / gotchas
- A first Docker Gradle run takes about 5 minutes (SDK image and caches); later runs are faster.
- `scripts/init.sh` sed-rewrites every file mentioning "skeleton", including `.claude/skills/bmad-ux/...`; that edit was reverted.
- The theme is dark only. Supervisor changed CONSTRAINTS P3 to dark-only screenshots (2026-11-23); `main_light.png` and its test were removed.

## Next
- T4: display order and bulk actions (domain, TDD). T8 replaces the placeholder `ListEntity`/`ListDao`.
