---
title: list-it-nicer
status: final
created: 2026-10-22
updated: 2026-10-22
---

# PRD: list-it-nicer

## 0. Document Purpose

This PRD defines v1 of list-it-nicer for its builder (Jolan) and for the downstream BMad workflows (UX, architecture, epics and stories). Vocabulary is fixed by the Glossary (§3). Features are grouped in §4, with globally numbered FRs. Every drafting assumption has been confirmed with the user; the decision trail is in `.memlog.md`. Technical choices (link format, encoding, platform stack) live in `addendum.md`.

## 1. Vision

list-it-nicer is a simple Android to-do list app built for the moment you actually use a list: standing in a shop with one hand on the cart. Items are big, a single tap checks them off, and checked items get out of the way.

Lists are shared between family members without any account, cloud or server. A Share Link carries the list's contents. When the receiver opens it, list-it-nicer shows a one-tap merge that adds the missing items to their list and never removes anything.

It is a personal app for family and friends, not a commercial product. Groceries is the main scenario, but nothing in the app is grocery-specific.

## 2. Target User

### 2.1 Jobs To Be Done

- **Functional:** while shopping, see what is left to buy and tick items off with one hand, without precision taps.
- **Functional:** collect items from several family members into one list, through the messaging apps the family already uses (Telegram, Google Messages, WhatsApp).
- **Emotional:** trust that a share never wipes out or scrambles my list.
- **Contextual:** keep several lists side by side (weekly groceries, hardware store, holiday packing) and switch between them quickly.

### 2.2 Non-Users (v1)

- People who need real-time collaborative editing or automatic sync.
- Anyone needing grocery-specific tooling (prices, quantities, aisles, recipes).
- iOS and web users.

### 2.3 Key User Journeys

*Names are illustrative.*

- **UJ-1. Claire builds the weekly grocery list.** Claire opens the app; it lands on the Active List, "Groceries". She taps the small Add button, types "Tomatoes", taps "+ comment" to add "for the sauce, ripe ones", saves, and adds a few more Items. She drags "Bread" to the top.
- **UJ-2. Marc does the shopping one-handed.** Marc opens the app in the shop, closes the Lists Panel, and the Active List fills the screen. Each time he grabs something, he taps its row. The Item drops to the bottom with strikethrough text, so the Unchecked Items stay on top. At home he taps *Uncheck all*: every Item is back in Claire's order, ready for next week.
- **UJ-3. Léa adds to the family list from her own phone.** Claire shares "Groceries" through the share sheet into the family chat. Léa taps the Share Link. list-it-nicer opens on the Import Screen: "4 new items, 11 already in your list → *Groceries*". She taps Merge. She adds "Shampoo" and sends the List back. When Claire opens Léa's link, only "Shampoo" is added to her List; her checked states are untouched.
  - **Edge case (likely the common path on WhatsApp):** the link shows as plain, untappable text. Claire long-presses it, taps Copy, then taps *Import from clipboard* on the main screen and gets the same Import Screen.
- **UJ-4. Marc imports into a separate list.** Marc receives a hardware-store list. On the Import Screen he switches the target to *New list*, renames the pre-filled name to "DIY", and merges. "DIY" becomes his Active List.

## 3. Glossary

- **List** — A named collection of Items. A user has zero or more Lists.
- **Active List** — The one List currently shown on the main screen and used as the default Merge Target. Exactly one Active List exists whenever at least one List exists.
- **Lists Panel** — Closeable left panel showing all Lists and used to switch the Active List.
- **Panel Order** — The order of the non-active Lists in the Lists Panel. Newest first until the user reorders it by hand.
- **Item** — An entry in a List: required text, optional Comment, checked state, and a position in the Item Order.
- **Item Order** — The user-defined order of all Items in a List. Checking or unchecking an Item never changes it.
- **Comment** — Optional free text attached to an Item (e.g. "the organic ones").
- **Checked / Unchecked** — An Item's done state. Checked Items are displayed below all Unchecked Items, with strikethrough text.
- **Item Key** — An Item's text normalized for comparison: case-insensitive, accents removed, leading/trailing whitespace trimmed, internal whitespace collapsed. Two Items with the same Item Key are the same Item.
- **Share Link** — A custom-protocol link that encodes a List's Items (text and Comment), but not its name or any other metadata.
- **Import Screen** — The screen opened from a Share Link or from clipboard import. It shows the Merge summary and the Merge Target.
- **Merge** — Adding a Share Link's Items into a Merge Target under the rules in FR-19.
- **Merge Target** — The List receiving a Merge. Defaults to the Active List.

## 4. Features

### 4.1 Lists and navigation

