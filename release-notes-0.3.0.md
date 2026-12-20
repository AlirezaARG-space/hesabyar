# HesabYar v0.3.0 - Live crypto prices + SMS import fix

## HesabYar 0.3.0 — Live crypto prices + SMS import fix

This release adds real-time crypto prices from Nobitex and keeps all the SMS fixes from 0.2.1.

### New: live crypto prices

- **Real-time prices for BTC, ETH, USDT, BNB, TRX, TON, SOL, XRP, DOGE and ADA**, fetched
  from the public Nobitex market API (`api.nobitex.ir`) — no account, no API key.
- **Toman / USD switch** on the Digital assets screen; the wallet total follows the selected
  unit.
- **Manual refresh** button plus an automatic refresh when the screen opens if prices are
  older than 15 minutes.
- **Offline fallback**: the last successful prices are cached on-device and shown with their
  timestamp when the phone is offline.
- Coin amounts stay manual; "Connect wallet" is price-only (no exchange login, no keys).

### Fixed: bank SMS were counted but ignored

- Historical sync now parses every inbox message locally and keeps bank-like ones (known
  sender, bank name, balance/card hint, or numeric short code) instead of filtering on a tiny
  sender whitelist — this is why real bank SMS never produced transactions.
- The account balance is now set from the balance reported in SMS (on by default, toggleable,
  fully auditable), which also prevents past transactions from double-counting on a manual
  balance.
- Parser handles dot/tab thousands separators, "موجودی قابل برداشت", salary/refund keywords
  and dash-masked cards.

### Privacy note (important)

This is the first version with the `INTERNET` permission. It is used **only** to read public
coin prices from Nobitex; requests contain coin symbols only. No account, transaction or SMS
data is transmitted, and no analytics/crash reporting/cloud sync exists. All other features
remain fully offline.

### Verification

- 130 unit tests, 0 failures; `assembleDebug` and `lintDebug` clean.
- APK declares exactly `RECEIVE_SMS`, `READ_SMS` and `INTERNET`.

### Install

Package id is `ir.hesabyar.app.debug`, so it installs alongside older versions.

If Play Protect blocks the debug APK:

1. On the warning, choose **More details → Install anyway**.
2. Otherwise: **Play Store → profile → Play Protect → gear → Scan apps with Play Protect**
   off temporarily, install, then re-enable.
3. **Settings → Apps → Special access → Install unknown apps** for the browser/file manager.
4. Xiaomi/MIUI: check "MIUI Optimization" and "Install via USB".
5. From a computer: `adb install -r hesabyar-0.3.0-debug.apk`.
