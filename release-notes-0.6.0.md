# HesabYar 0.6.0

Phase 3 turns HesabYar into a complete daily driver: a guided first launch, internal
transfers, editable transactions, Jalali charts, an app lock, privacy mode, JSON backup and
Excel-ready CSV export. Everything still stays on the device.

## Highlights

- **First-launch onboarding.** Name → optional app lock → first account → «همه چیز آماده است»
  → dashboard. The account step accepts the card, the five-digit suffix, optional bank sender
  IDs with suggestions, and an optional historical inbox sync. «فعلاً رد کن» skips the card and
  lets the user add it later from «حساب‌ها». Existing installs never create a duplicate account.
- **Internal transfers.** «انتقال بین حساب‌ها» moves money between two of your own accounts in a
  single atomic operation. Transfers never appear in income or expense reports.
- **Transaction detail, edit and delete.** Every transaction opens a detail screen; editing
  reverses the old balance delta before applying the new one, and deleting reverses it safely.
- **Dashboard analytics.** A category donut and six-month income/expense bars for the selected
  Jalali month, with previous/next month navigation.
- **App lock.** Optional fingerprint, face, pattern, PIN or device password via
  `BiometricPrompt`, with device-credential fallback. It locks on launch and after 30 seconds
  in the background; disabling it requires re-authentication. No password is stored in the app.
- **Privacy mode.** Masks every balance with `••••••`, survives relaunch, and leaves amount
  fields editable.
- **JSON backup and restore.** A checksummed, versioned file covering accounts, categories,
  transactions and savings goals. Restore validates the file and replaces data in one
  transaction; corrupt or incompatible files are rejected.
- **CSV export.** UTF-8 with BOM so Excel shows Persian correctly, with both Jalali and ISO
  dates and both Rial and Toman columns.

## Safety notes

- `FLAG_SECURE` is applied only while the app lock is enabled, so screenshots and the recents
  thumbnail are blocked only when the user asked for protection.
- The lock choice is applied at the end of onboarding. Enabling it earlier would trip the launch
  gate before the final confirmation.
- SMS text is still never persisted or logged; only parsed values and a hash are stored.
- Backup/restore and CSV always go through the system file picker; the app requests no shared
  storage permission.

## How to use

1. Install 0.6.0 over the current build. Existing accounts and transactions are kept.
2. On a fresh install, enter your name, choose the lock (or skip it), then add your first card.
   Add the bank's sender ID and leave sync on to import old bank messages immediately.
3. Open «تنظیمات» for the lock, privacy mode, JSON backup/restore and CSV export.
4. Use «انتقال بین حساب‌ها» when moving money between your own cards.

## Verified

- `lintDebug testDebugUnitTest assembleDebug` all green; **215 unit tests**.
- Fresh-install onboarding on the emulator: name, security, first account, ready and dashboard.
- Account step renders sender suggestions and the sync switch; «فعلاً رد کن» reaches the
  dashboard with zero accounts; the sync path reported 100 scanned / 99 imported.
- Existing install skipped account creation and kept its data; the greeting used the saved name.
- Backup restore and the 99-transaction dataset were checked on the emulator.

The remaining device checks (enrolled biometric lock, privacy relaunch, clean-install restore
and opening the CSV in Excel) are tracked in `docs/PHASES.md`.

## Build details

- Version `0.6.0` (versionCode 13), debug APK.
- Permissions unchanged: `RECEIVE_SMS`, `READ_SMS`, `INTERNET` only.
- No analytics, no cloud sync, `allowBackup=false`; all data stays on the device.
- Room database version 2 with the `savings_goals` migration.
