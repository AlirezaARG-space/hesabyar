# HesabYar 0.4.0

A reliability release for the two features people rely on most: **SMS import** and **live
crypto prices**.

## SMS import now trusts signed senders, not guesses

- **Sender ID is required.** Each account stores one or more `شناسه فرستنده پیامک`, and a
  message is imported only when its sender matches one of them. Carrier notifications,
  promotional SMS and personal card receipts sent by friends are no longer imported.
- **Several sender IDs per account.** Short codes change and one bank can serve two cards.
  Enter multiple IDs separated by commas, or tap a suggestion in the account form.
- **Suggestions in the account form.** For Bank Melli, for example, `09830009417` and a few
  other known IDs are offered as chips; each bank in the catalogue has a representative
  suggestion. Always confirm the sender shown in your own inbox.
- **Detected senders in Settings.** If a bank-like message arrives from a sender that no
  account claims, Settings lists it with an **Add to account** action. The message itself is
  not stored, and the raw SMS body is never persisted.
- **Clear outcomes.** Duplicate, unknown sender and ambiguous sender are reported separately
  in the historical-sync summary, so "ignored" no longer looks like a silent failure.
- Existing single sender IDs keep working: the stored value is read as a one-element list, so
  no database migration is required.

## Live crypto prices fixed

- The price source now uses `https://apiv2.nobitex.ir` (the old host no longer resolves for
  every network).
- Nobitex rejects an entire batch when one symbol is unknown. The client now splits a failed
  batch and retries, so one unsupported coin can never hide the others.
- USD prices are derived from the USDT/Rial rate in the same response, halving the number of
  requests (the endpoint allows 20 per minute).
- Daily change now uses Nobitex's `dayChange` **percentage** (with a sanity guard) instead of
  treating it as an absolute price delta.
- **TON was removed** from the catalogue because Nobitex rejects it as an invalid currency;
  **DOT (Polkadot)** replaces it. Coins with neither a live price nor a wallet are hidden from
  the popular row.
- Failures surface the real reason (for example `HTTP 400`) in the snackbar while the last
  cached prices stay visible.

## Build details

- Version `0.4.0` (versionCode 6), debug APK.
- Permissions unchanged: `RECEIVE_SMS`, `READ_SMS`, `INTERNET` only.
- No analytics, no cloud sync, `allowBackup=false`; all data stays on the device.
- Unit tests cover sender-ID parsing/matching, sender-only routing, unknown-sender handling
  and the updated Nobitex parser.

## Upgrade notes

- Install over the previous debug build with `adb install -r` if Play Protect intervenes.
- After upgrading, open each account once and confirm its sender ID(s). Accounts without a
  sender ID no longer import SMS, by design.
- If a bank message is ignored, open **Settings → شناسه‌های فرستندهٔ شناسایی‌شده** and attach
  the sender to the right account.
