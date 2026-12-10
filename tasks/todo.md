# Tasks: list-it-nicer v1

Every task follows CONSTRAINTS.md: test-first, verified with `./scripts/check.sh task` (Docker). Mark `[x]` when done. Plan: `tasks/plan.md`. Spec: `SPEC.md`.

## 1. Foundation
- [x] T1: Baseline and manifest
  - Acceptance: skeleton renamed and building; minSdk decided and set (SPEC says 26, skeleton says 34); the merged manifest has no `INTERNET` permission; the `Greeter` example and `main_*` screenshots are replaced by placeholders for the real app (app name "List It Nicer"); dark-only purple theme in place; `tasks/handoff.md` filled in.
  - Verify: `./dev.sh recordRoborazziDebug` then `./scripts/check.sh full` green.
  - Files: `app/build.gradle.kts`, `AndroidManifest.xml`, `ui/theme/Theme.kt`, `res/values/*`, `tasks/handoff.md`, `CONSTRAINTS.md` (date only)
- [x] T2: Room dependency (approved by the supervisor)
  - Acceptance: Room (runtime, ktx, compiler via ksp) added to `libs.versions.toml` and the module; Hilt provides the database; an empty schema builds.
  - Verify: `./dev.sh assembleDebug` and `./dev.sh testDebugUnitTest`.
  - Files: `gradle/libs.versions.toml`, `app/build.gradle.kts`, `data/` (module only)

## 2. Domain core (pure Kotlin)
- [x] T3: ItemKey
  - Acceptance: NFD, strip marks, lowercase (locale-independent), trim, collapse whitespace; "Crème  Fraîche " equals "creme fraiche"; tested under a Turkish default locale.
  - Verify: `./dev.sh testDebugUnitTest --tests '*ItemKeyTest'`
  - Files: `domain/ItemKey.kt`, its test
- [x] T4: Display order and bulk actions (FR-8, FR-13)
  - Acceptance: Unchecked by Item Order then Checked by Item Order; check, uncheck, check all and uncheck all never change Item Order; moving within the Unchecked sublist maps back to Item Order indices (FR-12), and Checked Items cannot be moved.
  - Verify: unit tests.
  - Files: `domain/Item.kt`, `domain/ItemOrdering.kt`, tests
- [x] T5: Add and edit folding (FR-7, FR-10)
  - Acceptance: duplicate key folds into the existing Item (text, position, checked state kept); the Comment rule (one side, equal kept once, "existing / new"); returns a result saying whether it folded and whether the Item is Checked; blank text rejected; 100-Item cap; case/accent/spacing-only edit of own text is a plain edit; an edit colliding with another key folds into it and removes the edited Item.
  - Verify: unit tests.
  - Files: `domain/ItemFolding.kt`, tests
