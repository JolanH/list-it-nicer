# PRD Quality Review — list-it-nicer

## Overall verdict
This is a lean, honest, well-shaped hobby PRD. The thesis (one-handed shopping plus a serverless share that only adds) is clear, the vision is specific, and the Glossary is tight enough for downstream work. The weak spot is done-ness in the ordering and merge rules. Item order across check, uncheck, Uncheck all and reorder is underdefined, so the manual order from UJ-1 cannot survive the weekly loop in UJ-2. The state after a Merge (which List is active, what the screen shows) is never stated. Some consequences of the deliberate target-wins and no-deletion-propagation choices are not written down. Each fix is a sentence or two, but several of them will block story acceptance criteria if left as they are.

## Decision-readiness — adequate

The PRD states its big decisions as decisions. These include no server (§5), a custom-protocol link with clipboard fallback (§9, addendum "Share Link transport"), target wins on Merge (§4.3 description: "the Merge Target stays the source of truth"), and no backup ("Losing the phone means losing its Lists, which is accepted", §5). The addendum records the rejected https App Link and why it was rejected. That is the right level of trade-off disclosure for these stakes.

What's missing is the cost side of two deliberate choices, written where a reader of the PRD would see it. First, target wins also applies to *checked* state. A family member's request for an Item the receiver already has Checked is counted as "already in the list" and stays Checked. In practice the request is silently swallowed. FR-7 makes the same choice for manual adds ("A Checked Item stays Checked"). Second, since deletions never propagate (§5), an Item deleted on one phone comes back on the next round-trip share. Neither consequence is wrong, but a reader pushing back on "trust that a share never wipes out or scrambles my list" (§2.1) would not find them acknowledged.

### Findings
- **medium** Target-wins swallows requests for Checked Items, unacknowledged (§4.3 FR-19, FR-17, FR-7) — If the receiver's matching Item is Checked, an incoming Item stays Checked and is counted in "M already in the list". The sender believes the Item is now on the list to buy. FR-7 has the same effect for a manual add. *Fix:* Add one sentence acknowledging this consequence. Consider having the FR-17 summary separate "already in the list (K checked)". The user may also want to revisit the rule for incoming Items whose target match is Checked; the decision stays theirs.
- **medium** Deleted Items resurrect on round-trip shares, unacknowledged (§5 "No propagation of … deletions", FR-14, FR-19) — FR-14 shares "every Item", Checked ones included. In UJ-3-style back-and-forth, any Item one person deleted (or never wanted) comes back from the other's link. *Fix:* State this as an accepted consequence in §5 or §9. Optionally decide whether Checked Items are included in a Share Link at all; this is not stated as a choice today.

## Substance over theater — strong

Nothing reads as furniture. The vision ("standing in a shop with one hand on the cart") is specific to this product. The four UJs each drive concrete FRs. The JTBD in §2.1 map to FR-8 and §7 (one-handed use), FR-14 to FR-19 (collecting from family), FR-19's no-removal rule (trust) and FR-2 (several Lists). The NFRs in §7 are product-specific: no internet permission, a 64dp row height, 2 s to reach the Import Screen. There's no differentiation section and none is needed.

### Findings
- **low** Two §7 bounds are adjectives (§7 Performance, One-handed use) — "check/uncheck feels instant" and "readable at arm's length" have no bound. *Fix:* For example, "the row visibly moves within 100 ms of the tap" and "Item text at least 18sp at default font scale".

## Strategic coherence — strong

The thesis is coherent. The app is optimized for using a list in the shop, and lists are shared without infrastructure through an additive Merge. Features follow from it, and the scope stays lean (§5 removes grocery tooling even though groceries is the main scenario). SM-1 validates the in-shop thesis, SM-2 validates the sharing thesis, and SM-C1 names a counter-metric. The MVP is clearly of the experience kind.

### Findings
- **low** SM coverage and counter-metric are soft (§8) — SM-1 cites FR-7 to FR-13 and skips FR-1 to FR-6, which UJ-1 and UJ-2 depend on. SM-2 cites FR-14 to FR-19 and omits FR-20. SM-C1 "the number of features" has no threshold or review moment, so it works as a principle rather than a metric. *Fix:* Widen the FR ranges. Phrase SM-C1 as a check, for example "every new feature must leave UJ-2 at zero extra taps".

## Done-ness clarity — thin

