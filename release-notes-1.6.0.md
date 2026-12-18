# HesabYar 1.6.0

Iranian **account types** (جاری / کوتاه‌مدت / قرض‌الحسنه), **overdraft (اضافه برداشت)** only for
«جاری» accounts, an **income profile** asked at onboarding, and a built-in **overdraft simulator**.

## What's new

- **Account types.** Each bank account now has a type chosen in the account form (and in the
  first-account onboarding step):
  - **جاری (CURRENT)** — cheque/current account. Only this type may go negative, down to the
    agreed **overdraft ceiling (سقف اضافه برداشت)**; the bank charges profit/interest on the
    negative balance.
  - **کوتاه‌مدت (SHORT_TERM)** — short-term deposit; earns profit and **cannot go negative**.
  - **قرض‌الحسنه (QARZ_AL_HASANEH)** — interest-free account; **cannot go negative**.
  - Account rows show a coloured type badge; جاری rows also show «سقف اضافه برداشت» and, when
    negative, «بدهی اضافه برداشت: … از سقف …» with the balance in red (masked in privacy mode).
- **Overdraft ceiling and annual rate (جاری only).** In the form choose the type, then enter:
  - «سقف اضافه برداشت (تومان)» — blank/0 means **no overdraft**;
  - «نرخ سود سالانه اضافه برداشت (٪)» — default **24%**, editable 0–100%.
  Both are editable assumptions, shown with a note that the real ceiling and rate come from the
  bank contract. Switching to کوتاه‌مدت or قرض‌الحسنه clears the ceiling; a negative balance cannot
  be moved to a type without overdraft, and the ceiling cannot be lowered below the current debt.
- **Income profile at the start (onboarding + Settings).** After the name, onboarding asks
  «درآمد شما»:
  - **کارمند / حقوق ثابت** — fixed monthly salary, or
  - **آزادکار / درآمد متغیر** — freelancer / variable monthly income,
  plus the monthly amount in the selected display unit (required). Nothing is sent anywhere; the
  profile is stored only in local preferences. Existing installs can edit it in Settings →
  «شغل و درآمد ماهانه».
- **Suggested ceiling (always editable).** The app applies simple heuristics and clearly labels
  them as suggestions:
  - fixed-salary employee → **3× monthly salary**;
  - freelancer / variable income → **1× average monthly income**.
  A «اعمال پیشنهاد» button fills the ceiling; onboarding pre-fills it once and you can change or
  clear it. You can also open the account edit form and type any ceiling directly.
- **Overdraft simulator.** In the جاری form, «شبیه‌ساز اضافه برداشت و سود» opens a read-only
  bottom sheet that asks for spending before the next income (and days until income, 1–90; the
  income field defaults to your saved monthly income). It spreads the spending evenly over the
  days, accrues daily profit at the account's rate while the balance is negative, then adds the
  next income, reporting:
  - lowest balance and maximum overdraft,
  - approximate accrued profit,
  - days spent in overdraft,
  - balance after the next income and whether the income clears the debt,
  - a clear warning when the scenario would exceed the ceiling (or when the account has no
    ceiling and would be rejected).
  Nothing is written to accounts or transactions and inputs are never saved.
- **Enforced rules for manual money movements.** Manual expenses, transfers, edits and deletion of
  income rows check the account's type and ceiling:
  - a جاری account may go negative only while `balance ≥ -ceiling`; a جاری account with ceiling 0
    and every کوتاه‌مدت / قرض‌الحسنه account must stay ≥ 0;
  - a rejected attempt shows the reason (for example «مبلغ از سقف اضافه برداشت این حساب بیشتر
    است.» or «این حساب «کوتاه‌مدت» است و امکان اضافه برداشت ندارد؛ موجودی کافی نیست.») and stores
    nothing;
  - income is never blocked; SMS-ingested rows (`isManual = false`) keep their existing bypass
    because the bank balance reported by SMS is the source of truth;
  - editing an account without touching the balance keeps a negative balance exact.
- **Schema v11 and backup.** `MIGRATION_10_11` adds `accountType` (default `CURRENT`),
  `overdraftLimitRials` (default 0) and `overdraftRateBps` (default 2400) to `accounts`; exported
  `11.json` is committed, with no destructive fallback. Existing accounts become جاری with no
  ceiling (so they cannot go negative until you set one in the account edit form). JSON backups
  include the new fields; older backups missing them restore `CURRENT`/0/2400 and invalid
  overdraft data is rejected.

## Assumption for review

