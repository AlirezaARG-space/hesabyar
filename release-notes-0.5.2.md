# HesabYar 0.5.2

Fixes the total balance after upgrading: **موجودی کل** now takes the bank's latest `مانده`
even for SMS that were imported by older builds.

## The problem

0.5.0 taught the parser to read transaction direction but still ignored `مانده` lines that
had no `ریال`/`تومان` unit. Every message was stored as a transaction and the account
balance drifted by the transaction amounts instead of following the bank's own balance.

0.5.1 fixed the parser, but re-running **همگام‌سازی پیامک‌های قبلی** could not repair the
balance: the messages were already in the database, so they were counted as duplicates and
their `مانده` was never applied.

Example: two Melli messages (`برداشت:4,750,000-` and `انتقال:7,000,000+`) plus an opening
balance could leave the dashboard at `۸۱۵,۹۴۶ تومان` instead of the bank's own
`939,108 تومان` (`9,391,083 ریال`).

## What changed

- **Duplicates still apply `مانده`.** When a transaction with the same SMS hash already
  exists, no second transaction is created, but the reported balance is written to the
  account (when *ثبت خودکار ماندهٔ بانک* is enabled, which is the default).
- **Newest message wins.** Historical sync reads the inbox oldest-first, so the last
  `مانده` in the thread is the one left on the account — exactly what the bank shows.
- No schema or permission change; the audit table is untouched by this path to avoid
  flooding it during a full re-sync.

## How to fix your install

1. Install 0.5.2 over the current build.
2. Make sure **ثبت خودکار ماندهٔ بانک** in Settings is on (default).
3. Run **همگام‌سازی پیامک‌های قبلی** once. The summary will show the messages as
   duplicates, but the balance is corrected to the newest `مانده`.
4. **موجودی کل** should now match the bank SMS: `9,391,083 ریال` = `۹۳۹,۱۰۸ تومان` in the
   example.

Transaction rows imported by 0.5.0 with the wrong sign are not rewritten automatically.
Their balance contribution is irrelevant now because the account balance follows `مانده`;
delete/re-import them only if you want the individual rows to show the correct sign.

## Build details

- Version `0.5.2` (versionCode 9), debug APK.
- Permissions unchanged: `RECEIVE_SMS`, `READ_SMS`, `INTERNET` only.
- No analytics, no cloud sync, `allowBackup=false`; all data stays on the device.
- Unit tests: 167 total, including duplicate-SMS balance application with auto-apply on
  and off.
