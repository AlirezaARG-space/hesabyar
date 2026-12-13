# HesabYar 0.9.4

Two review fixes: each transaction now shows the time of day it happened, and the 50/30/20 amount
entry moved into a dialog so the numeric keyboard can no longer hide the digits being typed.

## What changed

- **Time of day.** Every transaction row's subtitle ends with the local time (`ملی ۵۱۲۷ • ۰۳:۱۰`),
  and the transaction detail screen gained a «ساعت» row under «تاریخ». Both use the stored
  timestamp, so SMS-imported and manual rows show real times. Times render in Persian digits and
  are unaffected by privacy mode (they are not amounts).
- **Amount entry in a dialog.** The plus button on a 50/30/20 bucket now opens a compact dialog with
  the remaining-suggestion hint and the amount field, instead of expanding the card. Dialog windows
  are repositioned by Android above the keyboard, so the typed number stays visible on small
  screens. «افزودن» validates and saves; «انصراف» or a tap outside discards the value, so every
  opening starts from zero.
- **Corrections always visible.** The per-entry list with its delete buttons is no longer hidden
  behind the inline field; it is shown on every bucket card whenever that month has entries.
- **Kept.** Month navigation (install month → today), the dashboard donut, past-deadline rejection
  for goals, per-month scoping of entries and privacy masking are unchanged.

## Verified on the emulator

Installed `0.9.4-debug` (versionCode 33) in place over `0.9.3-debug` (versionCode 32, DB v7).

- The database stayed at `PRAGMA user_version=7`; **6105** transactions, 16 categories and the three
  `bucket_entries` rows already recorded in آذر were preserved.
- The transactions list showed `ملی ۵۱۲۷ • ۰۳:۱۰` under a row and the detail screen showed
  «تاریخ ۲۰ آذر ۱۴۰۵» with «ساعت ۰۳:۱۰».
- Tapping plus on «نیازها» opened a centered dialog «افزودن مبلغ به نیازها» with the hint
  «مثلاً ۴۴,۵۱۲,۵۰۰ تومان». Typed `987654` appeared as `۹۸۷,۶۵۶` with the unit suffix visible;
  «افزودن» was disabled while the field was empty.
- «انصراف» closed the dialog without writing anything (the table still had 3 rows totalling
  `37,765,770` Rial), and reopening showed an empty field with a disabled «افزودن».
- The bucket cards listed their entries (e.g. `۲,۰۰۰,۰۰۰ تومان` with a delete button) without
  opening any editor.
- Note: the LDPlayer instance uses a hardware keyboard, so no soft IME is drawn in screenshots. The
  fix deliberately avoids layout/inset tricks: a dialog window is kept above the keyboard by the
  platform on every supported Android version.
- No `AndroidRuntime` crash; privacy was left off.

## Build details

- Version `0.9.4` (versionCode 33), debug APK.
- `lintDebug testDebugUnitTest assembleDebug` green; **318 unit tests**, 0 failures, 0 lint errors
  (5 warnings).
- Debug APK SHA-256: `DE962A067056B192B87D5BA7E46452901D847FB1683920FD52C041844D5308C9`.
- Room schema v7 unchanged (no migration this release). No new permissions, no new network calls,
  no analytics or cloud sync; `allowBackup=false`.
