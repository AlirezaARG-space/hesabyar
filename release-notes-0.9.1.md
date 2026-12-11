# HesabYar 0.9.1

Phase 4.3 is revised after review: the 50/30/20 screen no longer derives anything from categories.
The app **suggests** the split from the month's income, and you **record** each bucket's amount by
hand through the month with the plus button on its card.

## What changed

- **Category mapping removed.** The insight no longer reads `categories.spendingBucket`; the column
  stays only so an existing schema v6 database keeps validating. A new `bucket_entries` table
  (schema v7, migration 6→7) stores one row per addition.
- **Plus button with a suggestion hint.** Each bucket card has a plus button. It reveals an amount
  field whose hint shows how much of that bucket's suggestion is still unrecorded, e.g.
  «مثلاً ۳۹,۷۱۲,۵۰۰ تومان». Every addition is a new row and adds on top, so the card shows a running
  total. Pressing plus on a past month records there, separate from the current month.
- **Income still drives the suggestion.** The month's `INCOME` transactions decide the 50/30/20
  recommendations; transfers are excluded. Expenses, categories and savings goals do not affect
  either side any more.
- **Zero and negative income.** Recommendations and percentages are hidden with a Persian
  explanation, while manual amounts remain visible and recordable.
- **Privacy and backups.** All amounts, including the hint, go through the shared privacy mask.
  JSON backups now include the manual bucket amounts; older backups restore with the list empty.
- **Kept.** «پس‌انداز» remains a normal default expense category. Usage-threshold budget
  notifications (80%/100%) are still pending.

## Verified on the emulator

Installed `0.9.1-debug` (versionCode 30) in place over 0.9.0 (versionCode 29, DB v6).

- The database migrated to v7 on first launch: `PRAGMA user_version=7`, all **6105** transactions
  and 16 categories unchanged, the 0.9.0 category buckets still in their legacy column, and
  `bucket_entries` created empty.
- In آذر ۱۴۰۵ the needs card showed ۵,۰۰۰,۰۰۰ تومان recorded against a ۴۴,۷۱۲,۵۰۰ تومان suggestion
  after one plus-button addition; the field hint showed the remaining ۳۹,۷۱۲,۵۰۰ تومان, and SQLite
  stored `1405|9|NEEDS|50000000` (Rial) as expected.
- Navigating to آبان ۱۴۰۵ showed ۰ تومان recorded while آذر kept its entry — entries are scoped to
  the selected Jalali month.
- Privacy mode masked income, recorded amounts, suggestions and the hint; turning it off restored
  the values.
- No `AndroidRuntime` crash was logged, and no transaction row was created during verification.

## Build details

- Version `0.9.1` (versionCode 30), debug APK.
- `lintDebug testDebugUnitTest assembleDebug` green; **310 unit tests**, 0 failures, 0 lint errors
  (5 warnings, 3 informational).
- Debug APK SHA-256: `FCA8E9A6D8111BB85A663F1B22E23509CECC50272239BE86AD31B616BD910011`.
- Room schema v7 (`app/schemas/.../7.json`), migration 6→7 registered. No new permissions, no new
  network calls, no analytics or cloud sync; `allowBackup=false`.
