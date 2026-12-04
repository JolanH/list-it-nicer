# Session handoff — 2026-12-02

## State
- Spec: `SPEC.md`. Plan: `tasks/plan.md`. Tasks: `tasks/todo.md`. **Quality bar: `CONSTRAINTS.md` (read it first).** Agent rules: `CLAUDE.md`.
- Done and committed on `develop`: T1–T22. T23 is automated as far as it can be (table below) and stays open for the checks that need an emulator or a phone. T24 is the supervisor's.
- `CHECK_BASE=7896886 ./scripts/check.sh full` green (T15 to T23): changed lines 99.3%, `domain/` 99.1%. `./dev.sh verifyRoborazziDebug` green.

## Success criteria (SPEC)
| # | Criterion | Automated evidence | Left for the supervisor |
|---|---|---|---|
| 1 | Lists and Items operations, display rule | `ItemOrderingTest`, `ListRepositoryTest`, `ItemRepositoryTest`, `MainScreenTest`, `ListsPanelContentTest` | Feel of dragging on a device |
| 2 | Share, open the link, correct counts, Merge | `MainScreenTest` (share intent), `ImportViewModelTest`, `RealShareLinkTest` (view intent to merged list) | Round trip between two devices or in the emulator |
| 3 | Merge twice is a no-op, Checked stays Checked, Undo | `MergeTest`, `ImportRepositoryTest`, `ImportFlowTest` | |
| 4 | Clipboard path, broken links | `ClipboardImportTest`, `ImportFlowTest`, `ShareLinkTest` | |
| 5 | Survives restart and reboot | "survive(s) reopening" tests in `ListRepositoryTest` and `ItemRepositoryTest` | Restart the app and reboot a device |
| 6 | No `INTERNET` permission | Merged debug manifest checked: absent (only androidx's app-private receiver permission) | |
| 7 | EN and FR, dark only, rows at least 64dp | `FrenchScreenshotTest`, lint; item rows: `MainContentTest` | Panel and Import Screen rows are 56dp: confirm that is acceptable |
| 8 | `check.sh full` green | Yes | |

Also unmeasured: a Share Link reaching the Import Screen in under 2 s on a mid-range phone, and check/uncheck feeling instant.

## Interpretations to confirm
- Undo Merge removes the added Items, or the created List (FR-20). After merging into another existing List, that List stays active.
- An empty List cannot be shared.
- Cancelling the Import Screen opened over a half-typed add or edit form returns to the form, but the typed text is lost.

## Lessons / gotchas
- Database writes finish off the main thread: in UI tests wait for the resulting state, not for a side effect such as the panel closing. A slow `setTransactionExecutor` on the test database reproduces such races.
- Robolectric: a dialog with a text field never goes idle at `w411dp-h891dp`; those tests omit the screen size qualifier.
- Robolectric legacy graphics sends taps on the open Lists Panel to the scrim; `MainScreenTest` uses native graphics.
- Running the real `MainActivity` through a Merge stops later Compose tests in the same sandbox going idle (cause not found); `RealShareLinkTest` runs on SDK 34 to have its own.
- Interrupting Gradle can leave an empty entry in the `list-it-nicer-gradle-cache` volume ("Could not read workspace metadata"); removing that one directory fixes it.
- `check.sh` diffs against `develop`, so on `develop` it only sees uncommitted changes; set `CHECK_BASE` to check a range.

## Noticed, not changed
- `app/src/test/screenshots/main_light.png` and `main_dark.png` are still tracked; the light theme was removed.

## Next
- Supervisor: `./scripts/review-emulator.sh`, the items above, then T24 (link tappability in Telegram, Google Messages, WhatsApp).
