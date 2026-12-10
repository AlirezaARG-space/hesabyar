# HesabYar 0.6.2

The app lock is rebuilt around a mandatory app password, and the historical SMS report now shows
exactly where a gap comes from.

## What changed

- **The app password is the primary lock.** When the lock is on, an app password is required.
  Fingerprint/face and an optional 3×3 pattern are shortcuts on the lock screen; the password
  always remains available.
- **Forgot password without losing data.** «رمز را فراموش کرده‌ام» verifies the phone's own screen
  lock (PIN/pattern/password), then lets you set a new app password. The database is never touched.
- **Only hashes are stored.** The password and pattern are stored as salted PBKDF2-HMAC-SHA256
  hashes (120,000 iterations); the secret itself is never written or logged.
- **Legacy installs migrate once.** An install that only had the old device-credential lock shows
  a one-time notice to create an app password.
- **SMS sync reports both ends.** The summary now shows «قدیمی‌ترین پیامک بررسی‌شده» and
  «قدیمی‌ترین تراکنش ثبت‌شده». If the inbox was read back to 1402 but the oldest inserted
  transaction is 1404, the gap is sender-ID routing, not a reader limit; the summary says to add
  the sender ID and sync again.
- **A no-op resync no longer claims nothing was recorded.** When everything was already imported
  and only duplicates were found, the misleading «هیچ تراکنشی … ثبت نشد» line is gone.

## How to use

1. Install 0.6.2 over 0.6.1; data and lock settings are preserved.
2. If the lock is on and no app password exists yet, create one when prompted.
3. Run **تنظیمات → همگام‌سازی پیامک‌های قبلی** once after upgrading from a build older than 0.6.0,
   then compare the two «قدیمی‌ترین …» lines to check whether the reader reached 1402.

## Verified

- `lintDebug testDebugUnitTest assembleDebug` green; **232 unit tests**, 0 lint errors.
- Emulator end-to-end: onboarding password setup, wrong/right password, pattern draw, password
  change, disable, and legacy-lock migration.
- Emulator with 6,100 messages: the reader scanned back to 1401 and imported 6,000 synthetic
  transactions with no 5,000-message cap; a second run reports them as duplicates.

## Build details

- Version `0.6.2` (versionCode 15), debug APK.
- Permissions unchanged: `RECEIVE_SMS`, `READ_SMS`, `INTERNET` only.
- No analytics, no cloud sync, `allowBackup=false`; all data stays on the device.
