# HesabYar 1.2.0

Phase 5 follow-up: debts now have **local due-date reminders** and repayments can be **recorded as
expense transactions from one of your accounts**.

## What's new

- **Due-date reminders («یادآور بدهی»).** A unique daily WorkManager job (`DebtReminderWorker`) checks
  active due-dated debts through the pure `DebtReminderPlanner`. For a debt due today or within the
  next 3 days, one local notification is posted on the new «یادآور بدهی» channel:
  - «سررسید بدهی نزدیک است» / «بدهی «…» فردا (تاریخ) سررسید می‌شود» / «… ۲ روز دیگر (تاریخ) …»,
  - or «بدهی امروز سررسید می‌شود» on the due day itself.
  - The text names only the debt title and the Jalali date — **no amount**. Continuous debts (no
    due date) and settled debts never alert.
  - Each reminder is sent once per debt and due timestamp and remembered in local preferences
    (`debt_reminder_notified_keys`, e.g. `4:1797539400000`), so restarts and repeated daily runs
    stay quiet; editing the due date schedules a fresh reminder. Keys are only saved when the
    notification actually posted (so enabling notifications later still lets the next daily run
    remind you about a still-due debt).
  - The debts screen has a «یادآور بدهی» card showing whether notifications are enabled and
    requesting the shared `POST_NOTIFICATIONS` permission / opening system notification settings.
- **Optional linked repayment transaction.** The «ثبت پرداخت» dialog now has a «ثبت هم‌زمان از
  حساب» switch:
  - It is **off by default**, so a repayment only lowers the debt — important because a bank SMS
    for a loan installment may already be imported as an expense.
  - Turned on, it shows an account selector («حساب پرداخت‌کننده») preselected to the debt's linked
    account when that account is active, otherwise the first active account. Confirming records the
    same amount as a manual `EXPENSE` transaction on that account with the description
    «بازپرداخت بدهی — <عنوان بدهی>» and no category, so the account balance drops and the expense
    appears in the transactions list and dashboard.
  - Unknown or inactive accounts and amounts above the remaining balance are rejected before any
    transaction is created. The transaction is written only after validation and is deleted again
    if updating the debt fails, so the debt and account cannot drift apart from a failed write.
  - Deleting that transaction later does **not** reverse the debt (the debts-screen footer says
    so); paid amounts can still be corrected by editing the debt.
- **Kept.** Debt types (بانکی / شخصی), account linking, due-dated vs continuous timing, payment cap
  and «تسویهٔ کامل»، dashboard card, privacy masking, unit switching, JSON backup/restore (schema
  v8 unchanged). No new permissions, dependencies or network calls.

## Verified on the emulator

Installed `1.2.0-debug` (versionCode 38) in place over `1.1.0-debug` (versionCode 37, schema v8) on
the LDPlayer Android 9 image.

- Existing data stayed intact: schema v8 with **6105** transactions, 16 categories, 3
  `bucket_entries`, 3 budgets, 0 debts; the new `debt_reminders` channel was created at app start.
- Created «Loan test» (bank debt linked to «بانک ملی ایران ۵۱۲۷», 10,000,000 تومان, due ۲۷ آذر
  ۱۴۰۵ = 2 days ahead). The payment dialog showed «ثبت هم‌زمان از حساب» off by default; turning it on
  displayed «حساب پرداخت‌کننده» with the linked account preselected.
- Paid 1,000,000 تومان from that account: the debt moved to 1,000,000 / 10,000,000 (10%, 9,000,000
  remaining), the account balance went from 650,000 to −350,000 تومان, the snackbar read «پرداخت
  ثبت شد و از حساب کم شد.», and a new manual `EXPENSE` transaction appeared with description
  «بازپرداخت بدهی — Loan test», account ۵۱۲۷, no category and 10,000,000 Rials.
- **Reminder:** the daily `DebtReminderWorker` executed through WorkManager and posted notification
  `7404` on `debt_reminders` — «سررسید بدهی نزدیک است» / «بدهی «Loan test» ۲ روز دیگر (۲۷ آذر
  ۱۴۰۵) سررسید می‌شود…» — with no amount, and stored key `4:1797539400000`. The debts screen
  showed «یادآور بدهی فعال است» with the updated footer.
- **Cleanup:** deleting the generated expense from the app restored account ۵۱۲۷ to 650,000 تومان and
  the transaction count to 6105 (the debt's paid amount stayed 1,000,000 as documented); the test
  debt was deleted with the confirmation dialog, the reminder key was removed and the tray
  notification cleared. No `AndroidRuntime` crash; emulator is back to 0 debts, schema v8, all
  original data intact.

## Build details

- Version `1.2.0` (versionCode 38).
- `lintDebug testDebugUnitTest assembleDebug assembleRelease` green; **363 unit tests**, 0 failures,
  0 lint errors (56 warnings: 51 dependency/AGP update notices and the same 5 pre-existing
  manifest/SDK/icon notices).
- **Release APK** (`app-release.apk`, package `ir.hesabyar.app`): 3,737,513 bytes, SHA-256
  `AEE8C1706E98488E10996D0DEC44D25FAE0517F2D0526A4BFE6726F44758E542`; signed with the project
  release key (certificate SHA-256
  `995a9b80467f21ff49f9ed0c2af55ec7c80c5963e8b4e5a8958b7f353bad5510`, v2 scheme).
- **Debug APK** (`app-debug.apk`, package `ir.hesabyar.app.debug`): 22,559,962 bytes, SHA-256
  `DC170FEF25789DFB644F1FFE7F7EA493063C87EB876063B5F8795408B07520B5`.
- Room schema v8 unchanged (no new migration). No new permissions, no new network calls, no
  analytics or cloud sync; `allowBackup=false`.

## Known limitations

- A linked repayment transaction is an uncategorized manual expense; it cannot be linked to an
  existing transaction or pick a category from the repayment dialog.
- Deleting the generated expense transaction does not reverse the debt repayment; both sides stay
  editable independently.
- The optional link from savings-goal contributions to transactions remains unimplemented (goals
  stay manual).
- Release APK stays on the self-managed release key (not published on Google Play); the debug APK is
  attached for devices already running the debug package.
