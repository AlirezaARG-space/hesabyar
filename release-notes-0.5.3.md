# HesabYar 0.5.3

Fixes historical sync stopping months in the past: it now always reads the **newest**
messages in the inbox first, so today's bank SMS are imported.

## The problem

The inbox query asked for the last 365 days in **oldest-first** order and stopped after
2,000 messages. On a phone that receives a lot of SMS (OTP codes, promotions, several
banks), those 2,000 slots were used up by messages from months ago, and every newer
message — including today's — was silently never read.

That is why the newest transaction could be stuck at **۲۰ خرداد** while the device was
already at **۱۸ آذر**. The dates were not parsed wrong; the messages were never scanned.
The sync summary only counted the 2,000 messages it did read, so nothing looked broken.

## What changed

- **Newest first.** The inbox is read from newest to oldest, then reversed for ingest.
  If the cap is ever hit, it is the oldest messages that are dropped, never today's.
- **Cap raised to 5,000 messages.** Enough headroom for a full year of heavy SMS use,
  still bounded so a pathological inbox cannot stall the app.
- **Clock-skew grace.** The sync window now includes messages up to five minutes after
  the current time, for timestamps written by the network rather than the device clock.
- No permission, schema, storage or privacy change. SMS bodies are still only parsed in
  memory and never persisted or logged.

## How to fix your install

1. Install 0.5.3 over the current build.
2. Open **تنظیمات** and run **همگام‌سازی پیامک‌های قبلی** once.
3. The summary's *بررسی‌شده* count should now be larger, and messages from today should
   appear at the top of **تراکنش‌ها** under **امروز**.
4. The account balance still follows the latest `مانده` in the thread.

Messages that were already imported keep their original date and hash, so the sync will
report them as duplicates — that is expected. Only the newly reached messages are added.

## Build details

- Version `0.5.3` (versionCode 10), debug APK.
- Permissions unchanged: `RECEIVE_SMS`, `READ_SMS`, `INTERNET` only.
- No analytics, no cloud sync, `allowBackup=false`; all data stays on the device.
- Unit tests: 167 total, all passing.
