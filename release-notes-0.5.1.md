# HesabYar 0.5.1

Fixes Bank Melli's real SMS layout: the direction of every transaction is written as a
trailing sign on the amount, and nothing on the line carries a currency unit.

```
بانك ملي ايران
برداشت:4,750,000-        ← هزینه
حساب:87007
مانده:320,791,083
0916-22:33
```

```
بانك ملي ايران
انتقال:7,000,000+        ← درآمد
حساب:87007
مانده:9,391,083
0917-09:58
```

## What changed

- **Trailing `+` / `-` decides the direction.** `+` is income and `-` is expense, and the
  sign overrides keywords. This matters because `انتقال` alone was previously treated as
  an expense; `انتقال:7,000,000+` is now correctly an income.
- **Balances without a unit are read as Rials.** `مانده:320,791,083` now updates the
  account balance, just like `مانده: 45,200,000 ریال` did. Only the labelled `مانده` /
  `موجودی` line is used, so dates and account numbers cannot be mistaken for it.
- **Bank Melli's `MMDD-HH:MM` date line is parsed.** `0916-22:33` becomes 16 Azar at
  22:33, with the year taken from the SMS receive time.
- **Five-digit account lines work.** `حساب:87007` provides account suffix `87007` for
  sender tie-breaks and the rotated-short-code fallback.
- Bare amounts are now limited to comma/dot grouping (e.g. `4,750,000`), so the parser
  cannot fold a following date into the amount.

## Build details

- Version `0.5.1` (versionCode 8), debug APK.
- Permissions unchanged: `RECEIVE_SMS`, `READ_SMS`, `INTERNET` only.
- No analytics, no cloud sync, `allowBackup=false`; all data stays on the device.
- Unit tests: 165 total, including both Bank Melli samples above, sign-based direction,
  bare Rial balances, and the short date/time format.

## Upgrade notes

- Install over `0.5.0` with `adb install -r` if Play Protect intervenes.
- Transactions imported by `0.5.0` from these signed messages were stored as expenses and
  are not rewritten automatically. Delete an incorrect row and run
  **همگام‌سازی پیامک‌های قبلی** again, or edit it manually.
- If a bank message still lands in the wrong direction, check whether the amount itself
  carries `+`/`-`; when it does not, the parser falls back to the keywords
  (`برداشت`, `واریز`, `خرید`, `انتقال به` …).
