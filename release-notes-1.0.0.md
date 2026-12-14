# HesabYar 1.0.0

The first stable release: **Phases 1–4 are complete.** HesabYar is a privacy-first, offline-by-default
personal finance app for Iranian users — Persian RTL UI, Jalali calendar, Rials stored and Toman
displayed by default, and no account or cloud sync.

## What changed since 0.9.5

- Version bumped to `1.0.0` (versionCode 35).
- The Settings roadmap badge for «فاز ۴ — دستیار مالی» now reads «تکمیل‌شده» (completed) instead
  of «در انتظار».
- **Signed release APK.** The v1.0.0 release now carries `app-release.apk`: a minified release build
  (package `ir.hesabyar.app`, versionName `1.0.0`, no debug suffix) signed with the project's own
  RSA 4096 release key using Android's `apksigner` (APK Signature Scheme v2). The previous
  debug-signed `app-debug.apk` (package `ir.hesabyar.app.debug`) stays attached for devices already
  running the debug package. The keystore and its credentials live outside the repository and are
  never committed.
- Moving from the debug app to the release app: Android treats the two packages as separate apps.
  In the debug app open Settings → «ساخت فایل پشتیبان JSON»; install `app-release.apk`; complete
  its short first-run screen; then open Settings → «بازیابی از فایل پشتیبان». The release app
  cannot install as an in-place update over the debug package (different signature and package).
- Documentation finalized for 1.0.0 (`README.md`, `AGENT.md`, `docs/PHASES.md`).
- No feature, database schema, permission or dependency changes.

## What is in 1.0.0

- **Accounts & manual entry:** up to 6 bank accounts with automatic bank detection (13 Iranian
  banks), card previews, income/expense and internal transfers, manual entries dated today or
  earlier, transaction detail/edit/delete, per-row time of day, filters, scopes and search-friendly
  day grouping.
- **Bank SMS on-device:** Persian SMS parser, sender-ID-first routing with account-suffix fallback,
  SHA-256 dedupe, live reception and full-inbox historical import, automatic bank-reported balance
  with audit trail, and a review queue for ambiguous messages. Raw SMS text is never stored or
  logged in full.
- **Dashboard & charts:** total balance, monthly income/expense, category donut, six-month bars,
  per-card focus, month-end balances, privacy eye that masks every amount, and the 50/30/20 bucket
  donut with tap-to-read amount and share of income.
- **Security & data portability:** password-first app lock with optional fingerprint and pattern
  shortcuts, re-lock after 30 seconds, checksummed JSON backup/restore, Excel-ready CSV export,
  light/dark/system theme.
- **Budgets:** per-account, per-month ceilings with optional tags; plan next month separately;
  once-per-month end-of-month reminder when next month is unplanned; local 80% and 100% threshold
  alerts (once per account and month, never containing amounts).
- **Savings goals («قلک پس‌انداز»):** target and current amount, future-only Jalali deadline,
  progress, days left, weekly saving hint, quick top-ups of 100,000 / 1,000,000 Toman or a
  free-form amount, and a dashboard summary card.
- **50/30/20 insight:** the app suggests 50/30/20 of the month's recorded income (remainder in
  savings, transfers excluded, zero/negative income explained); the user records each bucket's
  amounts by hand through a plus dialog that stays above the keyboard, sees the remaining
  suggestion, can delete individual entries, and navigates from the stored install month forward
  up to the running month.
- **Digital assets:** popular coins with manual holdings and optional live public Nobitex prices
  (the only network capability; no personal data is sent) plus an offline price cache.

## Verified on the emulator

**Debug APK** — installed `1.0.0-debug` (versionCode 35) in place over `0.9.5-debug` (versionCode
34, DB v7) on the LDPlayer Android 9 image.

- The database stayed at `PRAGMA user_version=7`; **6105** transactions, 16 categories and the 3
  `bucket_entries` were preserved; `PRAGMA integrity_check` returned `ok`.
- Settings showed «نسخه 1.0.0-debug» and the Phase 4 roadmap row badge «تکمیل‌شده».
- The dashboard loaded with the preserved balance (۲٬۷۹۹٬۹۰۰ تومان), monthly figures and budget
  card. No `AndroidRuntime` crash. Preferences kept `insight_start_month=1405-9`, privacy off and
  no pending threshold keys.

**Signed release APK** — fresh install of `app-release.apk` (package `ir.hesabyar.app`, versionCode
35) alongside the debug app on the same emulator.

- `apksigner verify --print-certs` reports the APK as verified with the v2 scheme, signed by
  `CN=HesabYar, OU=Mobile, O=HesabYar, L=Tehran, ST=Tehran, C=IR`, certificate SHA-256
  `995a9b80467f21ff49f9ed0c2af55ec7c80c5963e8b4e5a8958b7f353bad5510`.
- First-run onboarding completed with synthetic data: name, skip lock, first account with a test
  card number (bank auto-detected, inbox sync off) → «همه چیز آماده است» → dashboard.
- Added a synthetic 100,000 تومان income; the dashboard and the account reflected it immediately
  (balance 100,000 تومان). Settings showed «نسخه 1.0.0» (no debug suffix) and the completed roadmap
  badge.
- JSON backup export wrote a valid file `hesabyar-backup-1405-09-24.json` (3,274 bytes) with
  `appVersion: 1.0.0` and the test account/transaction, confirming Gson/R8 keep rules work in the
  minified build.
- No `AndroidRuntime` crash. The release test app and its exported file were removed afterwards;
  the debug app with the original data was left untouched.

## Build details

- Version `1.0.0` (versionCode 35).
- `lintDebug testDebugUnitTest assembleDebug assembleRelease` green; **330 unit tests**, 0
  failures, 0 lint errors (5 warnings).
- **Release APK** (`app-release.apk`, package `ir.hesabyar.app`): 3,704,741 bytes, SHA-256
  `C3736D094984D00D21FE5A6E5826B70E22F9A806CF4AAA948F18F81A1007A8B4`; signed with the project
  release key (certificate SHA-256 `995a9b80467f21ff49f9ed0c2af55ec7c80c5963e8b4e5a8958b7f353bad5510`).
- **Debug APK** (`app-debug.apk`, package `ir.hesabyar.app.debug`): 22,702,766 bytes, SHA-256
  `203A837E298C7F336578E8FF90B38C5F70060EEFBD8112ABF4595E73E661161D`.
- Room schema v7 unchanged. No new permissions, no new network calls, no analytics or cloud sync;
  `allowBackup=false`.

## Known limitations (intentional)

- The release APK is signed with a self-managed release key, not distributed through Google Play;
  Play Protect's "unknown source" prompt still applies when installing from a browser. The keystore
  must be backed up: losing it prevents in-place updates of the release app.
- Savings-goal contributions stay manual; linking them to transactions was left as an optional
  future decision.
- Wallet "connect" for crypto assets remains price-only; holdings are entered by hand.
- A separate light/dark + 360dp + tablet device smoke pass is still listed as an open checkbox in
  `docs/PHASES.md`; verification so far used the 1600×900 emulator with the light theme.
