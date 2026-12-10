# Spec: list-it-nicer

Translated from the BMAD artifacts in `_bmad-output/planning-artifacts/` (PRD `prd-list-it-nicer-2026-10-22`, its addendum, and the empty UX stubs). FR ids below are the PRD's, so each requirement traces back to the PRD. Where this spec and the PRD differ, the PRD wins until this spec is amended.

## Objective

An Android to-do list app for use in a shop with one hand on the cart. Items are big rows, one tap checks them off, and checked items sink to the bottom with strikethrough. Lists are shared with family through a **Share Link** (`listitnicer://`) that carries the items. The receiver gets a one-tap **Merge** that only adds missing items and never removes anything. There is no account, cloud or server. It is a personal app for family and friends, not a commercial product.

**Users:** Jolan and family (Telegram, Google Messages and WhatsApp users). Groceries is the main scenario, but nothing in the app is grocery-specific.

**Non-users (v1):** people who need real-time sync, grocery tooling (prices, quantities, aisles), iOS or web.

**Success:**
- SM-1: the family uses it for weekly groceries for two months without falling back to another tool.
- SM-2: a first-time family member completes a share round trip (link or clipboard) unaided.
- SM-C1: every new feature must protect the one-tap shopping screen.

## Assumptions (correct me now or I proceed)

1. Native Android, Kotlin, Jetpack Compose, Material 3 (PRD addendum). The addendum marks these as "suggestions", so I treat them as the default.
2. The project starts from your `~/Projects/android-skeleton` template (Docker via `./dev.sh`, `CONSTRAINTS.md`, Hilt, Roborazzi, Kover, ktlint, `tasks/`). Applied (package `app.listitnicer`).
3. Storage is Room. The PRD allows Room or DataStore, and Room fits ordered lists with relations.
4. minSdk 26 (Android 8), targetSdk is the current stable one. This is my pick; the PRD says nothing.
5. Application id `app.listitnicer` (placeholder).
6. The UX docs (`DESIGN.md`, `EXPERIENCE.md`) are empty stubs, so the screen layouts below are inferred from the PRD and need your review.
7. The PRD defines no list size cap, so I put no limit on the number of Lists. Only Items are capped, at 100 per List.

## Tech Stack

- Kotlin, Jetpack Compose, Material 3 (dark scheme only: black and grey over the blurred wallpaper, purple in the Lists Panel only), Hilt, Gradle Kotlin DSL with version catalog (`gradle/libs.versions.toml`), as in the skeleton.
- Room for persistence. Kotlinx serialization, or hand-rolled JSON, for the Share Link payload. `java.util.zip` Deflater/Inflater and `java.util.Base64` (URL-safe, no padding) for compression and encoding, so no extra dependency is needed.
- Drag-to-reorder: a Compose reorderable-list library or a hand-rolled one. Needs your approval (see Open Questions).
- Test: JUnit, Robolectric, Roborazzi (screenshots), Kover (coverage).
- **No `INTERNET` permission**, and no other permission.

## Commands

(From the applied skeleton.)

```
Build debug APK:   ./dev.sh assembleDebug
Unit tests:        ./dev.sh testDebugUnitTest
Format:            ./dev.sh ktlintFormat
Lint:              ./dev.sh lintDebug
Screenshots:       ./dev.sh recordRoborazziDebug   |   ./dev.sh verifyRoborazziDebug
Quality gate:      ./scripts/check.sh fast | task | full
Emulator (human review only, not in the quality gate): ./scripts/review-emulator.sh
```

## Project Structure

```
app/src/main/java/<pkg>/
  domain/     Pure Kotlin, no Android imports: ItemKey, merge rules, display ordering,
              duplicate folding, ShareLink codec (encode/decode/validate)
  data/       Room entities, DAOs, repositories (List, Item, active-list pointer, Panel Order)
  ui/         Compose screens + ViewModels: main list, Lists Panel, add/edit item,
              Import Screen, empty state
  ui/theme/   Black Material theme, see-through over the blurred wallpaper; purple accent for the Lists Panel
  share/      Android glue: share sheet, intent-filter handling, clipboard read
app/src/main/res/values{,-fr}/strings.xml     English + French
app/src/test/                                 unit, Robolectric, screenshot tests
_bmad/, _bmad-output/                         BMAD artifacts (kept as history, not edited)
SPEC.md, CONSTRAINTS.md, tasks/               spec, quality bar, plan and todo
```

## Features (traceable to PRD FRs)

