# HesabYar 1.9.0

A cleaner Settings layout, quieter SMS sender selection, and portrait-locked screen orientation
so auto-rotate never asks you to unlock again.

## What's new

- **Settings reorganized into clear sections** (`SettingsSectionTitle`):
  - **«امنیت و داده‌های مهم»** at the top:
    1. امنیت (app lock, privacy mode)
    2. خودکارسازی پیامک بانکی (permission, auto-apply SMS balance, historical sync, review)
    3. شناسه‌های فرستندهٔ شناسایی‌شده
    4. پشتیبان‌گیری و خروجی (JSON backup/restore + CSV)
  - **«شخصی‌سازی و نمایش»** next:
    1. شغل و درآمد ماهانه (income profile for overdraft suggestions)
    2. ظاهر برنامه (light/dark/system theme)
    3. واحد نمایش مبالغ (Toman/Rial)
  - **«درباره و به‌روزرسانی»** at the bottom:
    1. درباره حساب‌یار
    2. **به‌روزرسانی برنامه** (current version + «بررسی به‌روزرسانی»/«بررسی دوباره») — now the
       last card in Settings, separate from the important security/SMS/backup cards.
- **Hide 1–2 message SMS senders everywhere you select a sender.**
  - Real banks send many messages; senders seen only once or twice are almost always personal
    numbers or one-off services. `BankSmsSenders.MIN_BANK_SENDER_MESSAGES = 3` now defines the
    threshold.
  - The account form / onboarding sender sheet («انتخاب شناسه از پیامک‌های گوشی») scans the
    inbox as before but **excludes any sender with fewer than 3 bank-like messages**
    (`LoadSmsSenderCandidatesUseCase`). Its copy now says only senders with at least 3 messages
    are shown, and the empty state explains the same.
  - The Settings «شناسه‌های فرستندهٔ شناسایی‌شده» card also hides senders with fewer than 3
    messages, and its empty/subtitle copy mentions the 3-message rule.
  - Manual entry in the sender sheet remains available for a legitimate bank sender that has
    only sent one or two messages so far. Raw SMS bodies are still never stored, logged or sent
    to the UI — only sender ID, derived bank name and count.
- **Portrait lock (no rotation re-lock).** `MainActivity` now declares
  `android:screenOrientation="portrait"` in `AndroidManifest.xml`. With auto-rotate turned on,
  the phone keeps the app in portrait: the activity is not recreated by rotation and the app
  lock is not re-triggered just from turning the phone.
- **No schema change** (still Room v11), **no new permissions**, **no new dependencies**, **no new
  network calls**. All previous 1.8.0 data (accounts, banks, transactions, settings) is untouched.

## Verified on the emulator

- Installed `1.9.0-debug` (versionCode 46) over `1.8.0-debug` on the LDPlayer Android 9 image,
  targeting only `emulator-5554`.
- Settings screen showed the three section titles in order:
  «امنیت و داده‌های مهم» → «شخصی‌سازی و نمایش» → «درباره و به‌روزرسانی», with the update card at
  the very bottom after the About card.
- Sender picker / detected senders filtering was exercised through unit tests (3+ kept, 1–2
  hidden) and the emulator's existing Melli sender (thousands of messages) still appears; manual
  entry remains available.
- Manifest/activity check confirmed `screenOrientation = portrait` and the app stays in portrait
  when the device rotation setting changes.
- Database remained untouched: schema v11, 3 accounts, 6105 transactions, `integrity_check = ok`.

## Build details

- Version `1.9.0` (versionCode 46). Room schema **v11** (`11.json`), unchanged.
- `lintDebug testDebugUnitTest assembleDebug assembleRelease` green; **457 unit tests**, 0
  failures (updated 3-message fixtures in `AccountFormViewModelTest` / `OnboardingViewModelTest`
  / `LoadSmsSenderCandidatesUseCaseTest` plus a new 1–2-message exclusion test). Lint: 0 errors,
  55 warnings (51 dependency/AGP update notices + 4 pre-existing manifest/SDK notices; the
  intentional portrait-lock notice is suppressed on `MainActivity` with `tools:ignore`).
- **Release APK** (`app-release.apk`, package `ir.hesabyar.app`, versionName `1.9.0`,
  versionCode 46): 3,836,637 bytes, SHA-256
  `6C1CD3F0562833612037544085E866DB99FAFF77F2801524202272394CE94C94`; signed with the project
  release key (certificate SHA-256
  `995a9b80467f21ff49f9ed0c2af55ec7c80c5963e8b4e5a8958b7f353bad5510`).
- **Debug APK** (`app-debug.apk`, package `ir.hesabyar.app.debug`, versionName `1.9.0-debug`,
  versionCode 46): 22,855,779 bytes, SHA-256
  `74B0118ED58F8D64ABA038D9E60B7D8256C97CB62B46880BA3FA9FBD0EB7B3D5`.

## Notes

- Hidden 1–2 message senders are excluded only from the selection lists; if your bank only sent
  one or two messages so far, type its sender ID in the sheet's manual-entry field (the same
  sender ID shown in your SMS app).
- Portrait orientation is fixed at the activity level; tablets/landscape layouts are not offered
  by design in this release.
