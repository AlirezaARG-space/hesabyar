# HesabYar 1.5.0

Account setup overhaul: **accounts without a card number**, **mandatory SMS sender IDs chosen
through a Poolaki-style picker**, and lighter grey placeholder text across every form.

## What's new

- **Card-less bank accounts.** Some bank accounts simply do not have a debit card. The card number
  is now optional:
  - Leave «شماره کارت» empty and pick the bank from the new **bank picker** — a tappable field
    that opens a scrollable dialog with every supported bank and its emblem (ملی، ملت، سامان،
    پاسارگاد، کشاورزی، سپه، تجارت، صادرات، اقتصاد نوین، پارسیان، بلوبانک، شهر، آینده).
  - When a card number is entered, the bank is still detected automatically from the first six
    digits and the picker is locked with a check mark.
  - The preview card renders «حساب بانکی بدون کارت» instead of an empty mask, and the account
    list, account selectors, transaction rows, budgets, debts, SMS review and backup all fall
    back to the five-digit account suffix (for example «حساب ۵۴۳۲۱» / «ملت ۴۳۲۱») so card-less
    accounts can sit next to cards of the same bank.
  - Schema v10 (`MIGRATION_9_10`, exported `10.json`): `accounts.cardNumber` becomes nullable;
    existing rows and child tables are preserved. JSON backup accepts card-less accounts and
    older backups without a `cardNumber` field.
- **SMS sender ID is mandatory.** The «(اختیاری)» label is gone from onboarding, and every
  account (new or edited, including the first-run account) now requires at least one sender ID
  before it can be saved. The account form and onboarding show a «الزامی» badge and a red hint
  while no sender is selected.
- **Pick the sender from your SMS inbox (GUI).** Instead of typing sender numbers, the account
  form (and onboarding) now shows:
  - selected sender IDs as removable chips with the bank emblem and a remove (×) button;
  - the button **«انتخاب شناسه از پیامک‌های گوشی»**, which opens a bottom sheet:
    - asks for SMS permission if it is not granted yet;
    - scans the device inbox on a background dispatcher and lists bank-like senders with their
      bank emblem, sender ID, message count and a checkbox — for example «بانک ملی ایران —
      9830009417 — ۶۱۰۲ پیامک»;
    - supports ticking several senders, re-scanning, and a manual-entry row («شناسه را پیدا
      نکردید؟ دستی وارد کنید») for a brand-new short code;
    - shows a clear empty state when no bank SMS is found.
  - Privacy: messages are parsed entirely on-device and reduced in memory to sender ID, bank
    name and count. Raw SMS bodies are never stored, logged or shown; personal/unknown senders
    are filtered out.
- **Softer placeholder text.** Every `OutlinedTextField` now uses shared field colours with a
  lighter grey placeholder (for example «مثلاً علی», «XXXX - XXXX - XXXX - XXXX»,
  «مثلاً 0983 000 9417»), so examples are visually quieter than the actual values.
- **Accounts wording.** The accounts list now says «حساب‌های بانکی شما» and counts «حساب» instead
  of «کارت», matching card-less accounts; active accounts summary and all previous visuals from
  1.4.0 are unchanged.

## Unchanged guarantees

- No new permissions, no new dependencies, no new network calls; SMS scanning only runs when the
  user opens the picker (and only after READ_SMS/RECEIVE_SMS is granted). `allowBackup=false`.
- All existing debt, reminder, SMS-linking, budget, savings, insight and backup behaviour is
  unchanged.

## Verified on the emulator

Installed `1.5.0-debug` (versionCode 41) in place over `1.4.0-debug` on the LDPlayer Android 9
image (with the physical device disconnected).

- **Migration 9→10:** `PRAGMA user_version` became 10, the rebuilt `accounts` table has nullable
  `cardNumber` and the unique index, `integrity_check` = `ok`; existing data stayed intact —
  3 accounts (card numbers, suffixes, balances 15,999,000 / 5,500,000 / 6,500,000 Rials),
  6105 transactions, 16 categories, 0 debts.
- **Account form:** opened «افزودن حساب»; card field shows the grey helper/placeholder hint and
  the bank picker field below. Opened the bank picker and scrolled from Bank Melli through
  Bank Ayandeh (all 13 banks visible with emblems); choosing «بانک ملت» updated the preview card
  to the red Mellat card with «حساب بانکی بدون کارت» and the bank badge.
- **Sender picker:** tapped «انتخاب شناسه از پیامک‌های گوشی»; with SMS permission granted the
  sheet scanned the 6102-message inbox and showed «بانک ملی ایران — 9830009417 — ۶۱۰۲ پیامک».
  Ticking it highlighted the row, added the chip with the Melli emblem behind the sheet, and
  enabled «تأیید (۱ شناسه)». The manual-entry field showed the new light-grey placeholder.
- **Card-less account end-to-end:** with Bank Mellat selected, no card number, suffix `54321`,
  balance 500,000 Toman and the picked Melli sender, «ثبت حساب» saved a row with
  `cardNumber = NULL`, `accountNumber = 54321`, `smsSenderId = 9830009417`, `colorHex = #E53935`,
  balance 5,000,000 Rials. The accounts list showed «بانک ملت — حساب ۵۴۳۲۱» with the bank emblem;
  re-opening it loaded the card-less preview and picker correctly; deleting it returned the
  database to 3 accounts and 6105 transactions.
- Onboarding's card-less/bank-picker/mandatory-sender flow and the unit-test suite were verified
  by unit tests (the emulator already has accounts, so onboarding skips account creation there).

## Build details

- Version `1.5.0` (versionCode 41). Room schema **v10** (`10.json` committed, `MIGRATION_9_10`
  registered, no destructive fallback).
- `lintDebug testDebugUnitTest assembleDebug assembleRelease` green; **395 unit tests**, 0
  failures. Lint: 0 errors, 54 warnings (51 dependency/AGP update notices + the same 3 pre-existing
  manifest/SDK notices) and 3 informational notes — unchanged from 1.4.0.
- **Release APK** (`app-release.apk`, package `ir.hesabyar.app`, versionName `1.5.0`): 3,803,841
  bytes, SHA-256 `A6CD95987277ACC7312B0E599838A53BC9C139EB8FD0D426636CB5C8D7414F2D`; signed with the
  project release key (certificate SHA-256
  `995a9b80467f21ff49f9ed0c2af55ec7c80c5963e8b4e5a8958b7f353bad5510`).
- **Debug APK** (`app-debug.apk`, package `ir.hesabyar.app.debug`, versionName `1.5.0-debug`):
  23,051,569 bytes, SHA-256
  `248765D4955FE8D75FADC3A5671D436A26E2DF74D266FBEBD0BA8E8EA88EF7D3`.

## Known limitations

- The sender scan only suggests senders that look like banks (known bank sender IDs, or messages
  the parser recognises as bank SMS). A sender that has only sent non-transaction notices and is
  not in the known-sender table may need manual entry once.
- A card-less account still needs the five-digit account suffix for SMS matching; it is used as
  the fallback identifier in lists and transaction joins.
- The bank picker still offers the same 13 banks as the BIN catalogue; card-less accounts cannot
  select a bank outside that catalogue yet.
- Release APK stays on the self-managed release key (not published on Google Play); the debug APK
  is attached for devices already running the debug package.