Most FRs have testable consequences: FR-1 empty-name rejection, FR-17 Cancel, FR-19's six bullets, FR-14's 30-Item size case. The weak area is where rules interact, which is exactly where story acceptance criteria will be written.

**Ordering.** FR-7, FR-8, FR-12, FR-13 and FR-19 each define a placement rule for Unchecked Items, but nobody defines (a) the order *within* the Checked block, (b) whether Checked Items can be dragged, or (c) what order Check all and Uncheck all produce. The UJ-1 and UJ-2 loop shows the gap. Claire drags "Bread" to the top (FR-12). Marc checks Items in shop order, and per FR-8 each one drops to the Checked block. At home he taps *Uncheck all* (FR-13). FR-8 says "An Item that is unchecked again returns to the end of the Unchecked Items". Applied one Item at a time to an Uncheck all, that makes the new order whatever the Checked block's order was, which is undefined. Applied as written, Claire's manual order does not survive one shopping trip. Two engineers would build two different behaviors here.

**Post-Merge state.** FR-17 and FR-20 never say where the user lands after Merge. They also don't say whether a List created by the Merge (UJ-4 "DIY", or FR-17 "With no Lists at all, New List is the default") becomes the Active List. The Glossary invariant "Exactly one Active List exists whenever at least one List exists" forces an answer for the no-Lists case, but the PRD doesn't give one.

**Edit fold.** FR-10 "The same rules as FR-7 apply" is ambiguous in two ways. Read literally, changing "tomatoes" to "Tomatoes" collides with the Item's own Item Key and turns into a no-op fold. And if an edit makes Item A match Item B, it's unclear which Item survives and where. FR-7's wording ("The existing Item keeps its text, position…") implies A is deleted, which the user may not expect.

### Findings
- **high** Item order across check / uncheck / Uncheck all / reorder is undefined (§4.2 FR-8, FR-12, FR-13; UJ-1 to UJ-2) — There is no rule for order inside the Checked block, whether Checked Items can be dragged, or the result of Check all and Uncheck all. Taken literally, the "end of the Unchecked Items" rule wipes out the FR-12 manual order after every shopping trip. *Fix:* Add an ordering rule set: (1) the Checked block order (for example, most recently checked at the top of the Checked block); (2) Checked Items cannot be dragged; (3) Check all and Uncheck all keep the current relative order. Also state whether a manual position is remembered when an Item is checked. If it isn't, say so as a deliberate trade-off.
- **high** State after Merge is unspecified (§4.3 FR-17, FR-20; UJ-3, UJ-4) — The PRD doesn't say which screen shows after Merge or Cancel, whether a newly created Merge Target becomes the Active List, or where it sits in the Lists Panel. *Fix:* Add a bullet to FR-17, for example: "After Merge the app shows the Merge Target as the Active List. A List created by the Merge is added at the top of the Lists Panel order (FR-2). Cancel returns to the previous screen, or to the Active List if the app was launched by the link."
- **medium** FR-10 edit-collision semantics unclear (§4.2 FR-10, FR-7) — "The same rules as FR-7 apply" doesn't exclude the Item being edited from the key check, and it doesn't define what happens to the edited Item when it folds into another one. *Fix:* State it explicitly: "The key check ignores the Item being edited. If the edited text matches another Item, the edited Item is removed and its Comment is folded into the other Item per FR-7, with an undo snackbar." Or reject the edit with a message. Pick one.
- **medium** Undo Merge restores a whole-List snapshot (§4.3 FR-20) — "restores the Merge Target to its state before the Merge" would also revert any check or edit made while the snackbar is still showing. *Fix:* Change it to "removes the Items added by the Merge (and the List it created)". That's equivalent if nothing else changed and safe if something did.
- **medium** Share size limit has no behavior beyond the happy case (§4.3 FR-14; addendum size budget) — "the major messaging apps transmit intact" can't be tested, because no apps are named and nothing says what happens to a 120-Item List or long Comments past the roughly 2,000-character budget. *Fix:* Name the apps under test (see §9). Add a bullet saying what happens over budget: warn, still share, or block.
- **low** Smaller unspecified edges (§4.3 FR-14, FR-17, FR-19) — The PRD doesn't cover sharing an empty List, whether Merge stays enabled when N = 0, or whether the FR-17 summary is recalculated when the Merge Target is switched. *Fix:* One bullet each, or fold them into story ACs.

## Scope honesty — adequate

