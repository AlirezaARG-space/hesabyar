# HesabYar 1.0.1

A small follow-up to 1.0.0: the «نقشه راه» (Roadmap) section is removed from Settings entirely.

## What changed

- **Roadmap removed.** The «نقشه راه» heading, its single «فاز ۴ — دستیار مالی» row and the
  `RoadmapRow` composable are gone from the Settings screen. «درباره حساب‌یار» (version and about
  card) now follows the display-unit card directly.
- **Version** bumped to `1.0.1` (versionCode 36) for both builds:
  - `app-release.apk` — minified release build, package `ir.hesabyar.app`, versionName `1.0.1`,
    signed with the project release key (same certificate as 1.0.0, APK Signature Scheme v2).
  - `app-debug.apk` — debug build, package `ir.hesabyar.app.debug`, versionName `1.0.1-debug`.
- **Kept.** Everything else is unchanged: accounts and transactions, SMS import, budgets with
  80%/100% alerts, savings goals, the 50/30/20 insight, privacy mode, lock, backup/restore and CSV.
- **Data compatibility.** Release 1.0.1 installs over release 1.0.0 as an in-place update; debug
  1.0.1 installs over debug 1.0.0. Moving from debug to release still needs a JSON backup export
  from the debug app and a restore in the release app (different package and signature).

## Verified on the emulator

- `lintDebug testDebugUnitTest assembleDebug assembleRelease` green; **330 unit tests**, 0
  failures, 0 lint errors (5 warnings).
- `apksigner verify` on `app-release.apk` reports verified with the v2 scheme and certificate
  SHA-256 `995a9b80467f21ff49f9ed0c2af55ec7c80c5963e8b4e5a8958b7f353bad5510` (same key as 1.0.0).
- Debug `1.0.1-debug` (versionCode 36) installed in place over `1.0.0-debug` (versionCode 35):
  database stayed at v7 with **6105** transactions, 16 categories and 3 `bucket_entries`; the
  Settings screen scrolled to the end showed «واحد نمایش مبالغ» followed directly by «درباره
  حساب‌یار» with «نسخه 1.0.1-debug» — no «نقشه راه» heading or Phase 4 row.
- Release `1.0.1` (versionCode 36) installed fresh alongside the debug app, completed onboarding
  with synthetic name and skipped the account step, reached the dashboard, and Settings showed
  «نسخه 1.0.1» directly after the display unit card with the roadmap section absent. No
  `AndroidRuntime` crash. The release test app was uninstalled afterwards; the debug app with its
  original data was left untouched.

## Build details

- Version `1.0.1` (versionCode 36).
- **Release APK** (`app-release.apk`, package `ir.hesabyar.app`): 3,704,745 bytes, SHA-256
  `BD3C5FDC97200ECE7029883C8D200BEA251C86A3582C2C6423B43D824C06714C`; certificate SHA-256
  `995a9b80467f21ff49f9ed0c2af55ec7c80c5963e8b4e5a8958b7f353bad5510`.
- **Debug APK** (`app-debug.apk`, package `ir.hesabyar.app.debug`): 22,428,890 bytes, SHA-256
  `CA8D2BB36B52D4F5CD9ACEAB29CD19DEB50B4D6900AB2970DFEE0BF3B8C7C4F7`.
- Room schema v7 unchanged. No new permissions, no new network calls, no analytics or cloud sync;
  `allowBackup=false`. The release keystore stays outside the repository.
