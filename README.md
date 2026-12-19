# HesabYar (حساب‌یار)

**A privacy-first personal finance app for Iranian users — offline by default.**

HesabYar keeps bank balances, income and expenses on the device itself: no user account, no
cloud sync. The UI is Persian and fully RTL, uses the **Vazirmatn** font and the **Jalali
(Shamsi)** calendar, and stores every amount as **Rials** while displaying **Toman**. The
network is used only for two public read-only requests — the optional live crypto price feed
from the Nobitex API and the latest GitHub release for the update check; everything else works
without internet.

> Status: **`v1.11.0` — Phases 1–4 shipped, plus debt tracking with reminders, SMS-linked repayments, card-less bank accounts, a Poolaki-style SMS sender picker, a visual refresh with original bank emblems, account types (جاری / کوتاه‌مدت / قرض‌الحسنه), current-account overdraft without interest for now, an income profile, GitHub auto-update checks, 15 supported banks including بانک رفاه and بانک خاورمیانه, an expandable accordion Settings menu and portrait-locked screen orientation.**
> The app covers manual accounts,
> income/expense and transfers; on-device SMS parsing and import; live crypto prices (the only
> network call); charts, privacy mode, app lock and JSON/CSV backup; per-account monthly budgets
> with reminders and 80%/100% alerts; savings goals; the manual 50/30/20 insight; and debts you
> owe (bank loans linked to an account, personal debts, due-dated or continuous, with manual
> repayments, expense transactions linked to debts — automatically from loan/installment SMS or
> by hand — and local due-date reminders). The optional link
> from savings-goal contributions to transactions is intentionally left out (goals are manual).
> The latest release attaches a signed, minified `app-release.apk` (package `ir.hesabyar.app`) next
> to the debug-signed APK; see «Installing the APK and Play Protect» below. `docs/PHASES.md` is the
> acceptance checklist for a device pass.
>
> Release history: `v0.6.0` added first-launch onboarding, internal transfers, transaction
> detail/edit/delete, Jalali charts, a password-first app lock with optional fingerprint/pattern
> shortcuts, privacy mode, checksummed JSON backup/restore and Excel-ready CSV export. 0.6.5 added
> the theme switch, month/year/all transaction scopes, a per-card filter and balances, and
> month-end balances taken from the bank-reported `مانده`. 0.6.6 moved the privacy eye beside the
> balance and added the dashboard's card picker. 0.6.7 folded the lock shortcuts into one «روش
> ورود» dropdown. 0.6.8 covered the Melli shape where all cards share one sender and the SMS names
> only the five-digit «شماره حساب». 0.7.2 made account budgets per month (next month can be
> planned separately, a free-form tag per account, and a local end-of-month reminder). `v0.8.0`
> added savings goals with progress, deadline, days left and a weekly hint; `v0.8.1`–`v0.8.2`
> added quick top-ups fixed at 100,000 / 1,000,000 Toman; `v0.8.3` limited manual dates to today
> or earlier. `v0.9.0`–`v0.9.3` built the 50/30/20 insight: the app suggests 50/30/20 of the month's
> income, the user records each bucket's amounts by hand (per-month, per-entry delete), the
> dashboard shows the buckets as a tap-to-read donut, and the screen starts at the stored install
> month and moves forward up to today. `v0.9.4` shows each transaction's time of day and moved the
> 50/30/20 amount entry into a dialog so the keyboard never covers the digits. `v0.9.5` added local
> 80%/100% budget alerts (once per account and month, never containing amounts). `v1.0.0`
> finalized the release with no behavior change and a signed release APK, and `v1.0.1` removed the
> «نقشه راه» (Roadmap) section from Settings. `v1.1.0` adds debt tracking («بدهی‌ها»): enter what
> you owe — bank loans optionally linked to one of your accounts, or personal debts — as either
> due-dated or continuous (no deadline), record repayments by hand, and see remaining balances,
> overdue warnings and a summary card on the dashboard. `v1.2.0` adds local due-date reminders for
> due-dated debts (three days before through the due day, never containing amounts) and an optional
> «ثبت همزمان از حساب» switch on repayments that records the payment as an expense transaction on
> the selected account. `v1.3.0` removes that switch and never auto-creates an expense: manual
> repayments only lower the debt, while existing or new expense transactions (imported from SMS or
> entered by hand) can be linked to a debt from the transaction detail screen; a bank debt linked
> to an account and set to «ثبت خودکار پرداخت از پیامک» automatically links incoming SMS expenses
> whose text mentions a loan/installment word (قسط، اقساط، وام، تسهیلات، قرض، بدهی) when it is
> the only such debt on that account. `v1.4.0` is a visual refresh: every supported bank gets its
> own original, licence-safe vector emblem; bank cards show a gold chip, contactless waves and an
> embossed emblem; and the dashboard, transactions, accounts, settings, add-transaction sheet and
> detail screen gain richer icon tiles, gradient hero cards, category badges and a modernized
> light/dark palette. `v1.5.0` adds **card-less bank accounts** (choose the bank from the list,
> leave the card number empty, and the account still works everywhere), makes the SMS sender ID
> **mandatory** on the account and onboarding forms, replaces the free-text sender field with a
> **GUI sender picker** («انتخاب شناسه از پیامک‌های گوشی») that scans the inbox for bank sender
> IDs and lets you tick the ones for this account (manual entry stays available), and softens
> placeholder text to a lighter grey across every form. `v1.6.0` adds **Iranian account types**
> («جاری»، «کوتاه‌مدت»، «قرض‌الحسنه»), an optional **overdraft ceiling (اضافه برداشت)** only for
> «جاری» accounts with an editable annual profit rate (default 24%, an assumption for
> simulation), an onboarding **income step** (fixed-salary employee vs flexible freelancer plus a
> monthly amount) whose 3× salary / 1× income heuristics suggest a ceiling, and an in-app
> **overdraft simulator**. `v1.6.1` is a hotfix for the v1.6.0 onboarding screens: their Persian
> text was accidentally saved double-encoded in the source, and is now restored to correct
> UTF-8 (no behaviour, schema or data change). `v1.7.0` adds **automatic update checks**: every
> time the app opens (and whenever you tap «بررسی بهروزرسانی» in Settings) it reads the latest
> public GitHub release, compares it locally with the installed version, shows a Settings card
> and — when a newer version exists — a «بهروزرسانی موجود است» dialog whose button opens the
> GitHub release page. `v1.8.0` adds **بانک رفاه** (BIN `589463`) and **بانک خاورمیانه**
> (BINs `585947`, `505809`) to the bank catalogue with original emblems and bank/text detection,
> bringing the supported catalogue to 15 banks. `v1.9.0` regroups **Settings** into clearly
> labelled sections (security/SMS/backup first, personalization next, About and «بررسی بهروزرسانی»
> at the bottom), hides SMS senders with only 1–2 messages from the sender picker and detected
> senders card (real bank senders send many messages; manual entry stays available), and locks
> the app to **portrait** so auto-rotate never recreates the screen or re-triggers the lock.
> `v1.10.0` removes the overdraft **profit/interest** field and calculation for now (only «سقف
> اضافه برداشت» remains), parses **negative SMS `مانده`** values (leading or trailing minus,
> Persian digits and Toman/Rial), and always sets each account's balance from the **latest
> reported `مانده` of that account's own SMS** (including negative balances; the «ثبت خودکار
> ماندهٔ بانک» toggle is gone). For a negative جاری account the UI shows **«قابل استفاده»** =
> ceiling + balance (ceiling 14M, balance −7M → قابل استفاده 7M), and the next income adds to
> the negative balance (−7 + 27 = 20, not 27). `v1.11.0` turns **Settings** into a sectionized
> accordion menu: one rounded list with rows showing an icon, title, short end-aligned summary
> and chevron, collapsed by default; tapping a row expands it (and collapses the others) to show
> its controls. Sections in order: امنیت، پیامک‌های بانکی، پشتیبان‌گیری و خروجی، شغل و درآمد،
> ظاهر و نمایش، درباره و به‌روزرسانی (update check inside the last section at the bottom). The
> launcher label follows the device language
> (`HesabYar` / `حساب‌یار`).

