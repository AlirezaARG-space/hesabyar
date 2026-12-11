# HesabYar 0.7.1

Budgets are now **per account**, not per category. Since SMS automation leaves most expenses
uncategorized, a category budget would hide real spending; an account budget counts every expense
on that card. Each account also gets a free-form tag for notes like «حساب پس‌انداز».

## What changed

- **Whole-account monthly budget.** Schema v4 adds `monthlyBudgetRials` and `budgetTag` to
  `accounts` (migration `3 → 4`). A limit is set once per account and reused every month.
- **Every expense counts, regardless of category.** Spending is the sum of all `EXPENSE` rows on
  the account inside the current Jalali month — including SMS-imported rows with `categoryId = null`.
  Income and internal transfers never consume a budget.
- **Tag placeholder on every account row.** The budget page lists all active accounts; each row
  shows the bank + last four and either its tag chip or the placeholder «برچسب (مثلاً حساب پس‌انداز)».
  The edit dialog saves the tag independently of the limit.
- **Budget page and dashboard card** show combined and per-account spend, remaining, percentage and
  over-budget styling. The dashboard card still follows the selected card.
- **Privacy mode** masks all budget amounts.
- **Backup** carries the new fields, so a restore keeps budgets and tags.

0.7.0's category-budget UI and calculator are removed; `CategoryEntity.monthlyBudgetRials` stays in
the schema/backup for compatibility but is no longer used by the budget feature.

## Verified on the emulator

Upgraded `0.7.0-debug` (schema v3) to `0.7.1-debug` (versionCode 23) in place; accounts,
transactions and balances were intact after migration.

- The budget page listed all three Melli cards, each with its tag placeholder and this month's
  spend (including uncategorized SMS rows).
- Set a 1,000,000 Toman limit and the tag «حساب پس‌انداز» on card `۵۱۲۷`: the row and summary showed
  `۱,۱۰۰,۰۰۰ از ۱,۰۰۰,۰۰۰ تومان`, `۱۱۰٪`, and «بیش از بودجه: ۱۰۰,۰۰۰ تومان» in the error colour —
  driven entirely by existing uncategorized SMS expenses, with no synthetic transactions added.
- The dashboard card showed the same numbers and the tag; selecting card `۴۶۶۳` (no budget)
  correctly showed the «تعیین بودجه» empty state for that account only.
- No fake transactions were inserted; the demo budget and tag were cleared afterwards, so the app is
  back to a budget-free state with real data untouched.

## Build details

- Version `0.7.1` (versionCode 23), debug APK.
- `lintDebug testDebugUnitTest assembleDebug` green; **260 unit tests**, 0 lint errors
  (4 pre-existing icon warnings).
- Permissions unchanged: `RECEIVE_SMS`, `READ_SMS`, `INTERNET` only.
- No analytics, no cloud sync, `allowBackup=false`; all data stays on the device.
