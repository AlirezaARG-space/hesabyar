# HesabYar 1.3.0

Phase 5 follow-up: **no auto-created expense on debt repayments** — bank payment SMS are already
transactions, so repayments now work by **linking expense transactions to debts**, either
automatically from loan/installment SMS or by hand from the transaction detail screen.

## What's new

- **Manual «ثبت پرداخت» only lowers the debt.** The 1.2.0 «ثبت هم‌زمان از حساب» switch and the
  expense transaction it generated are gone. Paying by hand (with the «تسویهٔ کامل» shortcut and
  the overpayment check) reduces the debt's remaining amount only — no new transaction is written
  and no account balance is touched. The dialog says so in a short note.
- **Link any expense to a debt (transaction detail).** Expense transactions — imported from SMS or
  entered by hand — now show a «بدهی مرتبط» card:
  - «وصل به بدهی» opens a picker of debts with something still remaining.
  - Once linked, the card shows the debt title, how much this transaction applied to it and the
    debt's remaining amount, with «تغییر بدهی» (moves the link) and «حذف ارتباط».
  - Linking adds `min(expense amount, debt remaining)` to the debt's paid total and stores
    `debtId` + `debtAppliedRials` on the transaction, atomically in one Room transaction. No second
    transaction is created and no balance changes; the expense itself is the payment.
  - Unlinking releases exactly the stored amount. Editing the linked expense's amount moves the
    applied part (capped at what remained), changing its type away from expense releases it,
    and deleting the expense releases it too. Deleting the debt clears the link but keeps the
    expense. Only expenses are eligible; settled debts are not offered.
- **Automatic linking from SMS.** Editing a bank debt linked to an account now shows a
  «ثبت خودکار پرداخت از پیامک» switch (there is no account selector in the payment dialog any
  more):
  - The switch is on by default for new debts, only saved for bank debts with a linked account,
    and stored off for personal or unlinked debts. Updating from 1.2.0 turns it on for existing
    bank debts that have an account.
  - When an incoming SMS expense is ingested (live receiver or historical inbox sync) and its text
    contains a loan/installment word — `قسط`، `اقساط`، `وام`، `تسهیلات`، `قرض` یا `بدهی` — and the
    same account has **exactly one** debt with automatic linking enabled and money still owed, the
    new expense is linked to that debt automatically and counts as its repayment.
  - With zero or several candidate debts the SMS stays a normal expense and can be linked by hand
    from the transaction detail screen. A card note shows while automatic linking is active for a
    debt.
  - Matching runs entirely on-device against normalized text; raw SMS text is never stored or
    logged.
- **Kept.** Debt types (بانکی / شخصی), account linking, due-dated vs continuous timing, due-date
  reminders («یادآور بدهی» channel, no amounts, once per debt and due timestamp), dashboard card,
  privacy masking (every new amount uses the existing masking helpers), unit switching, JSON
  backup/restore, and the 50/30/20 insight. No new permissions, dependencies or network calls.

## Schema, migration and backup

- Room **schema v9**: adds nullable `transactions.debtId` and `transactions.debtAppliedRials`, and
  `debts.autoLinkSms INTEGER NOT NULL DEFAULT 0`; migration `MIGRATION_8_9` also sets
  `autoLinkSms = 1` for existing `kind = 'BANK' AND accountId IS NOT NULL` debts. Exported
  `app/schemas/ir.hesabyar.app.data.local.AppDatabase/9.json` is committed; no destructive
  fallback.
- Deleting a debt clears links on its expenses transactionally (`clearDebtLinks`), restoring a
  backup clears all links before inserting debts (`clearAllDebtLinks`).
- JSON backup carries `debtId`/`debtAppliedRials` for transactions and `autoLinkSms` for debts.
  Restore keeps a transaction link only when the debt exists, the row is an `EXPENSE` and the
  applied amount is positive (clamped to the transaction amount); `autoLinkSms` is kept only for
  bank debts with an account. Backups written before these fields existed still validate and load
  with null links / off switches.

## Verified on the emulator

Installed `1.3.0-debug` (versionCode 39) in place over `1.2.0-debug` (versionCode 38, schema v8)
on the LDPlayer Android 9 image; the app started on schema v9 with no crash.

- **Migration 8→9:** `PRAGMA user_version` became 9, the new columns exist on `transactions` and
  `debts`, `integrity_check` returned `ok`, and existing data stayed intact: **6105** transactions,
  16 categories, 3 `bucket_entries`, 3 budgets, 0 debts, balances 15,999,000 / 5,500,000 /
  6,500,000 Rials.