No single universal Iranian overdraft percentage is published: general descriptions of Iranian
current accounts (for example Wikipedia's حساب جاری / بیش‌برداشت and Banking in Iran pages)
confirm that a current account may carry an agreed overdraft ceiling with profit/interest on the
negative balance, but the ceiling and rate are set by each bank per contract/facility. This
release therefore does **not** claim a bank-quoted default: it uses an **editable 24% annual
rate** and **3× salary / 1× income** heuristic ceilings, all clearly labelled and editable. Review
these assumptions on the device and tell us the values/limits you want changed.

## Verified on the emulator

Installed `1.6.0-debug` (versionCode 42) over `1.5.0-debug` on the Android 9 LDPlayer image with
only `emulator-5554` targeted.

- **Migration 10→11:** `PRAGMA user_version` became 11; `PRAGMA integrity_check` = `ok`;
  the 3 existing accounts were preserved with balances 15,999,000 / 5,500,000 / 6,500,000 Rials
  and migrated to `CURRENT` / limit 0 / rate 2400; 6105 transactions and existing categories,
  budgets and buckets stayed intact.
- **Onboarding / Settings income profile:** Settings showed «شغل و درآمد ماهانه» with a «ثبت»
  action; choosing «کارمند / حقوق ثابت» and entering 20,000,000 Toman previewed «پیشنهاد سقف
  اضافه برداشت: ۶۰,۰۰۰,۰۰۰ تومان (3 برابر حقوق ماهانه (کارمند))», saved
  `income_type=FIXED_SALARY` / `monthly_income_rials=200000000`, and the card showed the saved
  profile and suggestion.
- **Account form + ceiling:** opened the first account, saw the three type cards and the جاری
  overdraft panel with the 24% rate default; tapped «اعمال پیشنهاد», which filled 60,000,000
  Toman; saved and confirmed `overdraftLimitRials = 600000000`, `overdraftRateBps = 2400`. The
  accounts list then showed «جاری» and «سقف اضافه برداشت: ۶۰,۰۰۰,۰۰۰ تومان».
- **Simulator:** opened «شبیه‌ساز اضافه برداشت و سود» with 20,000,000 Toman next income, entered
  25,000,000 Toman spending over 30 days and got: lowest balance −23,625,173 Toman, maximum
  overdraft 23,625,173, approximate profit 225,073 Toman, 29 days in overdraft, balance after
  income −3,625,173 Toman, with the warning that the next income does not clear the remaining
  debt. No transaction or balance changed.
- **Negative جاری expense within the ceiling:** added a 20,000,000 Toman manual expense on the
  جاری account (balance went to −184,001,000 Rials, within the −600,000,000 ceiling); then added
  40,000,000 Toman (balance −584,001,000 Rials, still within the ceiling) — both stored.
- **Ceiling rejection:** a 50,000,000 Toman expense was refused with «مبلغ از سقف اضافه برداشت
  این حساب بیشتر است.» and neither the transaction count nor the balance changed.
- **Non-current rejection:** switched the second account to «کوتاه‌مدت», then tried a 1,000,000
  Toman expense against its 550,000 Toman balance; it was refused with «این حساب «کوتاه‌مدت» است و
  امکان اضافه برداشت ندارد؛ موجودی کافی نیست.» and nothing changed.
- **Privacy mode:** with privacy on, negative balances, ceilings, debt lines and the total all
  rendered as `••••••`. Turned privacy back off afterwards.
- Onboarding's new income step («کارمند / حقوق ثابت» vs «آزادکار / درآمد متغیر», required amount,
  pre-filled suggestion) and the first-account type/overdraft controls are covered by
  `OnboardingViewModelTest` (the emulator already has accounts, so onboarding goes straight to
  ready there).
- **Cleanup:** deleted the two test transactions, restored the first account to balance
  15,999,000 Rials / limit 0 / rate 2400 and the second to `CURRENT` / limit 0 / rate 2400, and
  removed the test income profile from preferences; final DB is schema v11 with 3 accounts, 6105
  transactions and `integrity_check = ok`.

## Build details

- Version `1.6.0` (versionCode 42). Room schema **v11** (`11.json` committed,
  `MIGRATION_10_11` registered, no destructive fallback).
- `lintDebug testDebugUnitTest assembleDebug assembleRelease` green; **440 unit tests**, 0
  failures. Lint: 0 errors, 54 warnings (the same 51 dependency/AGP notices plus 3 pre-existing
  manifest/SDK notices), same as 1.5.0.
- **Release APK** (`app-release.apk`, package `ir.hesabyar.app`, versionName `1.6.0`,
  versionCode 42): 3,836,609 bytes, SHA-256
  `E7AFCC4636A3B210DCD13D699812F31EDF7834D1D3EE4F50682BC482CC728BD9`; signed with the project
  release key (certificate SHA-256
  `995a9b80467f21ff49f9ed0c2af55ec7c80c5963e8b4e5a8958b7f353bad5510`).
- **Debug APK** (`app-debug.apk`, package `ir.hesabyar.app.debug`, versionName `1.6.0-debug`,
  versionCode 42): 23,170,738 bytes, SHA-256
  `E8FCDD1F321EDC8AD48DCCD200D61A89DE0450B2CDFFA8ADDE70C55CB72B8F94`.

## Known limitations

- Account type, ceiling, rate and income profile are user-entered; the app cannot query them from
  a bank. Existing installed accounts migrate as جاری with ceiling 0 until edited.
- The 24% rate and 3×/1× multipliers are editable heuristics for this first review, not bank
  quotes. Daily profit in the simulator is simple daily accrual rounded half-up to Rials on the
  negative balance; real banks may use different day-count conventions, fees or compounding.
- The simulator is read-only: overdraft profit is not posted as a ledger transaction (matching
  the app's manual-entry philosophy); only the negative balance itself is tracked.
- SMS-ingested expenses are not blocked by the manual overdraft policy; the bank SMS is treated
  as authoritative. The bank's reported balance may still make a جاری account negative beyond a
  user-entered ceiling and will be shown as such.
- Release APK stays on the self-managed release key (not published on Google Play); both the
  release and debug APKs are attached.
