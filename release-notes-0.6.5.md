# HesabYar 0.6.5

A friendlier first screen, a real theme switch, and transactions that are easier to narrow
down — by card, by year, or across everything. Historical balances now come from what the bank
actually reported at the end of that month.

## What changed

- **Theme choice.** Settings now has «ظاهر برنامه» with سیستم / روشن / تیره. The dashboard and
  onboarding header also carry a sun/moon icon that cycles the same three modes. سیستم follows
  the phone and stays the default.
- **Warmer welcome.** The name step is now a proper welcome: a large «به حساب‌یار خوش آمدید»,
  a one-line promise, three check-marked benefits and a bold «شروع کنیم» button.
- **Cleaner roadmap.** Completed Phase 2/3 rows are gone from Settings; only Phase 4 remains.
- **Month / year / all.** The transactions screen has a three-way scope selector. «سال» shows the
  whole Jalali year with its own totals and year arrows; «همه» shows every recorded row.
- **Card filter and card balance.** Pick «همه کارت‌ها» or one card to see only its rows and its
  own balance for the selected month/year (or today's balance in «همه»).
- **Same-bank cards are distinct.** Labels now combine the bank's short name with the card's last
  four digits — «ملی ۴۶۶۳» and «ملی ۳۴۸۹» — in rows, detail, settings and the filter.
- **Backup keeps the reported `مانده`.** JSON backups now include each transaction's reported
  balance, and files written by 0.6.4 and earlier still pass their checksum, so restore is not
  a one-way door.
- **Balances from the bank's own `مانده`.** Every imported SMS now keeps the reported balance on
  its transaction (Room v2 → v3). A previous month takes the latest reported balance at or before
  that month's end and applies later movements, instead of only subtracting from today's total.
  Re-syncing an inbox backfills rows imported before this version.

## How to use

1. Install 0.6.5 over 0.6.4; accounts, transactions and lock settings are preserved.
2. Open **تنظیمات → ظاهر برنامه** and choose a theme, or tap the sun/moon icon on the dashboard.
3. Open **تراکنش‌ها**, pick «سال» or «همه», then tap a card chip to see that card alone.
4. For older months, pull the dashboard back a month: the balance now comes from the last
   bank-reported `مانده` in that month. Run «همگام‌سازی پیامک‌های قبلی» once to backfill history.

## Verified

- `lintDebug testDebugUnitTest assembleDebug` green; **247 unit tests**, 0 lint errors.
- JSON backup round-trip now covers the reported balance, and a 0.6.4-shaped file still validates.
- Room migration 2 → 3 applied cleanly to an existing 6,099-transaction install.
- Emulator: card chips, «سال ۱۴۰۵» (1,155 rows) and «همه تراکنش‌ها» (6,099 rows) all render;
  the dashboard's آبان ۱۴۰۵ balance equals the last reported `مانده` at/before that month end
  (15,927,000 Rials), and a full re-sync backfilled all 6,099 rows.

## Build details

- Version `0.6.5` (versionCode 18), debug APK.
- Permissions unchanged: `RECEIVE_SMS`, `READ_SMS`, `INTERNET` only.
- No analytics, no cloud sync, `allowBackup=false`; all data stays on the device.
