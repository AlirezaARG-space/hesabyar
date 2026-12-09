# HesabYar 0.5.5

Four fixes found while using the real Bank Melli thread: the account form now insists on
the account suffix, the dashboard tab always responds, the historical import really starts
at the first message, and the transactions header follows the selected unit.

## What changed

- **Account number is required.** The account form asks for the last five digits of the
  account number instead of offering an optional field. A short value is flagged inline and
  saving is blocked with a clear message, because the suffix is what routes each bank SMS to
  the right account. The value is normalised to exactly five digits (Persian digits work);
  existing rows with no suffix remain editable and can still receive a new sender from
  Settings until the user fills it in.
- **Dashboard tab works from everywhere.** Opening transactions from the dashboard's
  "مشاهده همه" link used to leave the back stack in a state where pressing "داشبورد" did
  nothing; only the system back button escaped. Tabs now always pop back to the dashboard
  and then open the selected tab, without the state restoration that re-opened the tab that
  had just been closed.
- **Historical import covers the whole inbox.** The sync used to look back only 365 days and
  stop after the newest 5,000 messages. It now starts at the first message on the device and
  reads every message from every sender registered on any account, so an account added later
  still gets its full history. Messages from unregistered senders are still dropped and never
  stored.
- **Transactions header follows the display unit.** «جمع درآمد» and «جمع هزینه» were always
  printed in Toman even when the app was set to Rial. They now use the selected unit, matching
  the rows below them.

## How to use

1. Install 0.5.5 over the current build.
2. Open **تنظیمات** and run **همگام‌سازی پیامک‌های قبلی** once to backfill anything older
   than the previous window.
3. If an account was created without its suffix, open it from **حساب‌ها** and enter the last
   five digits of the account number.

Already imported messages keep their hash and are reported as duplicates on the next sync;
that is expected and does not double-count. The newest `مانده` still wins.

## Verified

- Re-synced the real 100-message Bank Melli thread: 100 scanned, 0 inserted, 99 duplicates,
  1 ignored (the account-opening notice), balance unchanged.
- Tapped every tab, including داشبورد after opening تراکنش‌ها from the dashboard link.
- Switched the unit to Rial and back; the transactions summary follows it.
- Attempted to save the account form with a four-digit suffix: blocked with an inline error.

## Build details

- Version `0.5.5` (versionCode 12), debug APK.
- Permissions unchanged: `RECEIVE_SMS`, `READ_SMS`, `INTERNET` only.
- No analytics, no cloud sync, `allowBackup=false`; all data stays on the device.
- Unit tests: 183 total, all passing; `lintDebug` clean.