## Phase 1 features

- Up to 6 bank accounts with automatic bank detection from the first 6 card digits (15 banks,
  including **بانک رفاه** and **بانک خاورمیانه** since v1.8.0); accounts without a card number
  are supported too (v1.5.0) — pick the bank from the emblem picker and leave the card field
  empty
- Graphical card with bank color, masked card number (or «حساب بانکی بدون کارت» for card-less
  accounts), balance and account number
- Account types since v1.6.0: **جاری** (cheque/current account; only this type can go negative,
  down to an agreed **overdraft ceiling / سقف اضافه برداشت**; profit/interest is intentionally not
  modelled for now), **کوتاه‌مدت** and **قرض‌الحسنه** (both must stay non-negative). An income
  profile (fixed salary or flexible income) suggests a ceiling — 3× salary / 1× monthly income —
  and an in-app simulator projects spending before the next income, the lowest balance, the
  remaining credit and whether the ceiling/income covers the debt. When a جاری account is
  negative the UI shows **«قابل استفاده»** (remaining credit = ceiling + balance, e.g. ceiling 14M
  and balance −7M → قابل استفاده 7M) on the account row, bank card, edit form and add-transaction
  sheet. Income always adds to the current balance (−7M + 27M salary = 20M, never reset to 27M);
  manual expenses, edits, deletes and transfers respect the ceiling; an untouched negative
  balance is preserved when editing.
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
  one of them. SIM-carrier messages and personal card receipts are never imported. Since
  v1.5.0 at least one sender ID is **required** for every account; «انتخاب شناسه از پیامک‌های
  گوشی» opens a Poolaki-style picker that scans the inbox on-device for bank senders (with the
  read-SMS permission), shows each sender with its bank emblem and message count, and lets you
  tick the ones that belong to the account. Since v1.9.0 only senders with **at least 3 bank
  messages** are offered; senders seen once or twice are treated as noise and hidden from the
  picker and the Settings «شناسه‌های فرستندهٔ شناسایی‌شده» card. A manual entry row covers
  legitimate senders the scan cannot see yet. Raw message text is never stored, logged or sent
  to the UI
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
- Automatic account balance from the last **«مانده»** reported in SMS for each account —
  including **negative balances** (overdraft). Since v1.10.0 the reported balance is always
  applied (with a resolved audit record when it differs from the computed balance), historical
  sync processes messages oldest-first so the newest message of each account always wins, and
  negative `مانده` formats such as `-7,000,000 ریال`, `70,000,000- ریال` or Persian digits with
  `−` are parsed.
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
  pattern, PIN or device password), then adds the first bank account — card number (or bank
  chosen from the emblem picker for card-less accounts), five-digit account suffix, **required**
  SMS sender ID picked from the inbox GUI or entered manually, and an optional inbox sync with a
  Persian result summary — and confirms before the dashboard. You can skip adding the account
  for now and do it later; existing installs keep their accounts and skip account creation.
