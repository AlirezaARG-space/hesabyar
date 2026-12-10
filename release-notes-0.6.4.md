# HesabYar 0.6.4

Stepping back through months now keeps working on every screen. The arrows no longer slide
sideways when the month name changes width, which is why repeated taps used to stop at a month.

## What changed

- **Month arrows are pinned.** On the transactions screen the previous/next buttons now sit at
  the screen edges and the month label takes the middle. Previously the whole row was centered,
  so a longer name such as «اردیبهشت» moved the button under your finger and the next tap missed.
- **Stable in every state.** In «همه ماه‌ها» mode the arrows stay in place (disabled) and the
  toggle has its own line, so switching modes does not move the controls.
- **Hand navigation reaches the imported history.** From the current month you can now step back
  past 1404 to 1402/1403 and see each month's rows, instead of relying only on «همه ماه‌ها».

## How to use

1. Install 0.6.4 over 0.6.3; data and lock settings are preserved.
2. Open **تراکنش‌ها** and tap the right arrow repeatedly. The label changes every tap, all the way
   back to the oldest imported transaction.
3. «همه ماه‌ها» still shows the complete list and its totals.

## Verified

- `lintDebug testDebugUnitTest assembleDebug` green; **237 unit tests**, 0 lint errors.
- Emulator: 60 consecutive taps from آذر ۱۴۰۵ reached آذر ۱۴۰۰ without the button moving, and
  بهمن ۱۴۰۱ displayed its imported rows.

## Build details

- Version `0.6.4` (versionCode 17), debug APK.
- Permissions unchanged: `RECEIVE_SMS`, `READ_SMS`, `INTERNET` only.
- No analytics, no cloud sync, `allowBackup=false`; all data stays on the device.