**Description:** The main screen shows the Active List; the Lists Panel slides in from the left to switch between Lists, and closes to give the Active List the whole screen (realizes UJ-2).

#### FR-1: Create List
The user can create a List with a name from the Lists Panel. The new List becomes the Active List.
- An empty name is rejected. Duplicate names are allowed.
- With no Lists at all, the app shows an empty state inviting the user to create the first List.

#### FR-2: Lists Panel
The user can open and close the Lists Panel. It shows every List: the Active List highlighted and pinned on top, then the others in Panel Order.
- Tapping a List makes it the Active List and shows it on the main screen.
- The Active List cannot be dragged. Being active always overrides the Panel Order.
- The user can drag the other Lists to reorder them. That manual Panel Order is kept from then on.
- When a List stops being active, it goes to the first position of the Panel Order, which is displayed just below the new Active List.
- When the panel is closed, the Active List uses the full screen.

#### FR-3: Launch on Active List
The app opens directly on the Active List. The Active List persists across app restarts. Realizes UJ-1, UJ-2.

#### FR-4: Rename List
The user can rename any List. An empty name is rejected.

#### FR-5: Clone List
The user can clone a List. The clone holds copies of all Items (text, Comment, checked state, Item Order) under the name "<name> (copy)". The clone does not become active; it goes to the first position of the Panel Order.

#### FR-6: Delete List
The user can delete a List after a confirmation, then undo it from a snackbar.
- If the Active List is deleted, the first List in the Panel Order becomes active. With no Lists left, the empty state shows.

### 4.2 Items

**Description:** Items are rendered as large rows; tapping anywhere on a row toggles Checked. The display is always: Unchecked Items in Item Order, then Checked Items in Item Order. Checking moves an Item to the bottom visually, and unchecking puts it back exactly where it was, so the user's ordering survives every shopping trip. Realizes UJ-1, UJ-2.

#### FR-7: Add Item
The user taps a small Add button, which opens an add-item screen focused on a required text field. An optional Comment field is hidden behind a "+ comment" link.
- The new Item is Unchecked and is placed at the end of the Item Order.
- Empty or whitespace-only text is rejected.
- A List holds at most 100 Items. When it is full, adding is refused with a "list full (100 items)" message.
- The screen offers "save and add another".
- If the List already contains an Item with the same Item Key, no new Item is created; the entry is folded into the existing Item:
  - The existing Item keeps its text, position and checked state. A Checked Item stays Checked.
  - Comments: if only one side has a Comment, that Comment is kept. If both have the same Comment (compared like an Item Key), it is kept once. Otherwise the result is "<existing Comment> / <new Comment>".
  - The app briefly tells the user the entry was merged into the existing Item, and whether that Item is Checked.
  - This rule applies only to Items added or edited by hand. Merges from a Share Link follow FR-19.

#### FR-8: Check / Uncheck Item
The user toggles an Item by tapping anywhere on its row.
- A Checked Item is displayed below all Unchecked Items, with strikethrough text.
- An Item that is unchecked again returns to its position in the Item Order.
- The tap target is the full row; rows are large enough for reliable one-handed use (see §7).

#### FR-9: Show Comment
An Item's Comment, when present, is shown on its row as secondary text, without opening the Item.

#### FR-10: Edit Item
The user can edit an Item's text and Comment.
- Changing only case, accents or spacing of an Item's own text is a plain edit.
- If the new text matches the Item Key of another Item, the edited Item is folded into that other Item under the FR-7 rules, and the edited Item disappears.

#### FR-11: Delete Item
The user can delete an Item, then undo it from a snackbar.

#### FR-12: Reorder Items
The user can drag Unchecked Items to change the Item Order. Checked Items cannot be dragged.

#### FR-13: Check all / Uncheck all
The user can check every Item or uncheck every Item of the Active List in one action. Neither action changes the Item Order, so *Uncheck all* restores the List exactly as the user arranged it.

### 4.3 Sharing and Merge

**Description:** Sharing never needs a server. The sender creates a Share Link and hands it to any app through the Android share sheet. The receiver opens the link, or uses clipboard import, and gets the Import Screen. A Merge only adds Items; the Merge Target stays the source of truth for everything it already holds. Realizes UJ-3, UJ-4.

#### FR-14: Share List
The user can share a List. The app builds a Share Link containing every Item's text and Comment, in Item Order, and opens the Android share sheet with a one-line message followed by the link.
- The Share Link contains no list name, checked state or other metadata.
- A 30-Item List with short Comments produces a link that Telegram, Google Messages and WhatsApp transmit intact, whether or not they make it tappable (see addendum for the size budget).
- If the Share Link is longer than 3,500 characters, the app warns that some messaging apps (Telegram: 4,096 characters per message) may cut it, and lets the user share anyway or cancel.