- **Internal transfers:** move money between your own accounts; they never count as income or
  expense in reports, and both balances update atomically.
- **Transaction detail/edit/delete:** edit an amount, account, category or note, or delete a
  transaction; balances are reversed safely.
- **Dashboard analytics:** category donut and six-month income/expense bars for the selected
  Jalali month, with a previous/next month switcher; past months show the balance at the end
  of that month.
- **App lock:** optional biometric/device-credential prompt on launch and after 30 seconds in
  the background; turning it off requires re-authentication. Screenshots/recents thumbnails
  are blocked while the lock is enabled. Since v1.9.0 the activity is portrait-only, so a phone
  with auto-rotate on never rotates the UI or recreates the screen/lock.
- **Privacy mode:** masks every balance on screen with `••••••` and stays on after relaunch;
  amount fields remain editable.
- **JSON backup/restore:** checksummed file with accounts, categories, transactions, savings
  goals and the manual 50/30/20 amounts; restore replaces the current data in one transaction.
- **CSV export:** UTF-8 with BOM so Excel shows Persian correctly; Jalali and ISO dates plus
  Rial and Toman columns.
- **Auto update check (v1.7.0):** the public GitHub repository is checked on every app open and
  from Settings → «بهروزرسانی برنامه» → «بررسی بهروزرسانی». The card shows the current version
  and whether the app is up to date, offline/failed, or a newer version is available; when newer,
  a dialog on app open and a download button in Settings open the GitHub release page. Only the
  public release metadata is read (no account, device or financial data is sent), and the
  installed version is compared locally. No new permissions or dependencies were added.

## Phase 4 features

- **Per-account, per-month budgets:** each active account has its own monthly ceiling and an
  optional tag such as «حساب پس‌انداز». Every expense on the card counts (manual or SMS, any
  category); income and transfers do not. Next month can be planned separately without touching
  the running month.
