# Addendum: list-it-nicer PRD

Technical context and rejected alternatives that belong downstream (architecture, UX), not in the PRD itself.

## Share Link transport

- **Chosen:** a custom URI scheme (working name `listitnicer://`). This is the user's firm decision: no web page, no hosting, no server.
- **Rejected:** an `https` Android App Link with the data in the URL fragment. It is more reliably clickable in messaging apps, but it needs a domain with a hosted `assetlinks.json`, which the user ruled out.
- **Known risk:** WhatsApp, Gmail, Signal and some SMS apps may not linkify custom schemes. The mitigation is clipboard import (FR-16). The share text should keep the link on its own line so it is easy to copy.

## Share Link format (suggested, for architecture to confirm)

- Shape: `listitnicer://import?v=1&d=<payload>`
- Payload: compact JSON (`[{"t":"Tomatoes","c":"ripe ones"}, ...]`), then compressed (deflate), then base64url-encoded.
- `v` is the format version, so future app versions can reject or upgrade old links cleanly (FR-18).
- Measured sizes (French grocery items, deflate + base64url): 30 Items ≈ 375–565 characters. Real, non-repeating lists cost about 15–20 characters per Item, so 100 Items ≈ 1,500–2,000 characters.
- Limits: Telegram caps a message at 4,096 characters (longer text is split, which breaks the link). WhatsApp allows about 65,000. Google Messages is fine over RCS; plain SMS reassembly is unverified. A full 100-Item List normally stays around 2,000 characters; only very long Comments can reach the 3,500-character warning threshold (FR-14).
- Clipboard import: scan the clipboard text for the first `listitnicer://` occurrence. The surrounding message text is ignored.

## Item Key normalization

Unicode NFD decomposition, then strip combining marks, then lowercase (locale-independent), then trim, then collapse runs of whitespace to one space. For example, "Crème  Fraîche " and "creme fraiche" give the same key.

## Platform notes (suggestions)

- Native Android in Kotlin with Jetpack Compose and Material 3. Dark color scheme with a purple primary color.
- Local storage, for example Room or DataStore. No `INTERNET` permission.
- An intent filter for the custom scheme on the Import entry point.