- [x] T6: Merge (FR-19, FR-20, FR-17 counts)
  - Acceptance: adds absent keys unchecked in link order; existing Items untouched (Checked stays Checked); nothing removed; link-internal duplicates collapse to the first; idempotent; cap respected with a "won't fit" count; summary counts (new, already present, won't fit); undo diff removes exactly the added Items.
  - Verify: unit tests, including an idempotence and a property-style test.
  - Files: `domain/Merge.kt`, tests
- [x] T7: Share Link codec (FR-14, FR-18)
  - Acceptance: `listitnicer://import?v=1&d=<payload>` round-trips Items (text, Comment) in order; no name or checked state in the link; link extraction from arbitrary clipboard text (first occurrence); corrupt, truncated, wrong-scheme and unknown-version links return a typed error; "too long" flag above 3,500 characters; a 100-Item French fixture stays within the expected size.
  - Verify: unit tests.
  - Files: `domain/ShareLink.kt`, tests

## 3. Data layer
- [x] T8: Room schema and repositories (needs T2)
  - Acceptance: lists and items persist (Item Order, checked, Comment); the Active List pointer persists; Panel Order is newest-first until the first manual reorder; the active list is excluded from Panel Order; a List leaving active goes first; clone (FR-5); delete with fallback to the first Panel Order List, and undo restore (FR-6); rename; empty name rejected.
  - Verify: Robolectric tests, including reopening the database.
  - Files: `data/*`, tests
- [x] T9: Repository operations for Items and Merge
  - Acceptance: add, edit, delete, undo-delete, check and uncheck, reorder, bulk actions and applying a Merge (with undo) go through the domain functions inside one transaction.
  - Verify: Robolectric tests.
  - Files: `data/*`, tests

## 4. Items UI
- [x] T10: Main screen with Active List (FR-3, FR-8, FR-9)
  - Acceptance: opens on the Active List; rows at least 64dp, with the whole row tappable; Checked below with strikethrough; Comment as secondary text; check and uncheck feel instant; Add button and an always-visible "Import from clipboard" button (inert until T20).
  - Verify: Roborazzi screenshots (dark).
  - Files: `ui/main/*`, tests
- [x] T11: Add and edit item screens (FR-7, FR-10)
  - Acceptance: text field focused; "+ comment" reveals Comment; "save and add another"; blank rejected; "list full (100 items)"; the fold message appears and says whether the Item is Checked.
  - Verify: Compose tests, screenshots.
  - Files: `ui/item/*`, tests
- [x] T12: Delete with undo, and check/uncheck all (FR-11, FR-13)
  - Acceptance: snackbar undo restores the Item at its position; the two bulk actions reachable from the main screen; Item Order unchanged.
  - Verify: Compose tests.
  - Files: `ui/main/*`, tests
- [x] T13: Empty state (FR-1)
  - Acceptance: with no Lists, an empty state invites creating the first List.
  - Verify: screenshot.
  - Files: `ui/main/*`
- [x] T14: Drag to reorder Unchecked Items (FR-12)
  - Acceptance: drag changes Item Order via the domain mapping; Checked Items are not draggable. Decision on the library vs hand-rolled comes first (ask before adding a dependency).
  - Verify: Compose test.
  - Files: `ui/main/*`, maybe `gradle/libs.versions.toml`

## 5. Lists Panel
- [x] T15: Panel, switching and create (FR-1, FR-2)
  - Acceptance: left panel opens and closes; Active List highlighted and pinned on top; tapping activates; creating makes the new List active; empty name rejected; duplicate names allowed.
  - Verify: Compose tests, screenshots.
  - Files: `ui/panel/*`, tests
- [x] T16: Rename, clone, delete (FR-4, FR-5, FR-6)
  - Acceptance: rename; clone "<name> (copy)" not activated, first in Panel Order; delete asks for confirmation, then offers undo, and falls back correctly.
  - Verify: Compose tests.
  - Files: `ui/panel/*`
- [x] T17: Manual Panel Order (FR-2)
  - Acceptance: dragging non-active Lists reorders them and the manual order persists; the Active List cannot be dragged.
  - Verify: Compose test.
  - Files: `ui/panel/*`

## 6. Sharing
- [x] T18: Share List (FR-14)
  - Acceptance: opens the share sheet with a one-line message and the link alone on the next line; links over 3,500 characters show the warning with share anyway or cancel.
  - Verify: Robolectric test for the intent, screenshot for the dialog.
  - Files: `share/*`, `ui/*`
- [x] T19: Open Share Link intent (FR-15)
  - Acceptance: a `listitnicer://` view intent opens the Import Screen, both cold start and while running (`onNewIntent`).
  - Verify: Robolectric tests.
  - Files: `AndroidManifest.xml`, `MainActivity.kt`, `share/*`
- [x] T20: Import from clipboard (FR-16)
  - Acceptance: reads the clipboard only on button tap; finds the link in surrounding text; otherwise "nothing to import" and no change.
  - Verify: Robolectric test (clipboard never read without a tap).
  - Files: `share/*`, `ui/main/*`
- [x] T21: Import Screen, Merge and Undo (FR-17, FR-18, FR-19, FR-20)
  - Acceptance: target selection (Active List default, another List, or New List pre-filled "Imported list – <date>"); with no Lists, New List is the default; summary counts with the won't-fit count; Merge makes the target active; Cancel changes nothing; invalid-link error; undo removes exactly the added Items (and the created List).
  - Verify: Compose tests, screenshots.
  - Files: `ui/importer/*`, tests

## 7. Polish and verification
- [x] T22: French and strings audit
  - Acceptance: every user-visible string in `values/` and `values-fr/`; the device language switches the UI; no hard-coded text.
  - Verify: lint, a screenshot in French on key screens.
  - Files: `res/values*/strings.xml`
- [ ] T23: Success-criteria pass
  - Acceptance: tick each item of the SPEC's Success Criteria with evidence (tests, screenshots, manifest check); rows at least 64dp; restart and reboot persistence; performance check on opening a link.
  - Verify: `./scripts/check.sh full`. The emulator walk-through is done by the supervisor (`./scripts/review-emulator.sh`).
  - Files: none expected
- [x] T25: Black theme with outlined items (supervisor request, 2026-12-08)
  - Acceptance: black background; each Item is a faint card with a thin outline; no accent colour outside the Lists Panel (errors stay red); the panel keeps its purple.
  - Verify: `ThemeTest`, screenshots.
  - Files: `ui/theme/*`, `ui/main/*`, `ui/panel/*`
- [x] T26: Reliable drag to reorder (supervisor request, 2026-12-09)
  - Acceptance: holding the handle before moving still drags the Item and never opens the row menu; the touch zone is wider than the icon (104dp from the screen edge, the row's full height) without looking different; tapping the rest of the row still toggles.
  - Verify: `MainContentTest`, screenshot `main_item_dragging_after_hold_dark`.
  - Files: `ui/common/DragReorder.kt`, `ui/main/MainContent.kt`
- [x] T27: See-through, blurred background (supervisor request, 2026-12-10)
  - Acceptance: the wallpaper (only the wallpaper, not other apps or home-screen icons) shows through the app, blurred, under black at 20% (80% see-through). Where cross-window blur is off (Android below 12, battery saver, unsupported device) the background falls back to black at 80%. Screen backgrounds and bars are see-through, and Items no longer scroll under the bars. The Lists Panel sheet is frosted glass over the main screen, which blurs while the panel is open (opaque as before below Android 12). Item cards and the list rows in the panel stay opaque.
  - Verify: `ThemeTest`, `WindowGlassTest`, `MainContentTest`, screenshots `main_glass_dark` and `panel_glass_dark`.
  - Files: `res/values/*`, `MainActivity.kt`, `ui/theme/*`, `ui/main/MainScreen.kt`, `ui/main/MainContent.kt`
- [ ] T24: Real-phone link test (PRD §9, owner Jolan)
  - Acceptance: record whether Telegram, Google Messages and WhatsApp make the link tappable; record the decision on whether clipboard import is the fallback or the main path.
  - Verify: manual, on a real phone.
  - Files: `SPEC.md` (Open Questions), `tasks/handoff.md`