- **Local budget notifications:** a once-per-month reminder in the final three days when next
  month has no budget, and 80% / 100% alerts when an account's spending in the running month
  reaches those shares of its limit. Alerts are once per account and month, stay on-device and
  never contain amounts.
- **Savings goals («قلک پس‌انداز»):** target and current amounts, optional future-only Jalali
  deadline, progress, days left and a weekly saving hint; quick top-ups of 100,000 / 1,000,000
  Toman (1,000,000 / 10,000,000 Rial) or a free-form amount add on top. A summary card sits on
  the dashboard.
- **50/30/20 insight:** the month's recorded income suggests 50/30/20 (remainder in savings);
  the user records each bucket's amounts by hand with a plus dialog, sees the remaining
  suggestion, and can delete individual entries. The insight starts at the stored install month
  and moves forward up to today. The dashboard shows a tap-to-read Needs/Wants/Savings donut
  whose slices reveal each bucket's amount and share of income. Categories and transactions do
  not affect the split.

## Debts (v1.1.0; reminders in v1.2.0; linked repayments in v1.3.0)

- **What you owe:** add a debt with a title, the original amount and how much has been repaid so
  far (plus an optional creditor name). Remaining balance is always derived as `total - paid`.
- **Bank or personal:** mark a debt as «بانکی» or «شخصی / سایر». Bank debts can optionally link to
  one of the user's accounts (shown as the bank name + last four digits); deleting that account
  only clears the link.
- **Due-dated or continuous:** a due-dated debt picks a Jalali date (past dates are allowed so an
  already-overdue debt can be recorded) and shows days left, «سررسید امروز» or «سررسید گذشته».
  A continuous debt («مستمر (بدون سررسید)») has no due date and is never overdue — useful for
  revolving balances or informal loans without a fixed deadline.
- **Repayments:** «ثبت پرداخت» opens a dialog with the remaining amount, a «تسویهٔ کامل» shortcut
  and validation that rejects paying more than what is left. It only lowers the debt's remaining
  amount — it never creates a transaction or changes an account balance. A settled debt shows
  «تسویه شد» and leaves the active count. Paid amounts can also be corrected by editing the debt.
- **Linked expense transactions (v1.3.0):** open any expense transaction (imported from SMS or
  entered by hand) and use «بدهی مرتبط» on its detail screen to «وصل به بدهی» to a debt with
  something still remaining, «تغییر بدهی» to move it to another debt, or «حذف ارتباط» to release
  it. Linking adds `min(expense amount, debt remaining)` to the debt's paid total, displayed with
  the remaining amount; the expense is not duplicated, changes no balance, and the screen says how
  much was applied. Editing the linked expense's amount moves the applied part (capped at what is
  left), changing its type away from expense or deleting it releases the same amount from the
  debt, and deleting the debt or changing the link releases it too. Only expenses can be linked;
  settled debts are not offered.
- **Automatic linking from SMS:** editing a bank debt that is linked to an account shows a
  «ثبت خودکار پرداخت از پیامک» switch (on by default for new bank debts, saved off for personal or
  unlinked debts; existing bank debts linked to an account start with it on after updating). When
  an incoming SMS expense on that account mentions قسط، اقساط، وام، تسهیلات، قرض or بدهی and the
  account has exactly one active auto-link debt, the imported transaction is linked to it
  automatically and counts as a repayment; with zero or several such debts the SMS stays a normal
  expense and can be linked by hand. The debt card shows a note while automatic linking is on.
  Keywords are matched on-device only; raw SMS text is never stored or logged.
- **Dashboard and privacy:** a «بدهی‌ها» card on the dashboard shows the total remaining, number of
  active debts, paid progress and how many are overdue; tapping it opens the debts screen. All
  amounts respect the Toman/Rial unit and are masked in privacy mode. Debt rows and the dashboard
  card are sorted so overdue and soonest debts appear first and settled ones last.
- **Due-date reminders:** a daily local check posts a notification from three days before a
  due-dated debt's due date through the due day itself — once per debt and due date (editing the
  due date schedules a fresh reminder). Reminders name the debt title and Jalali date (today /
  tomorrow / N days left) and never include an amount. Continuous and settled debts never alert.
  The debts screen has a «یادآور بدهی» card to enable the shared notification permission; the
  channel is «یادآور بدهی».