### Lists and navigation
- **FR-1 Create List:** named from the Lists Panel, becomes the Active List. Empty name rejected, duplicate names allowed. With no Lists, an empty state invites creating the first one.
- **FR-2 Lists Panel:** closeable left panel. The Active List is highlighted, pinned on top and not draggable. Other Lists follow in **Panel Order**: newest first until the user drags to reorder, then that manual order is kept. A List that stops being active goes to the first Panel Order slot. Tapping a List activates it. Closed panel means full-screen Active List.
- **FR-3 Launch on Active List:** the app opens on the Active List, persisted across restarts.
- **FR-4 Rename List:** any List. Empty name rejected.
- **FR-5 Clone List:** copies all Items (text, Comment, checked state, Item Order) as "<name> (copy)". The clone is not activated and goes to the first Panel Order slot.
- **FR-6 Delete List:** confirmation, then undo from a snackbar. If the Active List is deleted, the first List in Panel Order becomes active. With no Lists left, the empty state shows.

### Items
- **Display rule:** Unchecked Items in Item Order, then Checked Items in Item Order. The stored Item Order never changes when checking or unchecking.
- **FR-7 Add Item:** a small Add button opens an add-item screen focused on a required text field, with an optional Comment behind "+ comment" and "save and add another". New Items are unchecked and go at the end of the Item Order. Empty or whitespace-only text is rejected. Maximum 100 Items per List ("list full (100 items)"). If the Item Key already exists, the entry folds into the existing Item: it keeps its text, position and checked state. Comments: only one side present means keep that one, equal comments (compared by Item Key) are kept once, otherwise "existing / new". A brief message tells the user and says whether the Item is checked.
- **FR-8 Check/Uncheck:** the whole row is the tap target, with a row height of at least 64dp. Checked means strikethrough and displayed at the bottom.
- **FR-9 Show Comment:** secondary text on the row.
- **FR-10 Edit Item:** text and Comment. A change of only case, accents or spacing in the Item's own text is a plain edit. If the new text collides with another Item's key, fold into that Item (FR-7 rules) and the edited Item disappears.
- **FR-11 Delete Item:** with an undo snackbar.
- **FR-12 Reorder:** drag Unchecked Items only. Checked Items are not draggable.
- **FR-13 Check all / Uncheck all:** on the Active List, with no Item Order change.

### Sharing and Merge
- **FR-14 Share List:** build a Share Link of every Item's text and Comment in Item Order, no name or checked state, and open the Android share sheet with a one-line message followed by the link on its own line. If the link is longer than 3,500 characters, warn (Telegram cuts at 4,096) and offer share anyway or cancel.
- **FR-15 Open Share Link:** tapping a `listitnicer://` link anywhere opens the app on the Import Screen, whether it was running or not.
- **FR-16 Import from clipboard:** an always-visible button on the main screen. The clipboard is read only on tap. It finds the first `listitnicer://` occurrence in the text, ignoring the rest. If there is none, it shows "nothing to import" and changes nothing.
- **FR-17 Import Screen:** shows the Merge Target (default Active List), a summary ("N new items, M already in the list") and the count of Items that will not fit. It has Merge and Cancel. The target can be another List or a new List, with the name pre-filled "Imported list – <date>" and editable. With no Lists, New List is the default. After Merge the target becomes the Active List. Cancel changes nothing.
- **FR-18 Invalid Share Link:** a corrupt, truncated or unsupported-version link shows a clear error and changes nothing.
- **FR-19 Merge rules:** add every link Item whose Item Key is absent, unchecked, appended in link order. Existing Items are untouched, so a Checked Item stays Checked. Nothing is ever removed. Duplicate keys inside the link collapse to the first. Merging the same link twice adds nothing the second time. The 100-Item cap applies, with Items added in link order until full.
- **FR-20 Undo Merge:** a snackbar undo removes exactly the Items the Merge added, and the List if the Merge created it. Other changes are kept.

### Cross-cutting
- Fully offline, with persistence of Lists, Items, Item Order, Panel Order and the Active List across restarts and reboots.
- UI in English and French, following the device language. Dark theme only.
- Check/uncheck feels instant. A Share Link reaches the Import Screen in under 2 s on a mid-range phone.
- The clipboard is read only on an explicit tap, and content leaves the device only in links the user sends.

