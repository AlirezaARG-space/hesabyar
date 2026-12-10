# HesabYar 0.6.7

A small settings cleanup on top of 0.6.6.

## What changed

- **One «روش ورود» dropdown.** The lock card used two separate switches for fingerprint/face and
  pattern, next to the password switch, the change-password button and the privacy switch. Those
  shortcuts are now a single dropdown:
  - فقط رمز برنامه
  - رمز + اثر انگشت/چهره
  - رمز + الگو
  - رمز + اثر انگشت/چهره + الگو

  The app password is still mandatory and always works. Fingerprint/face options are hidden when
  the device has no enrolled sensor, and choosing «رمز + الگو» still opens the 3×3 pattern setup.
- **Shared dropdown component.** Multi-choice settings rows now use the same exposed dropdown as
  the dashboard's card picker, so the security card fits a phone screen without a wall of switches.
- Theme (ظاهر برنامه) and amount unit (واحد نمایش مبالغ) keep their chips — they are short and
  read well as a row.

## Verified

- `lintDebug testDebugUnitTest assembleDebug` green; **249 unit tests**, 0 lint errors.
- Emulator with three Melli cards (`۴۶۶۳`, `۳۴۸۹`, `۵۱۲۷`): the dashboard card picker switches the
  balance, income/expense and recent rows per card, and the new lock dropdown lists only the
  shortcuts this emulator supports.

## Build details

- Version `0.6.7` (versionCode 20), debug APK.
- Permissions unchanged: `RECEIVE_SMS`, `READ_SMS`, `INTERNET` only.
- No analytics, no cloud sync, `allowBackup=false`; all data stays on the device.