- Created «Loan test» (bank debt linked to «بانک ملی ایران ۵۱۲۷», 10,000,000 Toman); the edit
  dialog showed the «ثبت خودکار پرداخت از پیامک» switch on and the card showed its note.
- **Manual link / unlink:** opened the 100,000 Toman SMS expense on that account, tapped «وصل به
  بدهی» and picked «Loan test» — the row stored `debtId = 5`, `debtAppliedRials = 1,000,000`, the
  debt paid total became 1,000,000 Rials, remaining showed 9,900,000 Toman, account balances were
  unchanged. «حذف ارتباط» restored `debtId = NULL`, paid total 0 and showed the confirmation
  message.
- **Link → edit → delete:** created a temporary manual 300,000 Toman expense on 5127, linked it
  (paid 3,000,000, balance 3,500,000), edited the amount to 750,000 Toman while linked (applied
  and paid became 7,500,000, balance −1,000,000), then deleted it from the app: the paid total
  returned to 0, the account balance returned to 6,500,000 and the transaction count to 6105.
- **Manual payment:** «ثبت پرداخت» dialog for 1,500,000 Toman moved paid to 15,000,000 Rials
  (15%, 8,500,000 remaining) with no new transaction and no balance change.
- **Auto-link switch:** turning «ثبت خودکار پرداخت از پیامک» off saved `autoLinkSms = 0` and removed
  the card note; turning it back on saved `autoLinkSms = 1`. Deleting the test debt cleared it and
  left the emulator at 0 debts, 0 linked transactions, 6105 transactions, schema v9 and the
  original balances.
- **Auto-link from a live SMS:** the LDPlayer image ignores rows inserted into its SMS content
  provider (the insert returns success but no row appears), so keyword/single-candidate matching
  and ingest invocation are covered by JVM unit tests (`DebtSmsMatcherTest`,
  `IngestParsedSmsUseCaseTest`, `DebtLinkRepositoryImpl` call path), while the same Room link path
  it uses was exercised on-device through the manual link flow above. Backup round-trip and
  legacy-backup compatibility are covered by `BackupJsonTest`; restore-time validation of the
  new link fields lives in `BackupRepositoryImpl`.

## Build details

- Version `1.3.0` (versionCode 39).
- `lintDebug testDebugUnitTest assembleDebug assembleRelease` green; **374 unit tests**, 0 failures,
  0 lint errors (56 warnings: 51 dependency/AGP update notices and the same 5 pre-existing
  manifest/SDK/icon notices; 3 pre-existing informational notes). New tests: `DebtSmsMatcherTest`,
  `TransactionDetailViewModelTest`, `IngestParsedSmsUseCaseTest` auto-link cases, updated
  `DebtsViewModelTest` and `BackupJsonTest`.
- **Release APK** (`app-release.apk`, package `ir.hesabyar.app`, versionName `1.3.0`): 3,737,513
  bytes, SHA-256 `BA326A1FF8208AFD465E364239F53B7066E965DAB333DD36A74A098133C61E89`; signed with the
  project release key (certificate SHA-256
  `995a9b80467f21ff49f9ed0c2af55ec7c80c5963e8b4e5a8958b7f353bad5510`).
- **Debug APK** (`app-debug.apk`, package `ir.hesabyar.app.debug`, versionName `1.3.0-debug`):
  22,592,730 bytes, SHA-256
  `45E6A4AF8ADCA2D208CE0CF54D282DCEEC1E3C91EFB3DEF382DB74349CC649FE`.
- No new permissions, no new dependencies, no new network calls; `allowBackup=false`.

## Known limitations

- Automatic SMS linking needs an `EXPENSE` SMS whose text contains one of the loan/installment
  keywords and exactly one auto-link debt on that account; ambiguous messages must be linked by
  hand. A payment SMS with none of those words is imported as an ordinary expense and can still be
  linked manually.
- A linked expense is still an ordinary expense in the account, category and budget totals; the
  link itself cannot pick a category. Editing a linked expense to a non-expense type or deleting
  it removes the repayment from the debt.
- The optional link from savings-goal contributions to transactions remains unimplemented (goals
  stay manual).
- Release APK stays on the self-managed release key (not published on Google Play); the debug APK
  is attached for devices already running the debug package.
