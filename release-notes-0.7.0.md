# HesabYar 0.7.0

Phase 4 begins: monthly category budgets. Give any expense category a monthly ceiling and the
dashboard and a dedicated screen show spend, remaining and over-budget categories for the current
Jalali month.

## What changed

- **Budget per expense category.** A new «بودجه ماهانه» screen lists every expense category, shows
  this month's spending, and opens a dialog to set, edit or clear the monthly limit
  (`monthlyBudgetRials`, stored in Rials). Amounts follow the «واحد نمایش مبالغ» setting (Toman by
  default) and the field echoes the amount in Persian words.
- **Progress for the current Jalali month.** A pure `BudgetCalculator` sums only `EXPENSE`
  transactions that carry the category inside the selected month. Income, internal transfers,
  uncategorized spending and other months are excluded. Each row shows spent/limit, remaining and a
  percentage; over-budget rows turn red and are sorted first.
- **Dashboard card.** «بودجه این ماه» sits under the monthly totals: combined spent/limit, progress
  bar, remaining or the over-budget amount, and the top three categories by usage. It follows the
  selected card, like the rest of the dashboard.
- **Privacy mode** masks every budget amount just like balances.
- **Tests.** `BudgetCalculatorTest` covers combined totals, remaining, percentages, over-budget
  ordering, exclusion of income/transfers/other months/uncategorized rows, and zero or missing
  limits. `DashboardViewModelTest` verifies the card totals and per-card scoping.

## Not in this release

80%/100% local notifications (channel, Android 13 permission and once-per-threshold persistence)
are planned for 0.7.1 so this release stays reviewable.

## Verified on the emulator

- Opened «بودجه ماهانه», set a 2,000,000 Toman limit on «آموزش»: the summary card and row showed
  `۰ از ۲,۰۰۰,۰۰۰ تومان`, remaining 2,000,000 Toman and ۰٪.
- Added a synthetic 2,500,000 Toman categorized expense (then removed it): the card showed
  `۲,۵۰۰,۰۰۰ از ۲,۰۰۰,۰۰۰ تومان`, `۱۲۵٪` and «بیش از بودجه: ۵۰۰,۰۰۰ تومان» in the error colour.
- The dashboard card reflected the same numbers after scrolling past the floating action button.
- No real SMS text, sender suffix or real balance was used in these checks.

## Build details

- Version `0.7.0` (versionCode 22), debug APK.
- `lintDebug testDebugUnitTest assembleDebug` green; **259 unit tests**, 0 lint errors
  (4 pre-existing icon warnings).
- Permissions unchanged: `RECEIVE_SMS`, `READ_SMS`, `INTERNET` only.
- No analytics, no cloud sync, `allowBackup=false`; all data stays on the device.
