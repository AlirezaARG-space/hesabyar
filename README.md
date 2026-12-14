# HesabYar (حساب‌یار)

**A privacy-first personal finance app for Iranian users — offline by default.**

HesabYar keeps bank balances, income and expenses on the device itself: no user account, no
cloud sync. The UI is Persian and fully RTL, uses the **Vazirmatn** font and the **Jalali
(Shamsi)** calendar, and stores every amount as **Rials** while displaying **Toman**. The only
network capability is the optional live crypto price feed from the public Nobitex API;
everything else works without internet.

> Status: **Phase 3 is implemented and tagged `v0.6.8`; Phase 4 has per-account, per-month budgets
> plus an end-of-month reminder in `v0.7.2` and savings goals («قلک پس‌انداز») in `v0.8.0` with quick
> top-ups in `v0.8.1`/`v0.8.2`, while the remaining on-device checks and human review are tracked in
> `docs/PHASES.md`.** Phase 3 adds first-launch onboarding, internal
> transfers, transaction detail/edit/delete, Jalali charts, a password-first app lock with optional
> fingerprint/pattern shortcuts, privacy mode, checksummed JSON backup/restore and Excel-ready CSV
> export. 0.6.5 adds the theme switch, month/year/all transaction scopes, a per-card filter and
> balances, and month-end balances taken from the bank-reported `مانده`. 0.6.6 moves the privacy
> eye beside the balance and adds the dashboard's card picker. 0.6.7 folds the lock shortcuts into
> one «روش ورود» dropdown. 0.6.8 covers the Melli shape where all cards share one sender and the
> SMS names only the five-digit «شماره حساب» with a parser+router regression test. 0.7.2 keeps
> Phase 4's account budgets but makes them per month: next month can be planned separately, each
> account can carry a tag such as «حساب پس‌انداز», and a local reminder appears in the last days
> of a month when the upcoming month has no budget. `v0.8.0` adds savings goals: a target amount, a
> hand-updated current amount, an optional Jalali deadline, progress, days left and a weekly saving
> hint, with a summary card on the dashboard; `v0.8.1` adds quick top-ups and `v0.8.2` sets the
> presets to 100,000 / 1,000,000 Toman (1,000,000 / 10,000,000 in Rial) with a free-form amount on
> top of the collected amount; `v0.8.3` lets a manual entry be backdated but never dated after
> today; `v0.9.0` adds a monthly 50/30/20 insight; `v0.9.1` simplifies it after review: the app
> still suggests 50/30/20 of the month's recorded income, but the user now records each bucket's
> amount by hand through the month with a plus button, and categories/transactions are no longer
> mapped to buckets. `v0.9.2` keeps the insight on the running month, lets a wrong manual entry be
> deleted from its card, clears the amount field when it is closed, shows the dashboard buckets as a
> tap-to-read donut and refuses a savings-goal deadline before today. `v0.9.3` stores the install
> month, opens the insight on it and lets it move forward from there up to today, so a device set up
> in آذر keeps آذر as its first month while a fresh install in دی starts at دی. `v0.9.4` adds the
> time of day to transaction rows and the detail screen, and moves the 50/30/20 amount entry into a
> dialog so the keyboard never hides the typed digits. `v0.9.5` adds local budget alerts: when a
> saving or an edit takes an account's spending in the running month to 80% or 100% of that
> account's budget, a notification is posted once for each threshold (a single jump straight past
> 100% only posts the 100% alert). The notification shows the account label and month, never an
> amount. The launcher label
> follows the device language (`HesabYar` / `حساب‌یار`).

## Phase 1 features

- Up to 6 bank accounts with automatic bank detection from the first 6 card digits (13 banks)
- Graphical card with bank color, masked card number, balance and account number
- Manual income/expense entry: account, category, amount, Jalali date (today or earlier), note
- Transaction list grouped by day with income/expense filters and totals
- Dashboard: total balance, current-month income/expense, cards, recent transactions
- Custom Jalali calendar (conversion, month lengths, leap years, date picker)
- Light/dark theme, forced RTL, Vazirmatn font
- Room database with entities ready for later phases
- Unit tests for calendar, bank detection, money/card formatting and domain logic

## Phase 2 features

- Persian SMS parser: income/expense detection (`برداشت`, `خرید`, `انتقال` …), Rial/Toman
  amounts, balance, Jalali date **and time**, last four card digits, last five account digits
  and bank; ignores promotional SMS and OTP codes
- **Sender-ID-first import:** each account stores one or more SMS sender IDs (spaces and
  dashes inside a number are fine), and a message is ingested only when its sender matches
  one of them. SIM-carrier messages and personal card receipts are never imported
- **Account-number fallback:** if a bank rotates its short code, a bank-like message whose
  last five `شماره حساب` digits match exactly one account is still accepted; the same suffix
  breaks ties between accounts that share a sender
- Unknown bank-like senders are listed in Settings with one-tap "add to account"; the raw SMS
  body is never stored
- SHA-256 duplicate hashing — one SMS yields at most one transaction
- Live SMS reception with a runtime permission and clear rationale; denying it never blocks
  manual entry
