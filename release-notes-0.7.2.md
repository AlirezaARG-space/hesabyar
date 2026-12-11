# HesabYar 0.7.2

Budgets are now **per account and per month**. The running month keeps its own ceiling, and the
next month can be planned from the same screen without touching the current one. Because the
upcoming month starts empty on purpose, the app reminds you in the last days of a month when no
budget is set for the month that is about to begin.

## What changed

- **Per-month account budgets.** Schema v5 adds an `account_budgets` table
  (`accountId`, `year`, `month`, `budgetRials`) with a unique index per account/month and a
  cascading account foreign key (migration `4 → 5`). The old `accounts.monthlyBudgetRials` column
  stays in the schema but is unused; migration `4 → 5` carries its value into the current Jalali
  month once.
- **Two-month selector.** The budget page switches between «این ماه» and «ماه بعد». Saving or
  clearing a limit only affects the selected month, so planning دی never overwrites آذر.
- **Same whole-account rule.** Spending is the sum of every `EXPENSE` row on the account inside the
  selected Jalali month — including SMS-imported rows with `categoryId = null`. Income and internal
  transfers are excluded. Category is still ignored.
- **Next month has no spending yet.** The next-month view shows the planned ceiling and explains
  that usage starts at the beginning of that month.
- **End-of-month reminder.** A daily WorkManager job checks the last three days of a Jalali month.
  If there is at least one active account and the upcoming month has no budget, it posts one local
  notification that contains only the month name — no balances, no transactions. The upcoming
  month key is stored in preferences so the reminder is posted at most once per month, even though
  the worker runs daily.
- **Notification permission.** `POST_NOTIFICATIONS` is declared; on Android 13+ the budget page
  has a reminder card that requests it. On older versions the card simply reflects the system
  notification switch.
- **Dashboard card** keeps showing the running month and still follows the selected card.
- **Privacy mode** masks all budget amounts, including next-month plans.
- **Backup/restore** carries the `account_budgets` list. Restoring a 0.7.1 backup that has no
  per-month rows seeds the legacy `monthlyBudgetRials` value into the current month.
- **Free-form tag** per account is unchanged and shared by both months (e.g. «حساب پس‌انداز»).

## Verified on the emulator

Installed `0.7.2-debug` (versionCode 24) over the existing `0.7.1-debug` (schema v4) in place:
accounts, transactions and balances were intact after migration, and the old per-account limits
were seeded into آذر ۱۴۰۵.

- The budget page opened on «این ماه» with the real expense totals; the «ماه بعد» chip switched to
  «دی ۱۴۰۵ — هیچ هزینه‌ای هنوز ثبت نشده است».
- Saved a 2,000,000 Toman ceiling for card `۵۱۲۷` in دی: the next-month card showed
  `۰ از ۲,۰۰۰,۰۰۰ تومان` and «از ابتدای دی ۱۴۰۵ محاسبه می‌شود.», while the running month stayed at
  `۱۳۷,۵۷۷,۵۹۴ از ۲۴۰,۰۰۰,۰۰۰ تومان`; the dashboard card was unchanged.
- Moved the emulator clock to ۲۸ آذر ۱۴۰۵ and force-ran the periodic worker without any دی budget:
  the notification «بودجهٔ ماه بعد را تعیین کنید» appeared with
  «برای «دی ۱۴۰۵» هنوز بودجه‌ای تعیین نکرده‌اید…», and the preference key `1405-10` was written.
  Running the worker again did not re-post, and with a دی budget present it stayed silent.
- Restored the clock, removed the synthetic next-month rows and cleared the reminder key afterwards;
  the device is back to its normal state with real data untouched.

## Build details

- Version `0.7.2` (versionCode 24), debug APK.
- `lintDebug testDebugUnitTest assembleDebug` green; **271 unit tests**, 0 lint errors
  (5 pre-existing warnings).
- Permissions: `RECEIVE_SMS`, `READ_SMS`, `INTERNET` plus `POST_NOTIFICATIONS` (Android 13+ only,
  used for the local end-of-month reminder).
- No analytics, no cloud sync, `allowBackup=false`; all data stays on the device. The notification
  carries no amounts or transaction data.
