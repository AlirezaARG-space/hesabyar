# HesabYar 0.6.3

Historical transactions imported from 1402/1403 were in the database, but the transactions tab
only showed the selected month, so they looked missing. This release makes the full history
visible and explains every skipped message.

## What changed

- **«همه ماه‌ها» in transactions.** A new toggle next to the month switcher shows every recorded
  transaction, with totals and day headers across years. Your current-month view is unchanged.
- **The sync summary points you there.** After a sync that inserted rows or found duplicates, the
  summary says: «برای دیدن تراکنش‌های قدیمی، در تب «تراکنش‌ها» گزینهٔ «همه ماه‌ها» را انتخاب کنید.»
- **Skipped messages are broken down.** «نادیده‌گرفته» now has three counts:
  «تجزیه‌نشده» (OTP/promo/unsupported format), «بدون تطبیق حساب» (sender ID not registered) and
  «نامعتبر» (rejected amount). A sender-ID problem is no longer confused with a parser limitation.
- **Duplicate-only syncs stay quiet.** Re-running the import does not claim that nothing was
  recorded when the rows are already present.

## How to use

1. Install 0.6.3 over 0.6.2; data and lock settings are preserved.
2. Run **تنظیمات → همگام‌سازی پیامک‌های قبلی** once.
3. If «ثبت‌شده» or «تکراری» is greater than zero, open **تراکنش‌ها** and tap **«همه ماه‌ها»** —
   the 1402/1403 rows are there.
4. If «نادیده‌گرفته» is greater than zero, read the breakdown line:
   - «بدون تطبیق حساب» → add that sender ID under «شناسه‌های فرستنده».
   - «تجزیه‌نشده» → the message is likely an OTP/promo or a bank format that is not supported yet.

## Verified

- `lintDebug testDebugUnitTest assembleDebug` green; **237 unit tests**, 0 lint errors.
- Emulator with 6,100 scanned messages: the default month view showed 100 rows, while
  «همه ماه‌ها» showed all 6,099 imported rows.
- Emulator resync reported 0 inserted / 6,099 duplicates, the «همه ماه‌ها» hint and a
  «تجزیه‌نشده ۱» breakdown.

## Build details

- Version `0.6.3` (versionCode 16), debug APK.
- Permissions unchanged: `RECEIVE_SMS`, `READ_SMS`, `INTERNET` only.
- No analytics, no cloud sync, `allowBackup=false`; all data stays on the device.