- Historical SMS import (entire inbox from the first message, processed locally) with a
  result summary
- Automatic account balance from the "balance" reported in SMS (can be turned off; every
  change is recorded for audit)
- Review queue for SMS without a matching account and for balance mismatches; an ambiguous
  SMS is never silently assigned to an account
- **Digital assets**: Bitcoin, Tether and other popular coins; manual amount and Rial value,
  edit/delete
- **Live prices from the public Nobitex API** (no key, no login), Toman/USD switch, a refresh
  button, and a local cache of the last prices for offline use
- "Connect wallet" is price-only for now: prices are read, coin amounts stay manual (no API
  keys, no exchange login)

## Phase 3 features

- **First-launch onboarding:** asks for your name, offers the app lock (fingerprint, face,
  pattern, PIN or device password), then adds the first bank account — card, suffix, optional
  sender ID with suggestions, and an optional inbox sync with a Persian result summary — and
  confirms before the dashboard. You can skip the card for now and add it later; existing
  installs keep their accounts and skip account creation.
- **Internal transfers:** move money between your own accounts; they never count as income or
  expense in reports, and both balances update atomically.
- **Transaction detail/edit/delete:** edit an amount, account, category or note, or delete a
  transaction; balances are reversed safely.
- **Dashboard analytics:** category donut and six-month income/expense bars for the selected
  Jalali month, with a previous/next month switcher; past months show the balance at the end
  of that month.
- **App lock:** optional biometric/device-credential prompt on launch and after 30 seconds in
  the background; turning it off requires re-authentication. Screenshots/recents thumbnails
  are blocked while the lock is enabled.
- **Privacy mode:** masks every balance on screen with `••••••` and stays on after relaunch;
  amount fields remain editable.
- **JSON backup/restore:** checksummed file with accounts, categories, transactions, savings
  goals and the manual 50/30/20 amounts; restore replaces the current data in one transaction.
- **CSV export:** UTF-8 with BOM so Excel shows Persian correctly; Jalali and ISO dates plus
  Rial and Toman columns.

## Privacy

- `INTERNET` exists solely to fetch public coin prices from `apiv2.nobitex.ir`. No account,
  transaction or SMS data is ever sent; a request contains only coin symbols and the quote
  currency (Rial/USDT).
- No analytics, ads, crash reporting or cloud sync.
- System auto-backup is disabled; data leaves the device only through the explicit JSON/CSV
  export you start yourself.
- SMS content (Phase 2) is processed entirely on-device and never stored or logged in full.
- Offline, the assets section shows the last cached prices and the rest of the app works
  normally.

## Tech stack

Kotlin · Jetpack Compose (Material 3) · Hilt · Room · Coroutines/Flow · Navigation Compose
· Gradle Kotlin DSL · JUnit 4

## Run

```bash
# Requires JDK 17 and Android SDK 35
./gradlew testDebugUnitTest
./gradlew assembleDebug
./gradlew installDebug
```

Or open the project folder in Android Studio.

## Installing the APK and Play Protect

Releases are **debug** builds (the project has no commercial release key), so Android and
Play Protect sometimes stop the install with an "unknown app / may be harmful" warning. That
warning comes from the debug signature and the SMS permission, not from the app's code.

If the **Install anyway** button does not appear:

1. **Allow installs from this source**: Settings → Apps → Special access → Install unknown
   apps → enable it for the browser or file manager opening the APK.
2. **Temporarily disable Play Protect scanning**: Play Store → profile → Play Protect → gear
   icon → turn off "Scan apps with Play Protect", install, then turn it back on.
3. **Xiaomi/MIUI devices**: toggle "MIUI Optimization" and "Install via USB" in Developer
   options and retry.
4. **From a computer**: `adb install -r app-debug.apk` usually bypasses Play Protect.
5. If you see "Restricted setting", enable "Allow restricted settings" in that app's
   settings page (browser / file manager).

> For public distribution, a **release-signed** APK (release build type + signing key)
> reduces these warnings. This project currently publishes debug APKs only.

## Roadmap

| Phase | Scope | Status |
|---|---|---|
| 1 | Foundation, Room, Persian/RTL theme, Jalali, accounts, manual entry | ✅ |
| 2 | Bank SMS parsing, Persian parser, dedupe, permissions, tests | ✅ |
| 2.5 | Live crypto prices (Nobitex), Toman/USD switch, offline cache | ✅ |
| 3 | Internal transfers, charts, biometric lock, privacy mode, JSON/CSV | ⏳ |
| 4 | Monthly budgets, savings goals, 50/30/20 insights | 🚧 0.9.5 |

Full details: [`docs/PHASES.md`](docs/PHASES.md) — developer/agent guide:
[`AGENT.md`](AGENT.md). Release notes: [`release-notes-0.5.3.md`](release-notes-0.5.3.md).

## Project layout

```
app/src/main/java/ir/hesabyar/app/
├── data/          Room, DAOs, mappers, repositories, remote price source
├── domain/        models, contracts, use cases, bank catalog
├── presentation/  Compose UI, ViewModels, theme, navigation
└── util/          Jalali calendar, Persian digits, money/card/price formatting
```
