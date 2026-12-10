# HesabYar 0.6.8

A verification release: Bank Melli messages that name only the five-digit `شماره حساب` are now
covered by a parser+router regression test, matching the shape confirmed on a device.

## What changed

- **Regression test for shared-sender Melli SMS.** Bank Melli does not print a card number in its
  transaction SMS — only the last five digits of `شماره حساب`. When several Melli cards share one
  sender ID, the account suffix must pick the card. `MelliSharedSenderRoutingTest` feeds real-shaped
  deposit and withdrawal bodies through both `SmsParser` and `SmsAccountRouter` over three cards
  that all accept `09830009417`:
  - `شماره حساب:54322` → card `۳۴۸۹`
  - `شماره حساب:54323` → card `۵۱۲۷`
  - `شماره حساب:54321` → card `۴۶۶۳`
  - an unknown suffix (e.g. `87007`) is queued as ambiguous instead of being guessed.
- **Docs.** `docs/PHASES.md` (3.11) records the rule and the on-device result.

No runtime code changed; balances, routing and the UI behave exactly as in 0.6.7.

## Verified on the emulator

- Three Melli cards, each with its own «۵ رقم آخر شماره حساب» (54321 / 54322 / 54323) and the same
  sender ID: two injected Melli SMS carrying only `شماره حساب` were imported to the correct cards.
- Sync summary: `بررسی‌شده: ۶۱۰۲ · ثبت‌شده: ۲ · در انتظار بررسی: ۰`.
- Card `۳۴۸۹`: 2,500,000 Rials income, balance 5,500,000 Rials (۵۵۰,۰۰۰ تومان).
- Card `۵۱۲۷`: 1,000,000 Rials expense, balance 6,500,000 Rials (۶۵۰,۰۰۰ تومان).
- Dashboard per card and the transactions tab show the new rows under the right card labels.

## Build details

- Version `0.6.8` (versionCode 21), debug APK.
- `lintDebug testDebugUnitTest assembleDebug` green; **253 unit tests**, 0 lint errors.
- Permissions unchanged: `RECEIVE_SMS`, `READ_SMS`, `INTERNET` only.
- No analytics, no cloud sync, `allowBackup=false`; all data stays on the device.