### Key technical definitions
- **Item Key:** NFD normalize, strip combining marks, lowercase (locale-independent), trim, collapse whitespace runs to one space. "Crème  Fraîche " and "creme fraiche" give the same key.
- **Share Link format** (the addendum's suggestion, for confirmation): `listitnicer://import?v=1&d=<payload>`, where the payload is compact JSON `[{"t":"...","c":"..."}]`, deflated, then base64url. `v` is the format version, and unknown versions are rejected under FR-18. Expected size is 15–20 characters per Item, so 30 Items is about 375–565 characters and 100 Items about 1,500–2,000.

## Code Style

Kotlin official style, ktlint_official, max line 120. Domain logic is pure and unit-testable. UI state is hoisted into ViewModels, and domain functions take values and return values. Example:

```kotlin
object ItemKey {
    private val combiningMarks = Regex("\\p{Mn}+")
    private val whitespace = Regex("\\s+")

    fun of(text: String): String =
        Normalizer.normalize(text, Normalizer.Form.NFD)
            .replace(combiningMarks, "")
            .lowercase(Locale.ROOT)
            .trim()
            .replace(whitespace, " ")
}
```

Conventions: no `TODO`s or suppressions (`@Suppress`, lint baselines, Kover excludes), no empty `catch`, user-visible strings only in `strings.xml` (EN and FR).

## Testing Strategy

Test-first for every behaviour change: failing test, see it fail, implement, green, refactor. Bug fixes start with a reproducing test.

| Level | Covers | Tooling |
|---|---|---|
| Unit (`domain/`) | Item Key, display ordering, add-fold and edit-fold, Merge rules (cap, duplicates, idempotence, checked untouched), undo-merge diff, Share Link round trip, truncated/corrupt/unknown-version links, 3,500-char warning threshold, clipboard link extraction | JUnit |
| Integration (`data/`) | Room persistence, Panel Order rules (active override, leaving-active goes first), delete-active fallback, clone | Robolectric |
| UI | Check/uncheck, reorder, Lists Panel, Import Screen states, empty state | Compose tests + Roborazzi, dark theme, EN and FR where text changes |
| Manual | Link clickability in Telegram, Google Messages and WhatsApp (PRD open question), and one-handed feel | Emulator (`./dev.sh emulator`) and a real phone |

Coverage (from the skeleton's `CONSTRAINTS.md`): at least 90% on `domain/`, and at least 80% on changed lines. Every UI task has Roborazzi screenshots; the supervisor reviews in the emulator (`./scripts/review-emulator.sh`) at their own pace.

## Boundaries

- **Always:** read `CONSTRAINTS.md` first, test first, run everything through Docker, keep `domain/` free of Android imports, keep all strings in EN and FR, keep Merge additive-only.
- **Ask first:** adding any dependency (including a reorder library), Room schema changes after the first release, any new permission, Docker or CI changes, changes to the Share Link format once `v=1` links are in the wild, any feature outside the PRD.
- **Never:** request `INTERNET` or any network access, read the clipboard without a user tap, propagate checked state or deletions through sharing, weaken `CONSTRAINTS.md` or delete/skip tests to get green, commit secrets, `git push`, run `scripts/release.sh`, add attribution trailers to commits or PRs (per the skeleton's `CLAUDE.md`), edit `_bmad/` tooling.

## Success Criteria

1. A user can create Lists, add, edit, delete, reorder, check and uncheck Items, and the display rule holds (Unchecked first, then Checked, Item Order preserved through check/uncheck and Uncheck all).
2. Share, then open the link on a second device (or the emulator): the Import Screen shows correct "N new / M existing / K won't fit" counts, and Merge adds exactly the missing Items.
3. Merging the same link twice is a no-op. A Checked Item stays Checked after a Merge. Undo Merge restores the prior state exactly.
4. The clipboard import path produces the same Import Screen. Corrupt or unsupported links show an error and change nothing.
5. Data survives an app restart and a reboot, including the Active List and Panel Order.
6. The app has no `INTERNET` permission (checked in the merged manifest).
7. UI is EN and FR, dark only, and rows are at least 64dp.
8. `./scripts/check.sh full` is green.

## Suggested build order (if you approve; detail goes in `tasks/plan.md`)

I judged this a single capability, not a bundle needing a capability map, since sharing depends on lists and items and none ships alone. Rough order:

1. Skeleton applied (done), then domain (Item Key, ordering, fold, merge) and the Share Link codec as pure logic.
2. Room persistence, then Lists and Items UI, then the Lists Panel.
3. Share, intent filter, clipboard import, Import Screen, Merge and Undo.
4. EN/FR polish, link-clickability test on a real phone.

## Open Questions

1. ~~Skeleton~~ — resolved: applied from `android-skeleton`.
2. **UX stubs:** `DESIGN.md` and `EXPERIENCE.md` are empty. Is the layout inferred above fine, or do you want to fill them in first (for example Add button placement, Panel gestures)?
3. **Reorder library:** approve a third-party reorderable-list library, or hand-roll drag-and-drop?
4. **Package id and minSdk:** confirm `app.listitnicer` and minSdk 26, or give your own.
5. **Link clickability** (PRD §9, owner Jolan): test at the first working build whether Telegram, Google Messages and WhatsApp linkify `listitnicer://`. The result decides whether clipboard import is the fallback or the main path.
6. **PRD ambiguity, FR-2:** the PRD says "newest first" for Panel Order, and the memlog also says dragging switches to manual order. I read that as one rule. Confirm.
