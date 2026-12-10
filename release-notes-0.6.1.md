# HesabYar 0.6.1

Two fixes from daily use: the dashboard now shows a month-specific balance when you browse
back, and the SMS sync reports how far back it actually read.

## What changed

- **Previous months show their own balance.** Switching the dashboard to an earlier Jalali
  month no longer leaves the current «موجودی کل» sitting there. The card reads «موجودی پایان
  آبان ۱۴۰۵» and shows the balance at the end of that month, computed by reversing every
  income/expense recorded after it. Cards whose first transaction is after the selected month
  are excluded, so an account added later does not leak its opening balance into old months.
  Transfers cancel out and never distort the total.
- **Recent transactions follow the month.** The list under the analytics card now shows rows
  from the selected month instead of always showing today's latest six.
- **Sync reports its scan range.** The historical SMS summary now includes «قدیمیترین پیامک
  بررسیشده: …». This makes it obvious whether the import really walked back to the first
  message on the device.
- **Full-inbox sync reminder.** Builds before 0.5.5 only looked back 365 days, which is why an
  inbox going back to 1402 could stop around 1404. 0.6.x reads from the oldest message
  onwards; run **تنظیمات → همگام‌سازی پیامک‌های قبلی** once after upgrading and the missing
  older transactions are inserted (existing rows are reported as duplicates).

## How to use

1. Install 0.6.1 over 0.6.0; no data migration is needed.
2. Open the dashboard and tap the month arrows. Past months show their closing balance and
   their own transactions.
3. Run the SMS sync once after upgrading from a pre-0.5.5 build. Check the
   «قدیمیترین پیامک بررسی‌شده» line to confirm the full range was read.

If the oldest scanned message is 1402 but older transactions still do not appear, the message
sender is probably not registered on an account. The summary's ignored count and the sender
suggestions under the account/security settings show which IDs to add.

## Verified

- `lintDebug testDebugUnitTest assembleDebug` all green; **218 unit tests**.
- New tests cover reversing later income/expense, excluding accounts added after the month,
  and keeping transfers out of the historical total.
- Emulator: آذر → آبان changes both the label and the amount; returning to آذر restores the
  current total. The amount equals the current total minus the month's net flow.

## Build details

- Version `0.6.1` (versionCode 14), debug APK.
- Permissions unchanged: `RECEIVE_SMS`, `READ_SMS`, `INTERNET` only.
- No analytics, no cloud sync, `allowBackup=false`; all data stays on the device.
- Room database version 2 with the `savings_goals` migration.
