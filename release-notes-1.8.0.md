# HesabYar 1.8.0

Two more banks join the catalogue: **بانک رفاه** (Refah Bank) and **بانک خاورمیانه** (Middle East
Bank), with card-BIN detection, SMS/keyword recognition, bank-picker entries, card previews and
their own original emblems.

## What's new

- **بانک رفاه (Bank Refah)**
  - Card BIN: `589463`
  - Persian name `بانک رفاه` (so SMS text containing `بانک رفاه` or `بانک رفاه کارگران` matches
    too), short name `رفاه`, English `Bank Refah`
  - Brand tile colour `#0D47A1`; original emblem: a sheltering bowl cradling a seed/sun (welfare
    and care), drawn on the same 24×24 Canvas grid as the other banks.
- **بانک خاورمیانه (Middle East Bank)**
  - Card BINs: `585947` and `505809`
  - Persian name `بانک خاورمیانه`, short name `خاورمیانه`, English `Middle East Bank`
  - Brand tile colour `#006064`; original emblem: a compass star with a solid centre diamond.
- **Where the new banks work**
  - Bank picker dialog (for card-less accounts and manual bank choice) now scrolls through all
    **15 banks**; selecting خاورمیانه shows the «بانک خاورمیانه / Middle East Bank» preview and
    card-less preview.
  - Entering a 16-digit card starting with `589463`, `585947` or `505809` auto-detects the bank,
    locks the bank picker with «بانک از روی شماره کارت تشخیص داده شد.» and updates the card
    preview.
  - SMS parser: text containing the Persian/English bank name maps to the new catalogue names,
    and card-number fallback uses the new BINs; sender-ID lookup is unchanged (use the sender
    shown in your own inbox — no invented sender IDs were added).
  - Existing accounts, backups and all previous features are unchanged. **No schema change**
    (still Room v11), **no new permissions**, **no new dependencies**, **no new network calls**
    (the GitHub update check from 1.7.0 will now see this release as the latest version).

### BIN sources

- `589463` for بانک رفاه and `585947` for بانک خاورمیانه appear in public Iranian card-BIN
  datasets (for example `masoudv/iranbanks`); the `Sepantapouya/Kashi` card dataset additionally
  lists `505809` for بانک خاورمیانه. If your bank issues an extra range later, send the first six
  digits and it is a one-line catalogue addition.

## Verified on the emulator

- Installed `1.8.0-debug` (versionCode 45) over `1.7.0-debug` on the Android 9 LDPlayer image,
  targeting only `emulator-5554`.
- Opened Accounts → add account → bank picker, scrolled to the end and saw both **«بانک رفاه»**
  and **«بانک خاورمیانه»** rows (all 15 banks in the dialog).
- Selected «بانک خاورمیانه»: the preview card showed «بانک خاورمیانه / Middle East Bank»،
  «حساب جاری — اعتبار تا ۰ تومان» and «حساب بانکی بدون کارت» with the new emblem tile; the bank
  field showed «بانک خاورمیانه».
- Entered card `5894631234567890`: preview switched to «بانک رفاه / Bank Refah»، the bank field
  changed to «بانک رفاه» and the hint «بانک از روی شماره کارت تشخیص داده شد.» appeared.
- Entered card `5859471234567890`: preview switched to Middle East Bank (auto-detected).
- Closed the form without saving; the database stayed untouched: schema v11, 3 accounts,
  6105 transactions, `integrity_check = ok`.

## Build details

- Version `1.8.0` (versionCode 45). Room schema **v11** (`11.json`), unchanged from 1.7.0.
- `lintDebug testDebugUnitTest assembleDebug assembleRelease` green; **456 unit tests**, 0
  failures (`IranianBanksTest` covers the three new BINs and monograms; `BankSymbolsTest`
  verifies all 15 catalogue banks have distinct non-generic emblems and checks the new keyword
  fallbacks). Lint: 0 errors, 54 warnings (same pre-existing dependency/AGP and manifest/SDK
  notices).
- **Release APK** (`app-release.apk`, package `ir.hesabyar.app`, versionName `1.8.0`,
  versionCode 45): 3,836,605 bytes, SHA-256
  `79FB06A082EF7163F72195DE43BA6F82A94600966A908C3268A2124DD6225F7B`; signed with the project
  release key (certificate SHA-256
  `995a9b80467f21ff49f9ed0c2af55ec7c80c5963e8b4e5a8958b7f353bad5510`).
- **Debug APK** (`app-debug.apk`, package `ir.hesabyar.app.debug`, versionName `1.8.0-debug`,
  versionCode 45): 22,855,751 bytes, SHA-256
  `2F5B18660C1A495CBECE0759DAF7A189F8663C3ABE34DE3F1F95DF881559699A`.

## Notes

- Bank emblems remain original, licence-safe drawings; official trademarked logos are not bundled.
- Card BINs may differ for some card products; if a card is not detected automatically, leave the
  card empty, choose the bank from the picker and enter the five-digit account suffix.
