# HesabYar 0.8.2

The savings top-up presets now use realistic amounts. The two chips add **100,000** and
**1,000,000 Toman**; because amounts are stored in Rials, the same buttons read
**1,000,000** and **10,000,000** when the display unit is Rial.

## What changed

- **Fixed presets in Rials.** The chips always contribute `1,000,000` and `10,000,000` Rials
  (100,000 and 1,000,000 Toman), independent of the display unit. Previously they added only
  100 / 1,000 of the active unit.
- **Labels follow the unit.** Each chip is formatted with the same money formatter as the rest of
  the app:
  - Toman: «+۱۰۰,۰۰۰» and «+۱,۰۰۰,۰۰۰»
  - Rial: «+۱,۰۰۰,۰۰۰» and «+۱۰,۰۰۰,۰۰۰»
- **Everything else is unchanged.** The «مبلغ دلخواه» field, the add button, the atomic
  `currentAmountRials = currentAmountRials + delta` update, the snackbar without amounts and
  privacy masking all stay as in 0.8.1.
- **No schema change** and no new permissions.

## Verified on the emulator

Installed `0.8.2-debug` (versionCode 27) in place.

- In Toman mode the goal card showed the chips as «+۱۰۰,۰۰۰» and «+۱,۰۰۰,۰۰۰».
- Switched «واحد نمایش مبالغ» to ریال: the same chips became «+۱,۰۰۰,۰۰۰» and «+۱۰,۰۰۰,۰۰۰», and
  the goal summary switched to Rials (e.g. ۶۰,۰۰۰,۰۰۰ تومان → ۶۰۰,۰۰۰,۰۰۰ ریال).
- Switched the display unit back to تومان afterwards; no goal amounts were changed by this check.
- A unit test now pins the four label combinations so the presets cannot drift again.

## Build details

- Version `0.8.2` (versionCode 27), debug APK.
- `lintDebug testDebugUnitTest assembleDebug` green; **293 unit tests**, 0 lint errors
  (5 pre-existing warnings).
- Debug APK SHA-256: `32ef5774b18b29777b7578776f412de3a8b13231bb840d4543528f9f4179a020`.
- Permissions and schema unchanged; no analytics, no cloud sync, `allowBackup=false`.