#### FR-15: Open Share Link
Tapping a Share Link anywhere on the device opens list-it-nicer on the Import Screen. This works whether the app was already running or not.

#### FR-16: Import from clipboard
An *Import from clipboard* button is always visible on the main screen. When tapped, if the clipboard text contains a Share Link, the Import Screen opens exactly as in FR-15. Otherwise a "nothing to import" message shows and nothing changes. The app reads the clipboard only when this button is tapped.

#### FR-17: Import Screen
The Import Screen shows the Merge Target (the Active List by default), a summary ("N new items, M already in the list"), a Merge button and a Cancel button.
- The user can switch the Merge Target to any other List, or to a new List whose name is pre-filled with "Imported list – <date>" and is editable.
- With no Lists at all, *New List* is the default.
- After Merge, the Merge Target becomes the Active List and is shown on the main screen.
- Cancel changes nothing and returns to the previous screen (or the Active List if the app was opened by the link).

#### FR-18: Invalid Share Link
A corrupt, truncated or unsupported Share Link shows a clear error and changes nothing.

#### FR-19: Merge rules
Merging adds to the Merge Target every Share Link Item whose Item Key is not already present.
- Added Items are Unchecked, keep their text and Comment, and are appended to the end of the Item Order in Share Link order.
- Items already present (same Item Key) are left untouched: text, Comment, checked state and position stay as they are. A Checked Item stays Checked even though the sender listed it.
- Nothing is ever removed from the Merge Target. As a result, an Item deleted on one phone comes back if a List that still contains it is shared back. This is intended, not a bug.
- Duplicate Item Keys inside one Share Link are collapsed to the first occurrence.
- Merging the same Share Link twice adds nothing the second time.
- The 100-Item limit (FR-7) applies: Items are added in Share Link order until the Merge Target is full. The Import Screen shows beforehand how many Items will not fit.

#### FR-20: Undo Merge
After a Merge, a snackbar offers Undo, which removes exactly the Items the Merge added (and the List, if the Merge created one). Changes made to other Items in the meantime are kept.

## 5. Non-Goals (Explicit)

- No backend, account, cloud sync or web page of any kind.
- No real-time or automatic sync. Sharing is always a deliberate send and Merge.
- No propagation of checked state or deletions through sharing.
- No grocery-specific features: quantities, prices, categories, aisles or recipes.
- No backup or restore in v1. Losing the phone means losing its Lists, which is accepted.
- No iOS, web or tablet-optimized layout.
- No Play Store monetization.

## 6. MVP Scope

### 6.1 In Scope
Everything in §4: Lists, the Lists Panel with manual ordering, Items with Comments, check/uncheck/reorder/bulk actions, Share Link, clipboard import, the Import Screen and Merge, and undo. Dark Material theme with purple accents, in English and French.

### 6.2 Out of Scope for MVP
- **Voice input** to add Items with Android voice control. This is a v2 candidate.
- **Backup/export to file.** Deferred to v2 if data loss becomes a real pain.
- **Light theme.**

## 7. Cross-Cutting Requirements

- **Offline by design:** the app works fully without a network and requests no internet permission.
- **Persistence:** all Lists, Items, Item Order, Panel Order and the Active List survive app restarts and device reboots.
- **One-handed use:** the full Item row is the tap target, with a minimum row height well above the Material minimum touch target (indicatively 64dp or more). The text stays readable at arm's length.
- **Look:** lean Material design, dark theme only, purple accent color. No decorative clutter.
- **Language:** the UI is in English and French and follows the device language.
- **Performance:** check/uncheck feels instant. Opening a Share Link reaches the Import Screen in under 2 seconds on a mid-range phone.
- **Privacy:** List contents leave the device only inside Share Links the user deliberately sends. The clipboard is read only on an explicit user action.

## 8. Success Metrics

- **SM-1:** The family uses list-it-nicer for weekly groceries for two months without falling back to another tool. Validates FR-7 to FR-13.
- **SM-2:** A family member who has never seen the app completes a share round trip (UJ-3), by link or by clipboard, without help. Validates FR-14 to FR-19.
- **SM-C1 (counter-metric):** the number of features. Every addition must protect the one-tap shopping screen. Counterbalances SM-1.

## 9. Open Questions

1. **Link clickability (accepted risk):** test early whether Telegram, Google Messages and WhatsApp make `listitnicer://` links tappable. The outcome decides whether clipboard import is the fallback or the main path. Owner: Jolan. Revisit: first working build.