- **Storage and backup:** debts live in the Room `debts` table (v8) and transaction links in
  nullable `transactions.debtId` / `debtAppliedRials` plus `debts.autoLinkSms` (schema v9,
  migration 8→9, `9.json`). JSON backup exports and restores the new fields: links are kept only
  when the referenced debt exists, the row is an expense and the applied amount is positive and
  at most the transaction amount; `autoLinkSms` is kept only for bank debts with an account.
  Debts only affect an account's balance through the ordinary expense transactions linked to
  them.

## Look and feel (v1.4.0)

- **An emblem for every bank.** All 15 banks in the catalogue (بانک ملی ایران، ملت، سامان، پاسارگاد،
  کشاورزی، سپه، تجارت، صادرات، اقتصاد نوین، پارسیان، بلوبانک، شهر، آینده، رفاه و خاورمیانه) have
  their own original vector emblem drawn on-device: twin arches for Melli, a sun for Mellat,
  interlocking diamonds for Saman, a Persepolis-style column for Pasargad, a sprout for Keshavarzi,
  a shielded chevron for Sepah, a globe for Tejarat, ascending chevrons for Saderat, a hexagon
  spark for EN Bank, a crown for Parsian, a wave-filled droplet for BluBank, a skyline for Shahr,
  a rising sun for Ayandeh, a sheltering bowl with a seed for Refah (v1.8.0) and a compass star
  for Middle East Bank (v1.8.0). Accounts with a custom or unknown bank name get a generic
  bank-building emblem. These are original, licence-safe drawings — official trademarked bank
  logos are not bundled.
- **Richer bank cards.** The account card now has a branded gradient, glass logo tile, gold
  EMV-style chip, contactless waves, an embossed emblem watermark, the English bank name and an
  account-number pill. The add-account tile, bank badge and account pickers show the same emblems.
- **More icons everywhere.** Transaction rows and the add sheet use tinted rounded category badges
  with per-category colours (plus mappings for 45+ icon names such as coffee, groceries, bus, taxi,
  fuel, pharmacy, insurance, fitness, beauty, clothing, toys, pets, books, home utilities, internet,
  mobile, subscriptions, music, cinema, charity and more). Custom bank emblem badges appear on every
  transaction row. The bottom navigation uses filled icons for the active tab; the dashboard adds
  an avatar, month pill, frosted income/expense figures, quick-action tiles, colour-coded feature
  headers and animated progress bars. Accounts and transactions open with gradient summary cards
  and icon chips; settings has a privacy hero card and colour-coded section tiles; transaction
  detail shows an icon on every row; empty states use layered icon badges.
- **Refreshed theme.** New light and dark colour schemes with explicit surface-container tones,
  softer shapes and a subtle top gradient on the dashboard and transactions screens. Headers share
  one transparent `AppTopBar` with a tinted icon tile. The launcher icon gained a monochrome layer
  for themed icons.
- **Private by construction.** Every emblem and icon is local vector/Canvas drawing: no images are
  downloaded, no new permissions or dependencies are added, and privacy mode still masks every
  amount shown in the new cards and dialogs.
- **Form polish (v1.5.0).** Placeholders across every outlined field use a softer, lighter grey
  so hints never compete with real values. The bank picker uses the same emblems; card-less
  accounts show their five-digit account suffix wherever a card number would normally appear.
  The app launcher gained a themed-icon layer in v1.4.0 and the screen headers share one tinted
  icon-tile style.

## Privacy

