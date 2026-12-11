# HesabYar 0.9.0

Phase 4.3 adds a **50/30/20 insight**: every month now compares the recorded income with the
recommended split (۵۰٪ نیازها، ۳۰٪ خواسته‌ها، ۲۰٪ پس‌انداز و بدهی) and shows what was actually spent
in each bucket. Expense categories carry a stored bucket, editable right on the insight screen.

## What changed

- **Monthly insight screen.** The dashboard's analytics card has a «تحلیل ۵۰/۳۰/۲۰» button. The
  screen follows the selected Jalali month (previous months included; the current month is the
  latest), shows income, total expense and the three recommended amounts, then one card per bucket
  with actual spending, its share of income and whether it is over the recommendation.
- **Stored category mapping.** A new optional `spendingBucket` column on `categories` maps every
  expense category to Needs/Wants/Savings (schema v6, migration 5→6). Built-in categories are
  backfilled with sensible defaults and a «پس‌انداز» expense category is added when missing; «سایر»
  intentionally stays unmapped. Changing a mapping saves immediately and re-splits every month.
- **Uncategorized spending is explicit.** SMS-imported rows usually have no category, so they are
  reported in a separate «بدون دسته‌بندی» card with the transaction count. The three buckets plus
  that card always add up to the month's expense total, matching the dashboard.
- **Edge cases.** Recommendations are 50/30/20 of the month's income, with the division remainder
  folded into savings so they add up exactly. Zero or negative income shows an explanatory state
  with no recommendations and no percentages instead of dividing by zero. Internal transfers are
  neither income nor expense and never reach the split.
- **Privacy and backups.** All amounts go through the shared privacy-mask helper, so privacy mode
  hides them. Backups carry the optional mapping field; older backups restore with it empty.
- **Not included.** Savings goals remain manual and are not transactions, so their balances are not
  counted in the 20% bucket; the screen says so. Usage-threshold budget notifications (80%/100%)
  remain pending.

## Verified on the emulator

Installed `0.9.0-debug` (versionCode 29) in place over 0.8.3 (versionCode 28).

- The database migrated from v5 to v6 on first launch: `PRAGMA user_version=6`, all **6105**
  transactions unchanged, 16 categories, and the 11 expense categories carry the expected buckets.
- The insight opened on آذر ۱۴۰۵ with income ۸۹,۴۲۵,۰۰۰ تومان, expenses ۱۳۷,۵۷۷,۵۹۴ تومان and
  recommendations ۴۴,۷۱۲,۵۰۰ / ۲۶,۸۲۷,۵۰۰ / ۱۷,۸۸۵,۰۰۰ تومان.
- «بدون دسته‌بندی» showed **۱۳۷,۵۷۷,۵۹۴ تومان در ۹۰ تراکنش** — exactly the dashboard expense total,
  so the split reconciles.
- Changing «خرید» from خواسته‌ها to نیازها updated the row and persisted to SQLite; changing it back
  restored the original mapping.
- The previous-month arrow opened آبان ۱۴۰۵ with its own income/expense figures, and the next arrow
  returned to the current month.
- Privacy mode masked every amount on the screen (income, totals, recommendations and actuals)
  while keeping the percentages; turning it off restored the values.
- No `AndroidRuntime` crash was logged and no transaction was created during verification.

## Build details

- Version `0.9.0` (versionCode 29), debug APK.
- `lintDebug testDebugUnitTest assembleDebug` green; **307 unit tests**, 0 failures, 0 lint errors
  (5 warnings, 3 informational).
- Debug APK SHA-256: `f5de423849b27903b99e5b969333f6b3f69ca44d6ad1319be0b8565f0ddc2ba4`.
- Room schema v6 (`app/schemas/.../6.json`), migration 5→6 registered. No new permissions, no new
  network calls, no analytics or cloud sync; `allowBackup=false`.
