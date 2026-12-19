# HesabYar 1.11.0

Settings is now a **sectionized accordion menu**: one rounded list of rows (icon, title, short
end-aligned summary, chevron), collapsed by default; tap a row to expand that section and
collapse the others — matching the reference image.

## What changed

- **Accordion Settings list:** replaced the stacked cards and group titles with a single rounded
  bordered list of `SettingsExpandableRow`s:
  - icon at the leading edge,
  - bold section title,
  - short end-aligned summary (shows live state where useful),
  - chevron that flips when the section opens.
  - All sections start **collapsed**; opening one closes the previously open section. The open
    section is saved across configuration changes.
- **Sections in order:**
  1. **امنیت** — «قفل برنامه، رمز و حریم خصوصی»: app lock, unlock method, change password,
     privacy mode.
  2. **پیامک‌های بانکی** — «فعال • همگام‌سازی و فرستنده‌ها» (or needs-permission state): SMS
     permission, historical sync, review queue, always-from-latest-SMS balance note, and the
     «شناسه‌های فرستندهٔ شناسایی‌شده» block (still only senders with ≥3 messages).
  3. **پشتیبان‌گیری و خروجی** — «پشتیبان JSON و خروجی CSV»: create/restore JSON backup and CSV
     export.
  4. **شغل و درآمد** — «پیشنهاد سقف اضافه برداشت» / «ثبت‌شده • پیشنهاد سقف»: income profile card
     and edit dialog.
  5. **ظاهر و نمایش** — «ظاهر برنامه و واحد مبالغ»: theme chips and Toman/Rial unit chips.
  6. **درباره و به‌روزرسانی** — «نسخه X • بررسی به‌روزرسانی»: About card plus the update check
     card at the bottom, with current version, status, «بررسی به‌روزرسانی»/«بررسی دوباره» and
     «دریافت نسخهٔ جدید» when available.
- **Clean expanded content:** inner setting cards now accept `embedded = true` and render via
  `SettingsBlock` without their own outer card/header, so expanding a section does not repeat its
  title. Standalone styling is kept for non-embedded usage.
- The privacy hero card stays at the top above the accordion list.
- **No schema change** (still v11), **no new permissions, dependencies or network calls**; all
  existing data and behaviours are unchanged.

## Verified on the emulator

Installed `1.11.0-debug` (versionCode 48) over `1.10.0-debug` on the Android 9 LDPlayer image,
targeting only `emulator-5554`.

- Settings opened showing six **collapsed** rows with icons, titles, summaries and chevrons:
  «امنیت»، «پیامک‌های بانکی»، «پشتیبان‌گیری و خروجی»، «شغل و درآمد»، «ظاهر و نمایش»،
  «درباره و به‌روزرسانی».
- Tapping «امنیت» expanded lock/privacy switches inline without a duplicated «امنیت» header;
  other rows stayed collapsed.
- Tapping «ظاهر و نمایش» collapsed امنیت and expanded theme chips (سیستم/روشن/تیره) + unit chips
  (تومان/ریال) with labels.
- Tapping «درباره و به‌روزرسانی» showed About, current version, «برنامه به‌روز است (آخرین نسخه:
  1.10.0)» (before publishing 1.11.0) and «بررسی دوباره» inline.
- Tapping «پیامک‌های بانکی» showed SMS status, sync/review buttons and the detected-senders
  block with the ≥3-message note.
- Database untouched: schema v11, 3 accounts, 6105 transactions.

## Build details

- Version `1.11.0` (versionCode 48). Room schema **v11** (`11.json`), unchanged.
- `lintDebug testDebugUnitTest assembleDebug assembleRelease` green; **458 unit tests**, 0
  failures. Lint: 0 errors, 55 warnings (51 dependency/AGP update notices + 4 pre-existing
  manifest/SDK notices; the portrait-lock notice is suppressed intentionally).
- **Release APK** (`app-release.apk`, package `ir.hesabyar.app`, versionName `1.11.0`,
  versionCode 48): 3,836,633 bytes, SHA-256
  `9EDF03B37D2C56A80C5AD1815F0B68A0CF5CCAAD144968DC9E3B17CF67B1DB46`; signed with the project
  release key (certificate SHA-256
  `995a9b80467f21ff49f9ed0c2af55ec7c80c5963e8b4e5a8958b7f353bad5510`).
- **Debug APK** (`app-debug.apk`, package `ir.hesabyar.app.debug`, versionName `1.11.0-debug`,
  versionCode 48): 22,872,167 bytes, SHA-256
  `B0FC99EBD250AA265EF93BCB649E18856FD8E11165BB34711561EB93F4408520`.

## Notes

- Only one section is open at a time to keep the Settings screen compact like the reference.
- The app stays portrait-only from v1.9.0; the Settings list is aligned for RTL with the icon at
  the leading edge and the summary/chevron at the trailing edge.
