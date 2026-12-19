# HesabYar 1.10.0

جاری accounts now work with a **pure ceiling-based overdraft** (no profit/interest for now),
SMS **negative `مانده`** values are fully supported, each account's balance always comes from the
**latest SMS of that account**, and negative accounts show **«قابل استفاده»** remaining credit.

## What's new

- **Profit/interest removed for now (سقف اضافه برداشت kept).**
  - The account form and first-account onboarding step no longer show the annual rate field; for
    جاری accounts you only set «سقف اضافه برداشت».
  - The simulator («شبیه‌ساز اضافه برداشت») no longer shows or calculates interest: it now simply
    projects spending until the next income, the lowest balance, maximum overdraft, days in
    overdraft, final balance after income, whether the ceiling is exceeded and whether income
    clears the debt.
  - The CURRENT account description no longer mentions «سود». The old rate column stays in the
    database/backups silently at its default for backward compatibility (Room schema still v11 —
    no migration, no data change).
- **Negative SMS `مانده` is parsed.** Bank messages where the reported balance is negative now
  work in all common shapes:
  - leading minus: `مانده: -7,000,000 ریال`
  - trailing minus: `مانده: 70,000,000- ریال` (or after the currency)
  - Persian digits and Unicode minus: `موجودی: −۷,۰۰۰,۰۰۰ ریال`
  - Toman (`تومان`/`تومن`) and bare-Rial (`مانده: -7,000,000`) forms
  - zero balance (`مانده: 0 ریال`)
  Transaction amounts stay positive and are never confused with the reported balance.
- **Balance always follows the latest SMS of its account.**
  - Removed the «ثبت خودکار ماندهٔ بانک» switch: every matched SMS that reports a `مانده` now
    always sets that account's balance to the reported value — including negative balances —
    and writes a resolved `AUTO_APPLIED` audit record when it differs from the computed balance.
  - Re-synced/duplicate messages also apply their reported balance.
  - Historical sync sorts inbox messages oldest-first so the newest message of each account is
    applied last and wins; manually assigning a queued SMS applies its reported balance too.
  - The Settings SMS card now explains this instead of showing a toggle.
  - The ledger remains additive between SMSes: salary 27M raises the account to 27M; spending
    within the ceiling can take it negative; next month's 27M salary adds to a −7M balance and
    produces **20M**, never resetting to 27M.
- **«قابل استفاده» remaining-credit display.**
  - Remaining usable credit = `ceiling + balance` (never below zero). Example: ceiling **14M** and
    balance **−7M** → **«قابل استفاده: ۷,۰۰۰,۰۰۰ تومان»**.
  - Shown on negative جاری account rows (alongside «بدهی اضافه برداشت: … از سقف …»), on the bank
    card header («حساب جاری — قابل استفاده: …»), inside the account edit form's overdraft panel
    («قابل استفاده از سقف اضافه برداشت») and in the add-transaction sheet. Privacy mode masks
    all of these amounts.
- **Unchanged rules:** only جاری accounts can go negative and only down to their ceiling;
  کوتاه‌مدت/قرض‌الحسنه stay non-negative; income is never blocked; manual expenses, edits, deletes
  and transfers still respect the ceiling; untouched negative balances stay exact when editing.
- **No schema change** (v11), **no new permissions**, **no new dependencies**, **no new network
  calls**.

## Verified on the emulator

Installed `1.10.0-debug` (versionCode 47) over `1.9.0-debug` on the Android 9 LDPlayer image,
targeting only `emulator-5554`.

- Temporarily set account 1 to جاری with ceiling 140,000,000 Rials (14M Toman) and balance
  −70,000,000 Rials (−7M Toman):
  - Accounts list showed «بدهی اضافه برداشت: ۷,۰۰۰,۰۰۰ تومان از سقف ۱۴,۰۰۰,۰۰۰» and
    **«قابل استفاده: ۷,۰۰۰,۰۰۰ تومان»** with the negative balance in red.
  - Edit form showed only «سقف اضافه برداشت (تومان)» = ۱۴,۰۰۰,۰۰۰ and
    «قابل استفاده از سقف اضافه برداشت» = ۷,۰۰۰,۰۰۰ تومان; no rate/سود field; button label
    «شبیه‌ساز اضافه برداشت».
  - Simulator sheet showed «موجودی فعلی: -۷,۰۰۰,۰۰۰ تومان • سقف اضافه برداشت: ۱۴,۰۰۰,۰۰۰ تومان»
    with no interest row/rate; entering 20,000,000 Toman spending produced lowest −27,000,000,
    maximum overdraft 27,000,000, 30 days in overdraft, final −27,000,000 and the ceiling-exceeded
    warning (income field blank).
- Settings SMS card shows «موجودی هر حساب همیشه از آخرین «ماندهٔ» گزارش‌شده در پیامک همان حساب
  تنظیم می‌شود؛ حتی اگر منفی باشد (با ثبت سابقه).» and has no auto-apply switch.
- Restored account 1 to baseline (balance 15,999,000 Rials, ceiling 0, rate default 2400);
  database remained schema v11 with 3 accounts, 6105 transactions and previous balances.

## Build details

- Version `1.10.0` (versionCode 47). Room schema **v11** (`11.json`), unchanged.
- `lintDebug testDebugUnitTest assembleDebug assembleRelease` green; **458 unit tests**, 0
  failures. Lint: 0 errors, 55 warnings (51 dependency/AGP update notices + 4 pre-existing
  manifest/SDK notices; the portrait-lock notice is suppressed intentionally).
- **Release APK** (`app-release.apk`, package `ir.hesabyar.app`, versionName `1.10.0`,
  versionCode 47): 3,836,633 bytes, SHA-256
  `9216B5C4FFE2EDE044410FEA283C177EA8660BDCBAF71318E69D29EEA4DC1007`; signed with the project
  release key (certificate SHA-256
  `995a9b80467f21ff49f9ed0c2af55ec7c80c5963e8b4e5a8958b7f353bad5510`).
- **Debug APK** (`app-debug.apk`, package `ir.hesabyar.app.debug`, versionName `1.10.0-debug`,
  versionCode 47): 22,855,783 bytes, SHA-256
  `F4E922378B287C73C2AD572E9A073B109DF65B4500DABA48015EE8C6B199923D`.

## Notes

- Profit/interest on overdraft is intentionally not modelled for now; the hidden rate column and
  backup field remain for compatibility and will be reused if interest returns later.
- Because the latest SMS `مانده` is now mandatory and authoritative, a manual balance edit can be
  overwritten by the next SMS sync/re-sync of that account (each change keeps a resolved audit
  record). SMS messages without a transaction amount are still ignored by the parser.
- The simulator is read-only; nothing is posted to accounts or transactions and inputs are never
  saved.
