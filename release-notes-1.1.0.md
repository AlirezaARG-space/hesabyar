# HesabYar 1.1.0

Phase 5: **debts («بدهی‌ها»)**. You can now record the money you owe — bank loans linked to one of
your accounts, or personal debts — as either due-dated or continuous (no deadline), and follow them
down by recording repayments.

## What's new

- **Add what you owe.** Every debt has a title, the original amount («اصل بدهی»), how much has
  already been paid («تا امروز پرداخت کرده‌اید», optional, capped at the original amount) and an
  optional creditor name. The remaining balance is always derived as `total − paid`, so it can
  never drift.
- **Bank or personal.** Choose «بانکی» or «شخصی / سایر». A bank debt can optionally be linked to
  one of your accounts; the card then shows the bank name and last four digits (for example
  «بانک ملی ایران ۵۱۲۷»). Deleting that account only clears the link — the debt is kept.
- **Due-dated or continuous.**
  - **سررسیددار:** pick a Jalali date. Unlike savings-goal deadlines, a past date is allowed so
    an already-overdue debt can be recorded truthfully. Cards show days left, «سررسید امروز» or
    «سررسید گذشته» (in red) with days overdue.
  - **مستمر (بدون سررسید):** a continuous/revolving debt with no deadline (e.g. an open balance or
    an informal loan). It shows an infinity icon, has no day count and is never marked overdue.
- **Repayments.** Each active debt has a «ثبت پرداخت» button. The dialog shows the remaining
  amount, rejects anything larger than what is left, previews the amount in words and offers a
  «تسویهٔ کامل» shortcut that fills in the exact remaining amount. A fully repaid debt reads
  «تسویه شد», loses its payment button, is removed from the active count and moves to the bottom
  of the list. Paid amounts can also be corrected in the edit dialog.
- **Debts screen.** Reached from a new «بدهی‌ها» card on the dashboard. The summary card shows the
  total remaining, active count, a paid-progress bar/percent and a red overdue count. Active debts
  are ordered overdue/soonest due first, then continuous debts, then settled ones.
- **Dashboard card.** «بدهی‌ها» shows the total remaining, active count, paid progress and overdue
  count, with an empty-state prompt and «ثبت بدهی» / «مدیریت» action; tapping opens the debts
  screen.
- **Units and privacy.** Rials are stored; displays follow the Toman/Rial setting and every amount
  on the card, summary, list and dialogs is masked in privacy mode.
- **Storage and backup.** New Room table `debts` with schema v8 (`MIGRATION_7_8`, exported
  `8.json`; `accountId` has a foreign key to `accounts` with `ON DELETE SET NULL`). JSON backup
  now includes `debts`, and restore keeps valid rows, clamps nothing unexpected and drops links to
  accounts missing from the backup.
- **Manual tracking by design.** Debt balances do not change account balances and recording a
  repayment does not create a transaction; the debts screen footer explains that if money really
  left an account, the user should record that expense/transfer separately.

## Verified on the emulator

Installed `1.1.0-debug` (versionCode 37) in place over `1.0.1-debug` (versionCode 36, schema v7) on
the LDPlayer Android 9 image.

- Migration 7→8 succeeded: `PRAGMA user_version=8`, `integrity_check=ok`, and all existing data was
  preserved (**6105** transactions, 16 categories, 3 `bucket_entries`, 3 `account_budgets`).
- **Bank debt:** added «Home loan» (Bank Melli, linked to account «بانک ملی ایران ۵۱۲۷», total
  10,000,000 تومان, paid 2,000,000 تومان, due ۱۰ دی ۱۴۰۵). The card showed 8,000,000 تومان
  remaining, 20%, «۱۵ روز مانده», and the dialog previewed amounts in Persian words.
- **Payment validation:** entering 9,000,000 تومان on the 8,000,000 remaining showed the red error
  «مبلغ پرداخت از باقی‌ماندهٔ بدهی بیشتر است.» and disabled «ثبت پرداخت». Paying 1,000,000 تومان
  moved it to 30% / 7,000,000 remaining.
- **Personal continuous debt:** added «Friend loan» (creditor Ali, 5,000,000 تومان, continuous).
  No account link was stored; the card showed «بدهی شخصی • Ali» and «مستمر (بدون سررسید)». Using
  «تسویهٔ کامل» settled it to 100%, showed «تسویه شد» and the snackbar «بدهی تسویه شد.», and the
  dashboard active count dropped to 2.
- **Overdue debt:** added «Old loan» (2,000,000 تومان, due ۱۰ آذر ۱۴۰۵). It sorted first with red
  icon, bar and text «سررسید گذشته؛ ۲,۰۰۰,۰۰۰ تومان مانده» + «۱۵ روز گذشته»; the summary showed
  «۱ بدهی سررسید گذشته» with the remaining total in red.
- **Dashboard:** the debts card showed ۱۴,۰۰۰,۰۰۰ تومان remaining, «۳ بدهی فعال», 18% paid and the
  overdue count. With privacy mode on, both the dashboard card and the debts screen masked every
  amount (`••••••`, «•••••• از ••••••»); turning privacy off restored them.
- **Delete:** deleting «Old loan» through the confirmation dialog lowered the table to 2 rows.
- **Backup round-trip:** JSON export contained all 3 debts with every field (`accountId`, `kind`,
  `isContinuous`, `dueTimestamp`, …); restoring that file brought the deleted third debt and all
  other tables back intact (6105 transactions, 16 categories, 3 bucket entries, 3 budgets).
- No `AndroidRuntime` crash. Test debts and the exported backup file were removed afterwards;
  the emulator debug app is back to 0 debts, schema v8, with all original data untouched.

## Build details

- Version `1.1.0` (versionCode 37).
- `lintDebug testDebugUnitTest assembleDebug assembleRelease` green; **351 unit tests**, 0
  failures, 0 lint errors (56 warnings: 51 dependency/AGP update notices and the same 5
  pre-existing manifest/SDK/icon notices).
- **Release APK** (`app-release.apk`, package `ir.hesabyar.app`): 3,721,125 bytes, SHA-256
  `1580BE874B747BA50E2B79BEC48DD1FA59326CEC85BC004D8D0848600526A4DE`; signed with the project
  release key (certificate SHA-256
  `995a9b80467f21ff49f9ed0c2af55ec7c80c5963e8b4e5a8958b7f353bad5510`, v2 scheme).
- **Debug APK** (`app-debug.apk`, package `ir.hesabyar.app.debug`): 22,813,845 bytes, SHA-256
  `75F3A7C64382ABC752BF5A2977F6381C1C21E9D15D7205EC99123A88BDF9B1F4`.
- Room schema v8 (`debts` table). No new permissions, no new network calls, no analytics or cloud
  sync; `allowBackup=false`.

## Known limitations

- Debts are manual tracking only: repayments do not create transactions and debts are not
  deducted from account balances or net worth.
- Debt due-date notifications/reminders are not included in this release.
- The optional link from savings-goal contributions to transactions remains unimplemented (goals
  stay manual).
- Release APK is signed with the self-managed project key (not published on Google Play); the
  `app-debug.apk` is attached for devices that already run the debug package. Moving from the
  debug package to the release package requires JSON backup export and restore.
