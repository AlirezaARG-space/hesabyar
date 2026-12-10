# HesabYar 0.6.6

Small follow-up to 0.6.5: the balance card now owns the card picker, the privacy eye sits beside
the balance label, and the transactions tab no longer repeats the balance.

## What changed

- **Eye icon beside the balance.** The show/hide amounts button moved from the greeting row into
  the balance card, right next to «موجودی کل».
- **Pick a card on the dashboard.** The balance card has an «همه کارت‌ها» button that opens a list
  of your cards («ملی ۴۶۶۳», «ملی ۳۴۸۹», …). Choosing one updates the balance caption and amount,
  this month's income and expense, the chart and the recent rows to that card alone. «همه کارت‌ها»
  brings the combined view back.
- **No duplicate balance in «تراکنش‌ها».** The balance summary card is gone from the transactions
  tab; the month/year/all selector and the card filter chips stay.

## How to use

1. Install 0.6.6 over 0.6.5; accounts, transactions and lock settings are preserved.
2. On **داشبورد**, tap the card button on the balance card and pick a card to see its numbers, or
   «همه کارت‌ها» for the total. Past months still show the bank-reported `مانده` for that card.
3. Tap the eye beside «موجودی کل» to mask or reveal every amount.

## Verified

- `lintDebug testDebugUnitTest assembleDebug` green; **249 unit tests**, 0 lint errors.
- Emulator with two Melli cards (last four `۴۶۶۳` and `۳۴۸۹`): selecting «ملی ۳۴۸۹» showed its own
  300,000 Toman balance, 250,000 income and 70,000 expense, while «همه کارت‌ها» showed the combined
  1,899,900 Toman; «تراکنش‌ها» renders no balance card.

## Build details

- Version `0.6.6` (versionCode 19), debug APK.
- Permissions unchanged: `RECEIVE_SMS`, `READ_SMS`, `INTERNET` only.
- No analytics, no cloud sync, `allowBackup=false`; all data stays on the device.
