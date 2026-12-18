# HesabYar 1.6.1 — hotfix for Persian onboarding text

**Fixes a text-encoding regression in 1.6.0:** the 1.6.0 build accidentally contained the
onboarding screen source with its Persian strings double-encoded, so the onboarding pages showed
garbled Latin-like characters (mojibake) instead of Persian text. 1.6.1 restores the correct
UTF-8 text on every onboarding step.

## What was wrong

- During a compile fix in 1.6.0, `OnboardingScreen.kt` was rewritten once with Windows
  PowerShell's ANSI read/write, which double-encoded every Persian string in that one file.
- The rest of the app was not affected: dashboard, accounts, transactions, Settings, the
  income dialog, overdraft fields and the simulator were already verified with correct Persian
  text on the emulator. Database contents were never touched by this bug, so existing accounts,
  transactions and balances remain valid.
- 1.6.1 reverses the double encoding, restores the original Persian text of the onboarding
  screens (name, new income step, security, first account and ready), and adds a repository-wide
  mojibake scan to the release checklist.

## What is unchanged

- No behaviour, UI flow, permission, network or dependency change.
- No database schema change (still Room **v11**; `MIGRATION_10_11` only runs when coming from
  schema v10). Installing 1.6.1 over 1.6.0 keeps all data in place; installing it over 1.5.0
  performs the same 10→11 migration as 1.6.0.
- All 1.6.0 features remain: جاری / کوتاه‌مدت / قرض‌الحسنه account types, جاری-only overdraft
  ceiling with editable 24% default annual rate, onboarding/Settings income profile, 3× salary /
  1× income suggestions, read-only overdraft simulator, manual-transaction policy enforcement and
  backup support.

## Verified on the emulator

- `1.6.1-debug` (versionCode 43) installed in place over `1.6.0-debug` with only
  `emulator-5554` targeted; app data stayed at schema v11 with 3 accounts, 6105 transactions and
  balances 15,999,000 / 5,500,000 / 6,500,000 Rials.
- Temporarily reset only the `onboarding_completed` preference (prefs backed up first) to open
  onboarding: the welcome/name and «درآمد شما» income steps rendered correct Persian text
  (for example «به حساب‌یار خوش آمدید», «کارمند / حقوق ثابت», «آزادکار / درآمد متغیر») with no
  mojibake characters in the UI hierarchy.
- Restored the original preferences; the dashboard shows «سلام، علیرضا» and the original
  2,799,900 Toman total, with the database still at schema 11 / 3 accounts / 6105 transactions.
- A UTF-8 mojibake scan over every tracked `.kt`, `.kts`, `.md`, `.xml` and `.json` file reports
  no affected files.

## Build details

- Version `1.6.1` (versionCode 43). Room schema **v11** (`11.json`), unchanged from 1.6.0.
- `lintDebug testDebugUnitTest assembleDebug assembleRelease` green; **440 unit tests**, 0
  failures. Lint: 0 errors, 54 warnings (same pre-existing dependency/AGP and manifest/SDK
  notices).
- **Release APK** (`app-release.apk`, package `ir.hesabyar.app`, versionName `1.6.1`,
  versionCode 43): 3,836,609 bytes, SHA-256
  `15ACF38DD0126C2BAE9E1DB6F3AA359F3DB1145FC75C75882134F70B8F3AFE59`; signed with the project
  release key (certificate SHA-256
  `995a9b80467f21ff49f9ed0c2af55ec7c80c5963e8b4e5a8958b7f353bad5510`).
- **Debug APK** (`app-debug.apk`, package `ir.hesabyar.app.debug`, versionName `1.6.1-debug`,
  versionCode 43): 22,839,363 bytes, SHA-256
  `6E2C7A6263CCCD54B80E3184EBEC82F5782C9C1EFEF797334FFEFD7880E0801C`.

## Upgrade advice

Install **1.6.1** over 1.6.0 (same package and signing key, so it updates in place). If you
already entered data in 1.6.0, nothing needs to be restored or re-entered.