Non-Goals (§5) does real work: it covers no sync, no propagation of checked state or deletions, no grocery tooling, and no backup, with the risk spelled out. §6.2 separates deferred items from non-goals. Open-items density is very low (1 Open Question, 6 Assumptions), which suits the stakes.

Two issues. The `[ASSUMPTION]` tags are stale. The memlog records all six as confirmed by the user ("Assumptions 1,2,3,6,7,8 confirmed"), yet the PRD still tags them inline and in §10, so downstream work will treat confirmed decisions as tentative. And the main path of UJ-3 ("Léa taps the Share Link" inside WhatsApp) assumes something the addendum names as a known risk: WhatsApp may not linkify custom schemes. The edge case may well be the main path.

### Findings
- **medium** UJ-3 main path contradicts the documented link risk; clipboard path under-specified (§2.3 UJ-3, §4.3 FR-15, FR-16, FR-14; addendum "Known risk") — If WhatsApp shows the link as plain text, SM-2 ("without help") depends on the receiver finding *Import from clipboard*. FR-16 doesn't say where that action lives, and FR-14's "one-line message" doesn't say it should tell the receiver what to do. FR-15 "Tapping a Share Link anywhere on the device" also overstates what the app controls. *Fix:* Say where *Import from clipboard* is reachable (for example, the Lists Panel and the empty state). Say the share message tells the receiver how to import if the link isn't clickable. Reword FR-15 to "in any app that makes the link tappable".
- **low** Confirmed assumptions are still tagged as assumptions (§4.1 FR-5, FR-6; §4.2 FR-7, FR-9; §7; §10) — The memlog shows all six were confirmed. *Fix:* Remove the inline tags and either empty §10 or relabel it "Confirmed defaults".

## Downstream usability — adequate

The Glossary is good and mostly used consistently: List, Active List, Item Key, Merge Target and Share Link all keep the same capitalization and meaning across the FRs. The IDs are contiguous (FR-1 to FR-20, UJ-1 to UJ-4, SM-1, SM-2, SM-C1), and the four UJs each have a named protagonist. The addendum separates technical suggestions from requirements cleanly. The issues that hurt UX and stories most are the ordering and post-Merge gaps above. Below that, there are two places where a section read on its own misleads.

### Findings
- **medium** §4.1 description contradicts FR-2 on panel order (§4.1 Description vs FR-2) — The description says "The other Lists follow, newest first" with no mention of manual reordering. FR-2 says that after the first drag the panel keeps the manual order. A UX pass reading only the description would miss reordering. *Fix:* Add "until the user drags a List (FR-2)" to the description.
- **medium** "Newest remaining List" is ambiguous once manual order exists (§4.1 FR-6) — It's unclear whether "newest" means by creation date or the top of the panel order after a manual reorder. *Fix:* Pick one, for example "the List at the top of the Lists Panel order".
- **low** Active List vs manual order (§4.1 FR-2) — Can the Active List be dragged? Where does it go in the manual order once another List becomes active? *Fix:* One clause: "the pinned Active List keeps its slot in the manual order and returns to it when deactivated."

## Shape fit — strong

The PRD is a hobby or family consumer app at the top of the chain (it feeds UX, architecture and stories). Four short UJs with named protagonists are the right density, and rigor is light without being thin on substance. The roughly two-page length matches the stakes. Technical detail sits in the addendum, which is the right place for it.

## Mechanical notes
- **Broken cross-ref:** §0 says inferred points are "indexed in §9". The Assumptions Index is §10, and §9 is Open Questions.
- **Assumptions Index roundtrip:** all six inline `[ASSUMPTION]` tags appear in §10 and vice versa. The roundtrip is clean, but the tags are stale (see Scope honesty).
- **Glossary drift:** UJ-4 says "*New list*" but FR-17 says "a new List" / "*New List*". UJ-3 says "already in your list" but FR-17 says "already in the list". UJ text uses lowercase "items", "comment" and "active List" where the Glossary uses Item, Comment and Active List. FR-14 says "List order" but §4.3 says "Share Link order"; both are fine, but say Share Link order equals the sender's displayed order, Checked block included.
- **FR-7 vs FR-19 Comment handling differ** (concatenated vs discarded) by deliberate design. A one-line note in FR-19 ("incoming Comments on existing Items are ignored, unlike FR-7") would stop a story writer from "fixing" it.
- **Localization:** the pre-filled "Imported list – <date>" (FR-17) and the share message (FR-14) are user-visible strings. Say they follow the device language and date format (§7 Language).
