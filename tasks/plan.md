# Plan: list-it-nicer v1

Source of truth: `SPEC.md` (FR ids refer to the PRD). Vertical slices; each leaves the app buildable and tested in Docker.

## Dependency graph
```
Foundation (skeleton applied, baseline green, minSdk, manifest)
    └── Domain core (pure Kotlin, TDD): ItemKey, display order, fold, merge, ShareLink codec
         └── Data layer (Room): lists, items, active list, Panel Order
              ├── Lists + Items UI (main screen, add/edit, check, reorder, bulk)
              │    └── Lists Panel (switch, create, rename, clone, delete, reorder)
              └── Sharing: share sheet, intent filter, clipboard, Import Screen, Merge, Undo
                        (needs domain + data; UI part needs the main screen)
                   └── Polish: EN/FR, theme, empty states, real-phone link test
```
Domain core and the codec have no Android dependency, so they come first and can be tested without an emulator. Sharing UI waits for the main screen, but its domain work (Merge, codec) does not.

## Build order and checkpoints
1. **Foundation**: baseline green, minSdk decided, `INTERNET` absent, Room and Hilt wired. *Checkpoint: `./scripts/check.sh full` green on the renamed skeleton, and screenshots re-recorded.*
2. **Domain core**: ItemKey, display ordering, add/edit folding, Merge, Undo-merge diff, Share Link codec (all pure). *Checkpoint: `domain/` ≥ 90% coverage, every FR-7, FR-10, FR-14 (size threshold), FR-18 and FR-19 rule has a test.*
3. **Data layer**: Room schema, repositories, active-list pointer, Panel Order rules, clone, delete-with-fallback. *Checkpoint: Robolectric tests show data surviving a DB reopen, plus the Panel Order and fallback rules.*
4. **Items UI**: main screen on the Active List, large rows, check/uncheck, comments, add and edit screens, delete with undo, reorder, check/uncheck all, 100-item cap. *Checkpoint: screenshots show the display rule working (supervisor confirms in the emulator). This is the first thing you can use.*
5. **Lists Panel**: panel, create, rename, clone, delete with undo, switching, manual order, empty state. *Checkpoint: screenshots and Compose tests for UJ-1 and UJ-2; supervisor walks them in the emulator.*
6. **Sharing**: share sheet with the 3,500-char warning, `listitnicer://` intent filter, clipboard import, Import Screen, Merge, Undo Merge, invalid-link error. *Checkpoint: Robolectric and Compose tests for UJ-3 and UJ-4; supervisor does the emulator round trip with an `adb` view intent and a generated link.*
7. **Polish and verification**: French strings, theme, a final success-criteria pass, manifest check, install on a real phone and test link clickability in Telegram, Google Messages and WhatsApp (PRD §9). *Checkpoint: every item in the SPEC's Success Criteria ticked.*

## Decisions needed before they block work
- **Reorder:** decided, hand-rolled with Compose `pointerInput` plus `LazyColumn` (no dependency). Room was approved too.
- **minSdk:** 26, set in T1 (the emulator still runs API 34).
- **Room schema:** a first-release schema, so it can still change freely. Ask me before any change after it ships.

## Risks
- **Custom-scheme links may not be tappable in WhatsApp, Gmail or Signal** (PRD §9). Mitigation: clipboard import is in v1 and the share text puts the link alone on its own line. Test early, at the end of step 6 on a real phone.
- **Drag-to-reorder in Compose is fiddly**, especially with Checked Items pinned at the bottom and not draggable. Mitigation: its own task (T14), and the display ordering rule stays in `domain/` and is unit-tested, so the UI only reports from/to positions in the Unchecked sublist.
- **Item Order versus display order drift.** Mitigation: store one Item Order index per Item. Display is derived (Unchecked, then Checked, each by index). Drag maps positions within the Unchecked sublist back to Item Order indices in `domain/`.
- **Merge and fold edge cases** (cap, duplicates, idempotence, Checked untouched). Mitigation: exhaustive domain tests written first (TDD).
- **Share link size.** The 100-Item cap and the 3,500-char warning bound it. Test the encoded size with a 100-Item French fixture.
- **Intent handling when the app is already running** (FR-15). Mitigation: handle both `onCreate` and `onNewIntent`, and cover it in a Robolectric test.
- **UX stubs are empty**, so screen details are inferred. Mitigation: show screenshots at step 4 and 5 checkpoints and adjust before building sharing UI.
- **Skeleton assumes Docker plus /dev/kvm for the emulator.** Mitigation: verify early (T1).
