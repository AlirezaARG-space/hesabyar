# HesabYar 0.5.4

Every transaction format in a real Bank Melli SMS thread now imports, including messages
whose amount has no `ریال`/`تومان` unit after a label the parser did not know.

## The problem

Bank Melli writes the amount as a bare number, and the word before it changes over time:

```
حواله پل:10,000,000+
انتقالی:20,000,000+
خريداينترنتي:1,950,000-
خريد شارژ:789,000-
```

Older builds only recognised `مبلغ`, `برداشت`, `خرید`, `انتقال`, `پرداخت`, `واریز`, `کسر`
and `افزایش` in that position. Because the label did not match, the whole message was
ignored even though its sender was registered on the account — the sync summary counted it
as «نادیده‌گرفته» and the balance could not follow.

## What changed

- **More bare-amount labels.** `حواله پل`, `حواله`, `انتقالی`, `خریداینترنتی` (with or
  without the space, and with Arabic `ي`/`ك`) and `خرید شارژ` are recognised, matching the
  labels Bank Melli actually sends.
- **Signed fallback for unknown labels.** A bare number that carries an explicit trailing
  `+`/`-` is accepted as the amount even when the word before it is new to the parser. The
  sign may not be followed by a digit, so the dash inside `0917-09:58` and `1405/04/01` is
  never mistaken for a minus.
- **Direction for unsigned transfers.** Old-format messages such as
  `انتقال: 5,500,000` have no sign. When the bank also reports `مانده`, and the difference
  from the account's current balance equals the amount, that difference decides
  income/expense instead of the keyword. An explicit sign always wins.
- **Verified against the real thread.** A Bank Melli conversation with 100 messages was
  imported on a clean install: 99 transactions inserted, 1 ignored (the account-opening
  notice, which has no amount), and the final balance equals the newest `مانده`. The same
  run confirmed the `حساب` suffix routing and the `+`/`-` direction on the newest messages.
- **No privacy change.** SMS bodies are still parsed in memory only and never persisted or
  logged; only the hash is stored. No permission or schema change.

## How to use

1. Install 0.5.4 over the current build.
2. Open **تنظیمات** and run **همگام‌سازی پیامک‌های قبلی** once.
3. Messages that older builds ignored now appear in **تراکنش‌ها** with their own date, and
   the account balance follows the latest `مانده`.

Already imported messages keep their hash and are reported as duplicates on the next sync;
that is expected and does not double-count.

## Build details

- Version `0.5.4` (versionCode 11), debug APK.
- Permissions unchanged: `RECEIVE_SMS`, `READ_SMS`, `INTERNET` only.
- No analytics, no cloud sync, `allowBackup=false`; all data stays on the device.
- Unit tests: 175 total, all passing; `lintDebug` clean.
