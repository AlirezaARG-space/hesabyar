# HesabYar 0.5.0

This release fixes the most common reason a real phone still rejected bank SMS: sender IDs
typed with spaces, plus bank messages that identify the account by `شماره حساب` instead of
only by the card's last four digits.

## Sender IDs written with spaces now work

- `0983 000 9417` is stored as **one** sender ID, not split into `0983`, `000` and `9417`.
  Spaces and dashes inside a number are ignored; commas still separate multiple IDs.
- Lists saved by 0.4.0 were already split around spaces. They are repaired automatically
  when accounts are loaded, so existing installs start importing without re-entering the
  number.
- The account form now shows the grouped example `0983 000 9417` and explains that spaces
  and dashes are allowed.

## Account numbers are used for matching too

- Every parsed message now records the **last five digits of `شماره حساب`** (when the bank
  prints it) in addition to the card's last four.
- If two accounts share a sender ID, the account number's last five digits pick the right
  one before the message is queued as ambiguous.
- If a bank rotates its short code, a bank-like message can still be routed when its account
  suffix identifies exactly one account. Personal messages have no matching account suffix
  and are still ignored.
- In the account form, the account field accepts either the full number or just the
  **5 last digits** that appear in the SMS.

## More real-world SMS formats parse

- Dates with `ساعت` (`1403/08/12 ساعت 14:30`), dash-joined date/time
  (`1403/08/12-09:05`), two-digit years (`03/08/12`), and a time on a separate line are all
  read correctly; otherwise the receive time is used.
- Added the direction words people actually see: **برداشت**, **خرید**, **انتقال**,
  **پرداخت**, **واریز**, **شارژ**, **قبض**, and their common variants. `انتقال` defaults to
  expense, while `انتقال به` is treated as income.
- A message that writes `مبلغ: 1,500,000` without a `ریال`/`تومان` suffix is accepted as
  Rials; dates and account/card numbers are excluded from that fallback.
- Promotional messages that merely contain the word `خرید` are still rejected.

## Build details

- Version `0.5.0` (versionCode 7), debug APK.
- Permissions unchanged: `RECEIVE_SMS`, `READ_SMS`, `INTERNET` only.
- No analytics, no cloud sync, `allowBackup=false`; all data stays on the device.
- Unit tests: sender parsing/matching (including spaced and legacy IDs), parser date/keyword
  cases, account-suffix routing, and the unknown-sender safety cases.

## Upgrade notes

- Install over the previous debug build with `adb install -r` if Play Protect intervenes.
- Existing accounts keep their sender IDs; 0.4.0's space-split values are repaired
  automatically on first load.
- If a bank message is still ignored, open the account and check the sender shown in the
  bank's own SMS, then add it. The account's last five digits are now a second safety net,
  not a replacement for the sender.