- `INTERNET` is used only for two public read-only requests: coin prices from `apiv2.nobitex.ir`
  (only coin symbols and the quote currency, Rial/USDT) and the latest release metadata from
  `api.github.com` for the update check. No account, device, transaction, SMS or financial data
  is ever sent; the installed app version stays on the device and is compared locally. If the
  update check fails (offline, rate-limited), the app keeps working normally.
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
./gradlew assembleRelease   # signed when keystore.properties is present, otherwise unsigned
./gradlew installDebug
```

Or open the project folder in Android Studio.

## Installing the APK and Play Protect

The **latest release (v1.11.0) attaches two APKs**:

- **`app-release.apk` (recommended)** — the minified release build, package `ir.hesabyar.app`,
  versionName `1.11.0`, signed with the project's own RSA 4096 release key (APK Signature Scheme
  v2). This is the normal app build. Build it with `./gradlew assembleRelease`.
- **`app-debug.apk`** — the debug-signed build, package `ir.hesabyar.app.debug`, versionName
  `1.11.0-debug`. It stays available so a phone already running the debug package can update in
  place. New installs should use `app-release.apk`.

Android shows an "unknown app / may be harmful" warning for any APK installed from a browser
because it did not come from the Play Store, not because of the app's code.

If the **Install anyway** button does not appear:

1. **Allow installs from this source**: Settings → Apps → Special access → Install unknown
   apps → enable it for the browser or file manager opening the APK.
2. **Temporarily disable Play Protect scanning**: Play Store → profile → Play Protect → gear
   icon → turn off "Scan apps with Play Protect", install, then turn it back on.
3. **Xiaomi/MIUI devices**: toggle "MIUI Optimization" and "Install via USB" in Developer
   options and retry.
4. **From a computer**: `adb install -r app-release.apk` usually bypasses Play Protect.
5. If you see "Restricted setting", enable "Allow restricted settings" in that app's
   settings page (browser / file manager).

**Moving data from the debug app to the release app.** The two packages are separate apps to
Android, and the release app cannot install as an update over the debug app (different package and
signature). Keep the debug app installed for a moment and:

1. In the debug app: Settings → «ساخت فایل پشتیبان JSON» and save the file somewhere you can find.
2. Install `app-release.apk` (it installs alongside the debug app).
3. Complete the release app's short first-run screen, then open Settings → «بازیابی از فایل
   پشتیبان» and pick the JSON file. Accounts, transactions, budgets, goals and 50/30/20 entries
   come back. The debug app can then be removed.

**Keep the signing key safe.** The release keystore lives outside this repository
(`C:\Users\Alireza\hesabyar-signing\` by default) and is loaded through a git-ignored
`keystore.properties` at the repo root. Back it up: every future update of the release app must be
signed with the same key, and losing it means users would have to uninstall and restore from
backup. A fresh clone without `keystore.properties` still builds an unsigned `app-release-unsigned.apk`
with `./gradlew assembleRelease`; CI builds the debug APK only.

## Roadmap

| Phase | Scope | Status |
|---|---|---|
| 1 | Foundation, Room, Persian/RTL theme, Jalali, accounts, manual entry | ✅ |
| 2 | Bank SMS parsing, Persian parser, dedupe, permissions, tests | ✅ |
| 2.5 | Live crypto prices (Nobitex), Toman/USD switch, offline cache | ✅ |
| 3 | Internal transfers, charts, biometric lock, privacy mode, JSON/CSV | ✅ |
| 4 | Monthly budgets, savings goals, 50/30/20 insights | ✅ 1.0.1 |
| 5 | Debt tracking, reminders, linked repayments, bank emblems, card-less accounts & SMS sender picker | ✅ 1.5.0 |
| 6 | Account types, current-account overdraft with simulator, income profile & ceiling suggestions | ✅ 1.6.1 (`v1.6.1` fixes the double-encoded Persian text of the onboarding screens shipped in 1.6.0) |
| 7 | GitHub auto-update check on app open and from Settings | ✅ 1.7.0 |
| 8 | بانک رفاه & بانک خاورمیانه: BIN detection, keywords, original emblems | ✅ 1.8.0 |
| 9 | Grouped Settings layout, ≥3-message SMS sender filter, portrait-only orientation | ✅ 1.9.0 |
| 10 | جاری overdraft without interest, negative SMS balance parsing, latest-SMS balance authority, «قابل استفاده» display | ✅ 1.10.0 |
| 11 | Sectionized accordion Settings menu (expandable rows like the attached reference) | ✅ 1.11.0 |

Full details: [`docs/PHASES.md`](docs/PHASES.md) — developer/agent guide:
[`AGENT.md`](AGENT.md). Release notes: [`release-notes-1.11.0.md`](release-notes-1.11.0.md).

## Project layout

```
app/src/main/java/ir/hesabyar/app/
├── data/          Room, DAOs, mappers, repositories, remote price source
├── domain/        models, contracts, use cases, bank catalog
├── presentation/  Compose UI, ViewModels, theme, navigation
└── util/          Jalali calendar, Persian digits, money/card/price formatting
```
