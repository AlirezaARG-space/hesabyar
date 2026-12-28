# PHASES — HesabYar

Living task board. Update checkboxes and status as work lands.
**One phase at a time. Stop and ask the human for review before starting the next phase.**

Legend: `[x]` done · `[ ]` todo · ✅ verified · ⏳ in progress · ⬜ not started

---

## Phase 1 — Foundation & Manual Core ✅

**Goal:** a shippable offline core: accounts, manual income/expense, Persian RTL UI,
Jalali dates, Room schema ready for all later features.

**Status:** complete. Build/test verification and first commit tracked below.

### 1.1 Project setup
- [x] Gradle Kotlin DSL, version catalog, wrapper (Gradle 8.11.1, AGP 8.7.3, Kotlin 2.0.21).
- [x] compileSdk/targetSdk 35, minSdk 26, JDK 17 toolchain.
- [x] Hilt (KSP) + application class + DI modules.
- [x] Compose Material 3, Navigation Compose, Lifecycle/ViewModel Compose.
- [x] `.gitignore`, no secrets, no `local.properties` committed.

### 1.2 Persistence
- [x] `AccountEntity` + unique card index.
- [x] `TransactionEntity` + FKs (account cascade, target SET_NULL, category SET_NULL),
      timestamp/account/category indices, unique nullable `rawSmsHash`.
- [x] `CategoryEntity` + unique `(name, type)`.
- [x] `SavingsGoalEntity`.
- [x] `TransactionType` converter, schema export enabled, DB v1.
- [x] DAOs with Flow queries, detailed joins (account/category names), monthly totals.
- [x] Repositories + mappers; atomic insert/delete with balance delta.
- [x] `MAX_ACCOUNTS = 6` enforced under a Mutex in `AccountRepositoryImpl`.
- [x] Default Persian category seeding (idempotent).

### 1.3 Domain utilities
- [x] Persian/Arabic digit normalization + display conversion.
- [x] Rial storage with user-selectable Toman/Rial display, grouping, parsing, overflow guard.
- [x] Card grouping, masking, IBAN grouping, bidi-safe rendering.
- [x] Iranian BIN catalogue (15 banks since v1.8.0) + longest-prefix detection + emblem monograms.
- [x] Persian amount words for input previews («هزار تومان», «پانصد هزار ریال»).
- [x] Custom Jalali converter: Gregorian↔Jalali, month lengths, leap years, formatting,
      weekday names, month timestamp range.
- [x] Visual input transformations for card/amount (raw ASCII value, Persian grouped display).

### 1.4 UI / UX
- [x] Vazirmatn typography (4 weights), light + dark Material 3 schemes, forced RTL.
- [x] Edge-to-edge, status/nav bar handling, bottom navigation (4 destinations).
- [x] Dashboard: net worth, active accounts, Jalali month income/expense, card carousel,
      recent transactions, empty states.
- [x] Accounts: list, count/limit UI, add/edit form, live card preview, auto bank detection,
      brand-colour bank emblem, IBAN/account number/SMS sender, active toggle, delete
      confirmation + cascade warning.
- [x] Manual transaction bottom sheet: type, amount in the selected unit, Persian-words
      preview, account, category, Jalali date picker, note, validation, saving state. The picker
      only allows today or earlier — future days are disabled and the next-month arrow stops at
      the current month; the domain layer rejects a future timestamp as well.
- [x] Transactions: day-grouped list, today/yesterday labels, filters, totals, empty state. Each row
      and the detail screen show the time of day the transaction happened.
- [x] Settings: privacy statement, Toman/Rial display unit, version (the temporary roadmap section
      was removed entirely in 1.0.1).

> Design note (0.8.3): a manual entry can be backdated freely but never dated in the future, so
> no row can land in a month that has not started. Both the add sheet and the edit screen pass
> `maxDate = JalaliDate.today()` to the shared Jalali picker, and `resolveDraft` repeats the check
> so direct use-case calls are covered too. SMS-imported rows are unaffected.

### 1.5 Quality
- [x] `JalaliDateTest` (known dates, leap year, decade round-trip, month range, formatting).
- [x] `IranianBanksTest` (13 BINs, BluBank vs Saman, Persian digits, unknown/short).
- [x] `CardFormatterTest`, `MoneyFormatterTest`, `PersianDigitsTest`, `UiMoneyTest`,
      `PersianNumberWordsTest`, `BidiTextTest`.
- [x] `AccountRepositoryImplTest` (limit, update/delete) using fake DAO.
- [x] `SaveAccountUseCaseTest` (normalization, invalid card/BIN/IBAN, edit path).
- [x] `AddTransactionUseCaseTest` (amount/account/category validation, manual insert).
- [x] `./gradlew testDebugUnitTest` green — 46 tests, JDK 17 + Android SDK 35.
- [x] `./gradlew assembleDebug` green — `app-debug.apk` produced.
- [x] Tagged and published `v0.1.0` with the debug APK on GitHub Releases.
- [x] Published `v0.1.1` (unit switch, amount previews, bidi card fix, bank emblems, icon).
- [ ] Manual smoke test on emulator/device (add account → add transaction → relaunch).

### Phase 1 acceptance criteria
- User can add at most 6 accounts; the 7th is blocked with a Persian message.
- Typing 6 known digits shows the correct bank name/colour and emblem; unknown BIN is rejected.
- Switching Toman/Rial in Settings instantly reformats every amount and money input.
- Money inputs show the amount in Persian words under the field, in the selected unit.
- Card numbers render in logical order (no mirrored groups) inside the RTL layout.
- A manual expense/income persists, adjusts the account balance, and appears on dashboard/list.
- Jalali month totals are correct; dates render in Persian digits.
- App is RTL, Vazirmatn everywhere, readable in light and dark themes.
- All unit tests pass; no internet permission exists.

---

## Phase 2 — SMS Automation Engine ✅

**Goal:** bank SMS become transactions automatically, with a parser that is provably
correct on realistic Iranian formats and never double-counts.

**Status:** complete. 109 unit tests green, `assembleDebug` and `lintDebug` green.

### 2.1 Sync abstraction
- [x] `domain/sync/TransactionSyncSource`:
      `fun observeIncomingTransactions(): Flow<ParsedTransaction>`.
- [x] `domain/model/ParsedTransaction` (amountRials, type, timestamp, bank hint, sender,
      last4/account hint, balanceRials?, rawBody, hash, confidence).
- [x] `domain/sync/SyncCoordinator` that merges sources (SMS now, stubs later).
- [x] `NotificationSyncSource` stub + `BankApiSyncSource` stub (empty flows, documented).

### 2.2 Parser (pure Kotlin, no Android imports)
- [x] `SmsTextNormalizer`: Persian `۰-۹` and Arabic `٠-٩` → ASCII; Arabic `ي`/`ك` → Persian
      `ی`/`ک`; remove ZWNJ/RLM/LRM/bidi marks; normalize `،`/`٬`/`,`; collapse whitespace.
- [x] `SmsParser` API: `parse(sender: String, body: String, receivedAt: Long): ParsedTransaction?`.
- [x] Type detection: expense keywords (`برداشت`, `خرید`, `کسر`, `انتقال از`, `پرداخت`),
      income keywords (`واریز`, `افزایش`, `سود`, `انتقال به`, `بستانکار`), plus sign fallback.
- [x] Amount extraction: labels `مبلغ`, `برداشت`, `واریز`, `خرید`; support `ریال`/`تومان`;
      Toman → Rials ×10.
- [x] Balance extraction (`مانده`, `موجودی`) and currency for it.
- [x] Account/card hint: last 4 digits near `حساب`, `کارت`, `…۱۲۳۴`.
- [x] Bank detection: sender ID map (`9830009417` etc.) + body bank name + BIN if present.
- [x] Java date parsing from `1403/08/12 14:30` with fallback to receive time.
- [x] Dedupe hash: SHA-256 of `sender + normalizedBody + timestampWindow` (±60s bucket).
- [x] Never throw; malformed input returns `null` with no crash/log of full body.
- [x] `SmsParserTest` covers the four PRD samples plus malformed/promo/OTP/Toman/date/dedupe
      cases — 39 parser/normalizer tests, all green.

### 2.3 Account routing
- [x] Match incoming sender to the sender IDs stored on `AccountEntity.smsSenderId`
      (comma-separated list; each account may have several).
- [x] A message is imported **only** when its sender matches an account; bank name,
      "only account" and generic short-code heuristics never route on their own.
- [x] If several accounts share a sender, the last-4-digit hint breaks the tie.
- [x] Unknown senders are ignored and never stored; bank-like unknown senders are offered as
      one-tap suggestions in Settings.
- [x] If still ambiguous: stored in `sms_inbox` review queue; never silently assigned.
- [x] `SmsAccountRouterTest` + `SmsSenderIdsTest` cover sender, multiple senders, last4,
      inactive, unknown-sender and ambiguous cases.

### 2.4 Receiver & ingestion
- [x] `RECEIVE_SMS` / `READ_SMS` in manifest; telephony declared optional.
- [x] `@AndroidEntryPoint` `SmsReceiver : BroadcastReceiver` for `SMS_RECEIVED`
      (multipart-safe, `goAsync`, no INTERNET).
- [x] Parse → route → insert via `TransactionRepository` with `rawSmsHash`; balance auto-update.
- [x] Duplicate SMS is ignored (`insert` returns -1); `IngestParsedSmsUseCaseTest` proves it.

### 2.5 Historical sync
- [x] `SmsInboxReader` using `ContentResolver` + `Telephony.Sms.Inbox.CONTENT_URI`,
      projection limited to `_id, address, body, date`.
- [x] Full-range scan from epoch 0 with no message cap (older builds stopped at 5,000), proven on
      an emulator with 6,000 synthetic messages and unit-tested above 5,000.
- [x] Ingest only messages whose sender ID is registered on an account; skip already-hashed
      rows and record bank-like unknown senders as suggestions instead of importing them.
- [x] Settings action «همگام‌سازی پیامک‌های قبلی» with progress + result summary, including the
      oldest message scanned and the oldest transaction actually imported, so a sender-routing
      gap is distinguishable from an inbox that does not contain older messages. Ignored messages
      are broken down into unparsed, no-matching-account and rejected counts.
- [x] The transactions list has an «همه ماه‌ها» mode, so historically imported rows are visible
      without stepping back through every Jalali month.
- [x] Runtime permission flow: rationale card, denied state, "open settings" deep link,
      never crash on denial.

### 2.6 Reconciliation
- [x] If parsed `balanceRials` differs from account balance, a **pending reconciliation** is
      queued for review when auto-apply is off; never applied silently without a record.
- [x] Auto-apply of the bank-reported balance is on by default (auditable, toggleable): it
      keeps the balance equal to the bank after a historical import, which would otherwise
      double-count past activity. Turning it off leaves items for manual approval in the
      review screen.

### 2.7 Quality
- [x] Parser and normalizer are unit-tested with no Android dependencies.
- [x] Receiver/ingestion tested with fakes; a duplicate insert changes balance once.
- [x] No SMS body in logs; DB stores hash + short preview only. No analytics, no network.
- [ ] Manual test on a device with real (or emulated) bank SMS for 3 banks.
- [x] Update `AGENT.md` phase table; release `v0.2.0`.

### 2.8 Bonus — offline digital assets
- [x] `Finance` tab: seeded popular coins (BTC, ETH, USDT, DOT, …).
- [x] Manual wallet add/edit/delete, decimal amounts, optional manual Rial value.
- [x] "اتصال کیف پول" stub explains the feature is not available yet; no exchange login.
- [x] `SaveCryptoWalletUseCaseTest` covers validation and update paths.

### 2.9 Live prices and sender-ID-only SMS (0.3.0 / 0.4.0)
- [x] Public Nobitex stats from `apiv2.nobitex.ir`, Toman/USD switch, cached last prices.
- [x] Batch requests split on failure so one unknown symbol cannot hide the rest; USD derived
      from `usdt-rls`; `dayChange` treated as a percentage; invalid TON replaced by DOT.
- [x] Sender ID list on each account (comma-separated, no schema migration); routing uses the
      sender only, with last-four digits as a tie-breaker.
- [x] Unknown senders ignored and never stored; bank-like unknown senders offered in Settings.
- [x] Account form shows per-bank sender suggestions (e.g. Bank Melli `09830009417`).

### 2.10 Real-phone SMS reliability (0.5.0)
- [x] Sender IDs are not split on spaces: `0983 000 9417` is one ID, and lists saved by
      0.4.0 with space-split fragments are repaired on load.
- [x] `ParsedTransaction.accountSuffix` records the last five digits of `شماره حساب`; the
      router uses it to break shared-sender ties and as a bank-like fallback for rotated
      short codes.
- [x] Parser accepts `ساعت`-prefixed and dash-joined times, two-digit Jalali years, a time on
      a separate line, plain `انتقال`/`خرید`/`برداشت`/`شارژ`/`قبض`, and label-adjacent
      amounts without a currency unit (treated as Rials).
- [x] Promotional filtering still rejects messages that only mention `خرید`.

### 2.11 Bank Melli signed amounts (0.5.1)
- [x] A trailing `+`/`-` after the amount decides income/expense and overrides keywords, so
      `انتقال:3,210,000+` is income while `برداشت:1,234,000-` is expense.
- [x] `مانده:` amounts without `ریال`/`تومان` are read as Rials, so bare-amount SMS still
      update the account balance.
- [x] `MMDD-HH:MM` lines (`0916-22:33`) are parsed with the year taken from the receive time.
- [x] 5-digit `حساب:54321` lines already yield account suffix `54321`.

### 2.12 Balance from re-sync (0.5.2)
- [x] An already-imported SMS (duplicate hash) now still applies its reported `مانده` when
      auto balance is on. Historical sync runs oldest-first, so the newest message wins.
- [x] Fixes upgrades from 0.5.0, where every message was stored without balance and a
      re-sync could never repair the total.

### 2.13 Newest messages are never truncated (0.5.3)
- [x] The inbox query now walks newest-first and is reversed before ingest, so the
      5,000-message cap drops the oldest SMS instead of hiding recent months.
- [x] Sync window allows a five-minute clock-skew grace after `now`.
- [x] Regression scenario: an inbox with thousands of messages still imports today's
      bank SMS and leaves the newest `مانده` on the account.

### 2.14 Real Bank Melli label coverage (0.5.4)
- [x] Bare amounts are recognised after `حواله پل`, `انتقالی`, `خریداینترنتی` (with or
      without the space) and `خرید شارژ`, in addition to the labels already supported.
- [x] A bare number followed by `+`/`-` is accepted as the amount even when the label is
      unknown, with a guard so date dashes (`0917-09:58`) are never read as a sign.
- [x] Unsigned transfers (`انتقال`) take their direction from the bank's reported balance
      when the delta equals the amount; the explicit sign always wins.
- [x] Verified against a real Bank Melli thread: the non-transaction account-opening notice
      is the only ignored message, and every transaction message is imported.

### Phase 2 acceptance criteria
- A bank SMS creates exactly one transaction, assigns the correct account, and updates balance.
- Duplicate/replayed SMS never double-counts.
- The 4 PRD sample SMS + 25 test cases parse correctly; promotional SMS is ignored.
- Permissions are requested with a rationale; denial leaves the app fully usable manually.
- Historical sync imports past bank SMS without duplicates.
- Parser has no Android imports and 100% of its tests pass.

### Phase 2 acceptance criteria
- A bank SMS creates exactly one transaction, assigns the correct account, and updates balance.
- Duplicate/replayed SMS never double-counts.
- The 4 PRD sample SMS + 25 test cases parse correctly; promotional SMS is ignored.
- Permissions are requested with a rationale; denial leaves the app fully usable manually.
- Historical sync imports past bank SMS without duplicates.
- Parser has no Android imports and 100% of its tests pass.

---

## Phase 3 — Analytics, Security & Portability 🟡

**Goal:** the app becomes a complete daily driver: transfers, charts, lock, backup/export.
Implementation is complete and unit-tested; on-device verification and human review remain.

### 3.0 First-launch onboarding
- [x] Welcome screen asks for the user's name and stores it locally for the dashboard greeting.
- [x] Optional app lock step: the app password is mandatory; fingerprint/face and a 3×3 pattern
      are optional shortcuts. Only salted PBKDF2 hashes are stored, never the secret itself.
- [x] Forgot-password recovery through the device screen lock (PIN/pattern/password), which lets
      the user set a new app password without touching data.
- [x] First-account step reuses `SaveAccountUseCase` (bank detection, 5-digit suffix, balance).
- [x] Optional sender-ID field with bank suggestions, so the first account is ready for automatic
      SMS capture from the start.
- [x] Optional one-shot inbox sync with the SMS permission asked in context; shows a Persian
      summary (scanned/inserted/duplicates) and a "continue" action.
- [x] «فعلاً رد کن» skips the account step; the user can add a card later from «حساب‌ها».
- [x] Existing installs skip account creation instead of adding a duplicate.
- [x] Final «همه چیز آماده است» confirmation before the dashboard.
- [x] Unit tests for step transitions, preference persistence and first-account validation.

### 3.1 Internal transfers
- [x] UI: «انتقال بین حساب‌ها» with source/destination (must differ) + amount + date + note.
- [x] Deduct source, add destination atomically; one `INTERNAL_TRANSFER` row.
- [x] Excluded from income/expense totals and category charts.
- [x] Validation: same account, insufficient balance warning, inactive accounts.
- [x] Transaction detail/edit/delete UI (delete reverses balance atomically).

### 3.2 Dashboard analytics
- [x] Compose Canvas donut of expenses by category for the Jalali month.
- [x] Income vs expense bar/line for last 6 Jalali months.
- [x] Month switcher (previous/next Jalali month) on dashboard/transactions.
- [x] «همه ماه‌ها» toggle in transactions, including totals and day headers across years, so
      imports going back to 1402 are immediately visible.
- [x] A year view («سال») beside month and all transactions, with year arrows and yearly totals.
- [x] A card filter («همه کارت‌ها» + one chip per card) with that card's own balance for the
      selected month/year/all-time window; rows show «ملی ۴۶۶۳» vs «ملی ۳۴۸۹».
- [x] Month arrows are pinned to the screen edges instead of moving with the label width, so
      repeated taps keep working on every month name.
- [x] Previous months show that month's end-of-month balance instead of today's total;
      recent transactions follow the selected month.
- [x] Historical balances prefer the last bank-reported «مانده» on or before the month end;
      today's balance minus later movements is only the fallback when no SMS carried one.
- [x] Category breakdown list with percentages; empty/loading states.
- [x] Chart colours accessible in light/dark; legends in Persian.

### 3.3 Security
- [x] App password is mandatory when the lock is enabled; stored as a salted PBKDF2-HMAC-SHA256
      hash (120k iterations), never plaintext and never logged.
- [x] Optional fingerprint/face shortcut (`BiometricPrompt`, biometric-only) and optional in-app
      3×3 pattern shortcut, both stored as salted hashes.
- [x] Lock screen is password-first; shortcuts fall back to the password, which always works.
- [x] Forgot-password recovery verifies the device screen lock (PIN/pattern/password) and then
      lets the user set a new app password; the database is never touched.
- [x] Settings: enabling requires setting a password; disabling and changing the password require
      the current password. Legacy installs with the old device-credential lock are asked once to
      create an app password.
- [x] Lock on launch and on return from background (>30s).
- [x] No screenshot in recents (`FLAG_SECURE`) only while the lock is enabled — approved.
- [x] Lock state never blocks Room migrations or data integrity.
- [x] Unit tests for hashing/verification, pattern validation, lock setup and legacy migration.

### 3.4 Privacy mode
- [x] Eye toggle on dashboard masks every balance as `••••••`.
- [x] Mask propagates to cards, totals, transactions, account list, SMS review and chart centre.
- [x] Preference persists locally (SharedPreferences); default off.
- [x] Amounts still usable in forms; only display is masked.

### 3.5 Backup / restore (JSON)
- [x] Export all 4 tables + schema version + timestamps to JSON via SAF (`CreateDocument`).
- [x] Import with validation: schema version, SHA-256 checksum, replace-only strategy,
      confirmation dialog, all-or-nothing transaction.
- [x] Never require storage permission (SAF only); no cloud.
- [x] Tests for round-trip serialization and invalid/corrupt files.

### 3.6 CSV export
- [x] Export transactions with UTF-8 **BOM** so Excel shows Persian correctly.
- [x] Columns: date (Jalali + ISO), account, type, amount Rials, amount Toman, category, note,
      source (manual/SMS), hash.
- [x] Proper escaping of commas/quotes/newlines and formula-injection guard; SAF `CreateDocument`.

### 3.7 Quality
- [x] Unit tests: transfer balances/totals, backup round-trip, CSV escaping, privacy masking state,
      onboarding transitions.
- [ ] Instrumented/UI smoke tests for lock and transfer flows (optional but preferred).
- [ ] Human review; update release notes and tag the release.

### 3.8 Experience polish (0.6.5)
- [x] Warmer, bolder welcome screen with a short «این‌ها را با حساب‌یار دارید» feature list.
- [x] Theme choice (سیستم / روشن / تیره) in Settings plus a cycling sun/moon icon on the
      dashboard and onboarding headers; follows the device by default.
- [x] Completed roadmap rows removed from Settings; only Phase 4 remains.
- [x] `balanceAfterRials` stored on each imported SMS transaction (Room v2 → v3 with migration);
      re-syncing an old inbox backfills the reported `مانده` on rows imported before the column.
- [x] JSON backup carries `balanceAfterRials`; the checksum is computed over the file's own text,
      so backups from 0.6.4 and earlier still verify after the new field.
- [x] Month-end balances for previous months read the latest reported balance at/before the
      month end, then apply later movements rather than only back-computing from today.
- [x] Card labels are bank short name + last four digits, so two cards from the same bank are
      distinguishable in rows, detail, settings and the card filter.
- [x] Unit tests for the SMS-anchored balance, card labels, card filtering and the year scope.

### 3.9 Dashboard card focus (0.6.6)
- [x] Privacy eye moved beside the «موجودی کل» caption inside the balance card.
- [x] Card selector on the dashboard balance card (`همه کارت‌ها` + one row per card) that narrows
      the balance, income/expense figures, charts and recent rows to the chosen card.
- [x] Removed the duplicated balance summary card from the transactions tab; scopes and the card
      chips remain.
- [x] Unit tests for the dashboard's combined and per-card figures.

### 3.10 Settings cleanup (0.6.7)
- [x] The lock screen's three shortcuts (password, fingerprint/face, pattern) are now a single
      «روش ورود» dropdown instead of two separate toggles; password always remains available and
      biometric options are hidden when the device has no enrolled sensor.
- [x] Settings uses one dropdown component for multi-choice rows, so the lock card fits a phone
      screen without a wall of switches.

### 3.11 Melli account-suffix routing (0.6.8)
- [x] Bank Melli prints only the last five digits of `شماره حساب` in its transaction SMS; all of a
      user's Melli cards share one sender ID. Routing therefore relies on the account suffix stored
      in each account's «۵ رقم آخر شماره حساب» field, with the card's last four only as a stronger
      hint when the bank prints it.
- [x] Added `MelliSharedSenderRoutingTest`, which parses real-shaped Melli deposit/withdrawal
      bodies and routes them over three cards that share `09830009417`, asserting the right card for
      `54321`, `54322` and `54323`, and that a suffix matching no card is queued as ambiguous.
- [x] Verified on the emulator: two injected Melli messages carrying only `شماره حساب` became
      2,500,000 Rials income on card `۳۴۸۹` and 1,000,000 Rials expense on card `۵۱۲۷`; the sync
      summary reported `در انتظار بررسی: ۰` and each card's balance followed its own `مانده`.

### Phase 3 acceptance criteria
- A transfer moves money between own accounts without changing income/expense reports.
- Dashboard charts match repository totals for the selected Jalali month.
- The app lock gates the UI but never loses data; a forgotten password is recovered through the
  device screen lock, and fingerprint/pattern remain optional shortcuts.
- Privacy mode hides every balance and survives relaunch.
- Backup on one install restores identically on another; CSV opens correctly in Excel.

---

## Phase 4 — Smart Financial Assistant ✅ (shipped in `v1.0.0`)

**Goal:** proactive, local-only budgeting and savings guidance.

### 4.1 Account budgets
- [x] Set/edit a per-account, per-month limit (schema v5 `account_budgets` + migration 4→5 + repository + UI).
- [x] Monthly progress per account for the selected Jalali month (all expenses, any category,
      including SMS rows with no category).
- [x] Plan the next month separately; each month keeps its own ceiling.
- [x] Free-form budget tag per account (placeholder «مثلاً حساب پس‌انداز»).
- [x] End-of-month reminder (last three days) via WorkManager when next month has no budget,
      posted at most once per upcoming month; POST_NOTIFICATIONS requested from the budget screen.
- [x] Usage-threshold notifications at 80% and 100% (per account, once per account and month).
- [x] Budget overview screen + two-month selector + dashboard card; over-budget styling.
- [x] Unit tests for month-scoped spend, remaining, percent, over-budget and reminder decisions.

> Design note (0.7.2): budgets are **per account and per month**, not per category. SMS
> automation leaves most rows uncategorized, so category budgets would undercount real spending.
> Every `EXPENSE` row on the account counts; internal transfers and income do not. The upcoming
> month starts empty on purpose, so the end-of-month reminder can prompt the user to plan it.
>
> Threshold note (0.9.5): after an expense dated inside the running Jalali month is inserted or
> edited, `TransactionRepositoryImpl` asks `BudgetThresholdNotifier` to re-check the month. The pure
> `BudgetThresholdPlanner` compares each active account's monthly spending with its budget:
> `spent × 100 ≥ budget × 80` reaches the 80% alert and `spent ≥ budget` reaches the 100% alert.
> Announced keys (`1405-9:<accountId>:80` and `:100`) are stored in local preferences so each alert
> fires once per account and month across restarts; one large expense that jumps past 100% posts
> only the 100% alert and records both keys; a new month starts fresh. Alerts go to the «هشدار
> بودجه» channel, name the account label and Jalali month, and never include an amount. If the user
> has not granted notification permission the keys are not recorded, so after enabling notifications
> the current state is reported on the next expense. Income, transfers, backdated rows and accounts
> without a budget never trigger alerts. The budget screen's notification card now asks for the
> permission for both alerts and the end-of-month reminder.

### 4.2 Savings goals (قلک پس‌انداز)
- [x] CRUD goals: title, target, current, optional deadline (screen + Jalali date picker).
- [x] Quick top-ups: 100,000 / 1,000,000 Toman preset chips (shown as 1,000,000 / 10,000,000 in
      Rial) plus a free-form amount; each contribution adds to the goal's current savings (atomic
      `currentAmountRials = currentAmountRials + delta`).
- [x] Progress UI + remaining amount + days left, plus summary card and dashboard entry.
- [x] Suggested weekly saving = remaining / weeks left (guarded for zero/negative deadlines).
- [ ] Optional contributions linked to a transaction (needs a human decision; goals stay manual).
- [x] Unit tests for progress, weekly suggestions, over-fill, overdue and view-model CRUD.
- [x] New or edited goals reject a deadline before today (picker `minDate` + view-model check).

> Design note (0.8.0): a goal's `currentAmountRials` is edited by hand; there is no automatic link
> from transactions. 0.8.1 adds quick top-ups (preset chips and a free-form amount) that add on top
> of the collected amount; 0.8.2 fixes the presets at 100,000 / 1,000,000 Toman (1,000,000 /
> 10,000,000 in Rial). The weekly hint spreads the remaining amount over the **whole weeks** left,
> rounding up; it disappears when there is no deadline or the deadline has passed. Progress is
> clamped for the bar but the label may exceed 100% when a goal is over-filled.

### 4.3 50/30/20 insights
- [x] App suggests 50/30/20 of the month's income with Persian explanations.
- [x] The user records each bucket's amount by hand through the month.
- [x] Each recorded amount is listed so a wrong entry can be deleted.
- [x] The insight opens on the stored install month and can move forward up to the running month.
- [x] Dashboard analytics shows the buckets as a donut, coloured as the user records them.
- [x] Tapping a donut slice (or its legend chip) reveals the amount and share of income.
- [x] Closing the amount dialog discards the typed value, so every opening starts from zero.
- [x] Handle zero/negative income and transfers (excluded).
- [x] Unit tests for allocation math and edge cases.

> Design note (0.9.1): the first 0.9.0 cut derived the buckets from a per-category mapping. After
> user review that was dropped: the app **suggests** a split and the user **records** amounts.
> Each bucket card has a plus button; it reveals an amount field whose hint shows the remaining
> suggested amount (masked in privacy mode). Every addition is a row in `bucket_entries` (schema
> v7, migration 6→7) and the bucket's actual amount is the sum of its rows, scoped to the selected
> Jalali month. Categories, expenses and transfers never change the actuals; only `INCOME` rows of
> the month feed the recommendation. Recommendations are 50/30/20 of income with the division
> remainder folded into savings, so they always add up to income. Zero or negative income yields
> zero recommendations and no percentages while manual amounts stay visible. The legacy
> `categories.spendingBucket` column remains for schema compatibility but is not read or written;
> the «پس‌انداز» category stays as a normal expense category. Bucket entries are part of the JSON
> backup.
>
> Review note (0.9.2): each bucket card lists its individual entries (amount + delete) so a wrong
> addition can be undone without touching the others. Closing the inline amount field with X
> discards the typed value, so reopening starts from zero. The dashboard analytics card now draws
> a Needs/Wants/Savings donut using the same bucket colours and only includes buckets that actually
> have a recorded amount; tapping a slice or its legend chip shows that bucket's amount and percent
> of income, which is the touch equivalent of a tooltip (all masked in privacy mode). Savings goals
> reject a deadline earlier than today in both the date picker (`minDate`) and the view model.
>
> Month-bound note (0.9.3): the install month is stored once in preferences (`insight_start_month`,
> `"1405-9"`) on the app's first launch. The insight opens on that stored month, the left arrow walks
> forward as far as the running month, and the right arrow walks back only to the stored month. A
> fresh install therefore starts at its own install month (e.g. دی for a December install), while a
> device set up in آذر keeps آذر as the first month after the calendar moves on. The ViewModel falls
> back to the running month and writes it if the preference is missing, which also covers upgrades
> from 0.9.2.
>
> Keyboard note (0.9.4): the plus button opens a compact `AlertDialog` instead of expanding the card,
> because the inline field sat at the bottom of a long card and the numeric keyboard covered it. The
> platform repositions dialog windows above the keyboard, so the digits stay readable on small
> screens. «انصراف» or a tap outside discards the value, so reopening always starts empty; the
> per-entry delete list is now always visible, not only while entering an amount.

### 4.4 Quality
- [x] Notification permission (Android 13+) rationale; app remains usable without it.
- [x] No background network; WorkManager local only.
- [x] Update docs; tag `v1.0.0`.

> Release note (1.0.0): no feature or schema change compared to 0.9.5. Phases 1–4 are complete and
> verified build/test/lint green. The GitHub release now carries `app-release.apk` — a minified
> release build (package `ir.hesabyar.app`, versionName `1.0.0`) signed with a project-owned release
> key (certificate SHA-256 `995a9b80…bad5510`, APK Signature Scheme v2) — alongside the debug APK
> for existing debug installs. Release signing reads a git-ignored `keystore.properties`; the
> keystore is kept outside the repository. The optional 4.2 item (linking goal contributions to
> transactions) stays unchecked by design: goals remain manual.
>
> Release note (1.0.1): the «نقشه راه» (Roadmap) section was removed from Settings entirely — its
> heading, the Phase 4 row and the `RoadmapRow` composable. «درباره حساب‌یار» now follows the
> display-unit card directly. No other behavior, schema, permission or dependency change. The
> release attaches both `app-release.apk` (signed minified build, versionCode 36) and
> `app-debug.apk` (`ir.hesabyar.app.debug`, 1.0.1-debug).

### Phase 4 acceptance criteria
- Account budgets are per account and per month; planning the next month never changes this month.
- In the last three days of a month, one local reminder is posted when the upcoming month has no
  budget for any active account; it is posted at most once per upcoming month.
- Usage-threshold notifications are posted locally at 80% and 100% of an account's monthly budget,
  once per account, month and threshold, and never include amounts.
- Savings goal progress and weekly suggestion are correct for edge dates.
- A new or edited savings goal cannot carry a deadline in the past (today is allowed).
- 50/30/20 suggestions are 50/30/20 of the month's income; actuals are the user's manual
  per-bucket entries for that month, and categories never affect either side.
- A recorded bucket amount can be deleted individually; the insight can reach the stored install
  month but never an earlier month, and never a month after today.
- All notifications are local, cancellable, and require no account.

---

## Phase 5 — Debt tracking ✅ (v1.1.0, extended in v1.2.0 and v1.3.0)

**Goal:** let the user record money they owe and follow it down over time, optionally reflecting
repayments in an account and reminding them before due dates.

- [x] Add a debt with title, original amount, already-paid amount and optional creditor.
- [x] Debt kind: «بانکی» (bank) or «شخصی / سایر» (personal); bank debts can link to one of the
      user's accounts (optional; account deletion clears the link with `ON DELETE SET NULL`).
- [x] Timing: due-dated (Jalali date picker; past dates allowed for already-overdue debts) or
      continuous (no due date, never overdue).
- [x] Derived status: remaining = total − paid, paid percent, progress, days left, due today,
      overdue; settled debts are never overdue.
- [x] Repayment dialog adds on top of the paid amount, caps at the original amount, rejects
      overpayment and offers a «تسویهٔ کامل» shortcut; editing corrects paid/title/type/timing.
- [x] Manual repayment («ثبت پرداخت») only lowers the debt's remaining amount: it never creates
      a transaction or changes an account balance; overpayments are rejected (v1.3.0 removed the
      1.2.0 «ثبت هم‌زمان از حساب» switch and its auto-created expense).
- [x] Transaction ↔ debt linking (v1.3.0): on any `EXPENSE` transaction's detail screen a
      «بدهی مرتبط» card links it to a debt with remaining > 0 («وصل به بدهی»), switches it to
      another debt («تغییر بدهی») or releases it («حذف ارتباط»). Linking adds
      `min(amountRials, debt remaining)` to the debt's paid total and stores `debtId` +
      `debtAppliedRials` on the expense in one Room transaction; unlinking, deleting the expense,
      editing its amount or changing its type away from expense releases/re-applies exactly that
      amount. Deleting a debt clears links on its expenses (the expenses stay). Only expenses are
      eligible; settled debts are not offered.
- [x] Automatic SMS linking (v1.3.0): when an `EXPENSE` SMS is ingested (live or historical sync)
      and its normalized body contains one of `قسط`, `اقساط`, `وام`, `تسهیلات`, `قرض`, `بدهی`,
      it is linked to the single debt on the same account that has `autoLinkSms` enabled and
      remaining > 0; zero or multiple candidates leave it as a normal expense for manual linking.
      The debt edit dialog shows the «ثبت خودکار پرداخت از پیامک» switch only for bank debts with
      a linked account (default on for new debts; stored false otherwise), and active auto-link
      debts show a note on their card. Raw SMS text is only matched on-device and never stored.
- [x] Local due-date reminders: a daily `DebtReminderWorker` + pure `DebtReminderPlanner` posts a
      notification from 3 days before the due date through the due day, once per debt and due
      timestamp, on the «یادآور بدهی» channel. No amounts are included; continuous and settled
      debts never alert; keys are saved only when posted. Debts screen has a reminder permission
      card for the shared POST_NOTIFICATIONS permission.
- [x] Debt list sorted with overdue/soonest active debts first, continuous next, settled last;
      summary card with remaining, active count, paid progress and overdue count.
- [x] Dashboard «بدهی‌ها» card (remaining, active count, progress, overdue count) opening the
      debts screen; Rials stored, Toman/Rial display and privacy mode mask every amount.
- [x] Room schema v8: `debts` table, `MIGRATION_7_8` and exported `8.json`.
- [x] Room schema v9 (v1.3.0): `transactions.debtId`/`debtAppliedRials`, `debts.autoLinkSms` (default
      0; existing bank debts with an account set to 1), `MIGRATION_8_9` and exported `9.json`.
- [x] JSON backup includes debts and transaction links; restore keeps valid rows and dropped links
      to missing accounts, keeps transaction links only for existing debts + positive expense
      applied amounts, and `autoLinkSms` only for bank debts with an account.
- [x] Unit tests for debt math/status/summary, debts view-model CRUD, validation, payments,
      auto-link flag persistence, SMS loan-keyword matching and single-candidate picking, ingest
      auto-link invocation, transaction-detail link/unlink/change state, reminder
      planning/window/idempotency, ordering, dashboard summary, backup round-trip and legacy-file
      coverage.

> Design note (1.1.0): debts mirror savings goals in reverse. Paid amounts are recorded by hand,
> so the user's ledger stays truthful to the bank; by default a repayment only lowers the debt.
> A debt is stored with `totalAmountRials`, `paidAmountRials`, `isContinuous` and nullable
> `dueTimestamp`; the calculator clamps remaining at zero and treats only active due-dated debts
> whose date passed as overdue. Account-linked debts show the linked account's label and are not
> narrowed by the dashboard card filter.
>
> Reminder and linked-payment note (1.2.0): the daily debt reminder runs as its own unique
> WorkManager job (`debt_due_reminders`) alongside the budget reminder. Reminders cover days-left
> 0..3 inclusive and are remembered per `debtId:dueTimestamp`, so moving the due date schedules a
> new reminder while restarting the app stays quiet. The notification names the title and Jalali
> date (today / tomorrow / N days) and no amount. The «ثبت هم‌زمان از حساب» switch on the payment
> dialog is off by default because bank SMS installments may already be imported as expenses;
> when enabled, the payment creates a manual `EXPENSE` transaction (no category, description
> «بازپرداخت بدهی — <title>») after account validation and deletes it again if the debt update
> throws, so debt and account stay in step. Deleting that transaction later does not reverse the
> debt; the footer on the debts screen tells the user so.
>
> Linked-repayment note (1.3.0): the «ثبت هم‌زمان از حساب» switch and generated expense were removed
> because the bank already sends a transaction SMS for the installment. Manual «ثبت پرداخت» now
> only lowers `paidAmountRials`. Instead, expense transactions are linked to debts: the link stores
> `transactions.debtId` and `debtAppliedRials` (the exact amount added, `min(amount, remaining)`),
> so unlinking/editing/deleting can reverse precisely that amount; the expense remains a normal
> account expense and is never duplicated. `DebtLinkRepositoryImpl` performs link/unlink/auto-link
> in `database.withTransaction`, and `TransactionRepositoryImpl` keeps the link in step on
> add/update/delete. `DebtSmsMatcher` checks the normalized SMS body for `قسط`, `اقساط`, `وام`,
> `تسهیلات`, `قرض`, `بدهی` and picks an auto-link debt only when the account has exactly one
> candidate (`accountId` matches, `autoLinkSms` true, remaining > 0). Schema v9 migration sets
> `autoLinkSms = 1` for existing `kind = 'BANK' AND accountId IS NOT NULL` debts.

---

## Visual refresh and icon set ✅ (v1.4.0)

**Goal:** give every bank a recognisable original emblem and make the whole app feel more polished,
using only local vector/Canvas drawings and no new permissions or dependencies.

- [x] `BankSymbols` maps all catalogue banks to distinct original emblems (Melli arches, Mellat
      sun, Saman diamonds, Pasargad column, Keshavarzi sprout, Sepah shield, Tejarat globe, Saderat
      chevrons, EN Bank hexagon spark, Parsian crown, BluBank droplet, Shahr skyline, Ayandeh
      sunrise; v1.8.0 adds Refah and Middle East Bank); unknown/custom bank names get a generic
      bank-building emblem.
- [x] `BankLogo` draws the emblem on a brand gradient tile (light brands get a dark glyph);
      `BankCard` gained a gold EMV-style chip, contactless waves, embossed watermark emblem,
      English bank name and account pill; add-account tile and bank badges updated.
- [x] `CategoryIcons` maps 45+ icon names to icons and per-category accent colours (the 16 default
      categories plus coffee, groceries, transport, fuel, pharmacy, insurance, fitness, beauty,
      clothing, toys, pets, books, home utilities, internet, mobile, subscriptions, music, cinema,
      charity and more); `CategoryBadge` used in transaction rows, add sheet and detail screen;
      transaction rows show a small bank emblem badge.
- [x] Shared visual language: refreshed light/dark colour schemes with explicit surface-container
      tones; `AppTopBar` with tinted icon tile on every screen; `IconTile`, restyled
      `SectionHeader` and layered `EmptyState`; filled selected icons in the bottom navigation;
      animated `BudgetProgressBar`.
- [x] Screen polish: dashboard avatar/month pill/frosted income-expense figures/quick actions/
      colour-coded feature cards; gradient summary cards on Accounts and Transactions; privacy hero
      card and colour-coded tiles in Settings; segmented type selector and coloured category chips
      in AddTransactionSheet; iconized detail rows in TransactionDetail; gradient wallet hero in
      Finance; `<monochrome>` launcher icon layer.
- [x] `BankSymbolsTest` verifies every catalogue bank has a distinct non-generic emblem and keyword
      fallbacks work. No schema change (still v9), no new permissions/dependencies/network calls;
      privacy mode masks every amount in the new cards and dialogs.

---

## Account setup & SMS sender picker ✅ (v1.5.0)

**Goal:** let accounts exist without a card number, make the SMS sender ID mandatory, and replace
manual sender typing with a Poolaki-style GUI picker backed by the device inbox.

- [x] **Card-less bank accounts:** `accounts.cardNumber` is nullable (schema v10,
      `MIGRATION_9_10` rebuilds the table, unique index keeps allowing many NULLs); domain
      `Account.cardNumber` is `""`; `SaveAccountUseCase` accepts an empty card when a supported
      bank from `IranianBanks` is chosen, and still rejects partial cards, unknown BINs, missing
      suffixes and missing sender IDs.
- [x] **Bank picker:** `BankPickerField` + `BankPickerDialog` list all catalogue banks (15 since
      v1.8.0) with their emblems and scroll to all of them; locked with a check when a valid card BIN already
      detected the bank. The preview card shows «حساب بانکی بدون کارت» and the add/edit form
      works end-to-end for a card-less account; Accounts screen shows «حساب ۵۴۳۲۱» in the number
      slot and transaction joins fall back to the account suffix; backup reads/writes nullable
      `cardNumber` (legacy missing field = card-less).
- [x] **Sender ID mandatory:** removed the «(اختیاری)» label from onboarding, enforced at least
      one sender ID in `SaveAccountUseCase`, `AccountFormViewModel.save` and
      `OnboardingViewModel.saveFirstAccount`; forms show «الزامی» and a red hint while empty.
- [x] **GUI sender picker:** `SmsSenderSelector` shows selected senders as removable, bank-badged
      chips and opens a bottom sheet that requests SMS permission if needed, scans the inbox via
      `LoadSmsSenderCandidatesUseCase` on `@CpuDispatcher`, and lists bank-like senders with bank
      emblem, sender ID, message count and checkbox; manual entry stays available in the sheet.
      Raw SMS bodies are reduced in memory and never logged, stored or shown. Onboarding and
      account edit use the same selector.
- [x] **Softer placeholders:** `appTextFieldColors()` makes placeholder text a lighter grey in
      all 40 `OutlinedTextField`s across the app.
- [x] Tests: `LoadSmsSenderCandidatesUseCaseTest`, `SaveAccountUseCaseTest` (card-less, mandatory
      sender), `AccountFormViewModelTest` and `OnboardingViewModelTest` (mandatory sender, bank
      choice, card-less save, picker loading), `BackupJsonTest` card-less/legacy coverage — 395
      tests total. Emulator verified the 9→10 migration, inbox scan (Melli sender with 6102
      messages), card-less account creation/edit/delete and every bank reachable in the picker.

---

## Account types, current-account overdraft & income profile ✅ (v1.6.0)

**Goal:** model Iranian account kinds, allow an agreed overdraft only on «جاری» accounts, ask
about income style at onboarding, and let the user simulate spending until the next income with
an editable, clearly labelled rate/ceiling assumption.

- [x] **Account kinds:** `AccountType` — `CURRENT` («جاری»), `SHORT_TERM` («کوتاه‌مدت»),
      `QARZ_AL_HASANEH` («قرض‌الحسنه»). Schema **v11** (`MIGRATION_10_11`, `11.json`) adds
      `accounts.accountType` (default `CURRENT`), `overdraftLimitRials` (default `0`) and
      `overdraftRateBps` (default `2400` = 24.00%). Existing accounts migrate as جاری without
      an overdraft ceiling, so they cannot go negative until the user sets one.
- [x] **Income profile:** onboarding now asks after the name whether the user is a fixed-salary
      employee (`FIXED_SALARY`) or a flexible freelancer (`FLEXIBLE`), plus a required monthly
      amount in the selected display unit; the profile is stored only in local preferences.
      Existing installs can edit it from Settings → «شغل و درآمد ماهانه».
- [x] **Suggested ceiling & rate:** `OverdraftPolicy` suggests 3× fixed monthly salary for an
      employee or 1× average monthly income for a freelancer; the suggestion is always editable
      and can be cleared to 0 (no overdraft). Annual rate defaults to an editable 24% assumption
      (no single universal Iranian bank overdraft rate was found; banks set ceilings/rates per
      contract). Both fields appear only for جاری accounts on the account form and first-account
      onboarding step; the preview card and accounts list show the type and ceiling.
- [x] **Enforcement:** only `CURRENT` accounts may go negative, and only down to
      `-overdraftLimitRials`; `SHORT_TERM`, `QARZ_AL_HASANEH` and جاری with limit 0 must stay
      non-negative. Manual expenses, transfers, edits and deletion of income check
      `OverdraftPolicy.violationMessage`; income is never blocked and SMS ingest
      (`isManual = false`) keeps its existing bypass. `SaveAccountUseCase` rejects negative new
      balances, ceilings below existing debt, negative balances on non-current types and rates
      outside 0..10000 bps; non-current accounts store limit 0/default rate. Editing an untouched
      negative balance preserves its exact stored value.
- [x] **Simulator:** «شبیه‌ساز اضافه برداشت و سود» (`OverdraftSimulator`, pure + read-only)
      spreads spending until the next income over 1–90 days, accrues daily interest with
      BigDecimal/integer math and reports lowest balance, maximum overdraft, approximate interest,
      days in overdraft, final balance after income, ceiling-exceeded flag and whether income
      clears the debt. Inputs are never persisted and no ledger row is written.
- [x] **Backup:** JSON export/restore includes `accountType`, `overdraftLimitRials` and
      `overdraftRateBps`; legacy backups missing them restore `CURRENT`/0/2400 (missing JSON keys
      are filled explicitly because Gson does not apply Kotlin defaults) and invalid overdraft
      data is rejected before replacing local data.
- [x] **Privacy:** every new amount (suggestions, ceiling, debt, simulator results, Settings
      income card) goes through the privacy-mode masking helpers.
- [x] Tests: `OverdraftPolicyTest`, `OverdraftSimulatorTest`, additions to
      `SaveAccountUseCaseTest`, `AddTransactionUseCaseTest`, `TransferAndEditTransactionTest`,
      `TransactionDetailViewModelTest`, `AccountFormViewModelTest`, `OnboardingViewModelTest`
      and `BackupJsonTest` — 440 tests total. Emulator verified migration 10→11, Settings
      income dialog + suggestion, applying/saving the ceiling, the simulator result, a negative
      جاری expense within the ceiling, rejection beyond the ceiling, rejection on a کوتاه‌مدت
      account, privacy masking, and cleanup back to the baseline data.
- [x] **1.6.1 hotfix:** 1.6.0 shipped `OnboardingScreen.kt` with all Persian strings
      double-encoded (the file was rewritten once with Windows PowerShell ANSI read/write during
      a compile fix); onboarding text displayed as mojibake while the rest of the app was
      unaffected. 1.6.1 reverses the double encoding, adds a repo-wide mojibake scan before
      release, and leaves behaviour/schema/data untouched.

---

## GitHub auto-update check ✅ (v1.7.0)

**Goal:** keep the app updated by checking the public GitHub release on every app open and from a
manual «بررسی به‌روزرسانی» button in Settings.

- [x] **Public repository:** `AlirezaARG-space/hesabyar` was made public at the user's request;
  no secrets/keystore were present in the working tree or history.
- [x] **Public release check:** `GitHubReleaseDataSource` performs one unauthenticated
  `GET https://api.github.com/repos/AlirezaARG-space/hesabyar/releases/latest` over
  `HttpURLConnection` (no new dependency/permission; `INTERNET` already existed).
  `GitHubReleaseParser` reduces the response to tag, release page URL and the
  `app-release.apk` asset URL, accepting only `https://github.com/...` pages and https assets.
  `AppVersion.isNewer` compares the tag with `BuildConfig.VERSION_NAME` locally (handles `v`
  prefix, `-debug` suffix, missing segments and rejects unparseable tags).
  No account, device, financial or SMS data is sent; offline/rate-limit failures leave the app
  usable with a Persian retry message.
- [x] **Shared state:** `AppUpdateChecker` (singleton, one request at a time) exposes
  `UpdateUiState` (`IDLE`, `CHECKING`, `UP_TO_DATE`, `AVAILABLE`, `FAILED`) to both
  `RootViewModel` and `SettingsViewModel`; nothing is persisted.
- [x] **On every app open:** `MainActivity.onStart()` calls `RootViewModel.checkForUpdates()`,
  so each cold start or return to foreground runs the check. When a newer version is available
  and the app is unlocked/onboarded, `MainActivity` shows a dismissible «به‌روزرسانی موجود است»
  dialog (نسخهٔ جدید X) with «دریافت نسخهٔ جدید» (opens the GitHub release page) and «بعداً».
  Dismissal lasts for the current session/version; the next fresh start can prompt again.
- [x] **Settings card:** «به‌روزرسانی برنامه» shows the current version, state text, a
  «دریافت نسخهٔ جدید» button when available, and an always-available «بررسی به‌روزرسانی» /
  «بررسی دوباره» button (disabled while checking). Settings privacy/about copy and the manifest
  comment now list both allowed public endpoints (Nobitex prices and the GitHub update check).
- [x] **Tests:** `AppVersionTest`, `GitHubReleaseParserTest`, `AppUpdateCheckerTest` — total 455
  tests. Emulator verified the real GitHub API check (UP_TO_DATE for the installed version),
  the Settings card and manual re-check, and that data/schema (v11) are untouched.

---

## بانک رفاه & بانک خاورمیانه ✅ (v1.8.0)

**Goal:** add Refah Bank and Middle East Bank to the supported bank catalogue (card BIN
detection, SMS/keyword recognition, bank picker, card preview and original emblems).

- [x] **Catalogue:** `IranianBanks.all` gained **بانک رفاه** (`رفاه`, `Bank Refah`, `#0D47A1`,
      BIN `589463`) and **بانک خاورمیانه** (`خاورمیانه`, `Middle East Bank`, `#006064`, BINs
      `585947`, `505809`), from public Iranian card-BIN datasets. `detect()` matches the longest
      BIN, so the new ranges work in card entry, SMS parsing and `SmsParser.detectBank` (the
      Persian name `بانک رفاه` also matches text `بانک رفاه کارگران`). The picker now lists 15
      banks.
- [x] **Original emblems:** `BankSymbol` gained `REFAH` (sheltering bowl cradling a seed) and
      `MIDDLE_EAST` (compass star with a solid centre diamond), drawn in `BankLogo`/`drawBankSymbol`
      on the 24×24 grid; `BankSymbols.symbolFor` maps both catalogue names and keyword fallbacks
      (`رفاه`/`refah`, `خاورمیانه`/`khavar`/`middle east`). Monogram for خاورمیانه is `خاور`.
- [x] **Tests:** `IranianBanksTest` covers `589463`, `585947` and `505809` plus monograms;
      `BankSymbolsTest` still asserts every catalogue bank has a distinct non-generic emblem (now
      15) and covers keyword matching — 456 tests total.
- [x] **Emulator verified:** `1.8.0-debug` over `1.7.0-debug`; bank picker scrolled to
      «بانک رفاه» and «بانک خاورمیانه»; selecting خاورمیانه previewed «Middle East Bank» /
      card-less card; entering `5894631234567890` auto-detected «بانک رفاه» and
      `5859471234567890` auto-detected «بانک خاورمیانه» with the locked «بانک از روی شماره کارت
      تشخیص داده شد.» hint. No schema/data changes.
- [x] No new permissions, dependencies, network calls or schema change (still v11).

---

## Settings hierarchy, SMS noise filter & portrait lock ✅ (v1.9.0)

**Goal:** make Settings easier to scan with important things first and less important things at
the bottom, stop offering one-off/personal SMS senders in sender-selection UI, and prevent
auto-rotate from recreating the screen and re-triggering the lock.

- [x] **Grouped Settings layout:** `SettingsScreen` now shows three labelled sections via
      `SettingsSectionTitle`:
      - «امنیت و داده‌های مهم» — SecurityCard, SmsAutomationCard, DetectedSendersCard, BackupCard;
      - «شخصی‌سازی و نمایش» — IncomeProfileCard, ThemeCard, UnitCard;
      - «درباره و به‌روزرسانی» — About card, then **UpdateCard at the very bottom** with
        «بررسی به‌روزرسانی»/«بررسی دوباره».
- [x] **SMS noise filter:** `BankSmsSenders.MIN_BANK_SENDER_MESSAGES = 3` and
      `hasEnoughBankMessages()`; `LoadSmsSenderCandidatesUseCase` drops senders with fewer than 3
      bank-like messages from the picker, and `DetectedSendersCard` hides the same 1–2 message
      senders from Settings. Picker/detected copy states the ≥3-message rule; manual sender entry
      stays available for rare legitimate senders. Raw SMS bodies still never leave the inbox
      scan (only sender/count/bank name).
- [x] **Portrait-only shell:** `MainActivity` has `android:screenOrientation="portrait"` in the
      manifest, so a phone with auto-rotate enabled never rotates the app, recreates the activity
      or asks for the app-lock password again after rotation.
- [x] **Tests:** updated picker fixtures to 3 messages and added a 1–2-message exclusion test in
      `LoadSmsSenderCandidatesUseCaseTest`; `AccountFormViewModelTest` / `OnboardingViewModelTest`
      fixtures updated. Total 457 tests. Emulator verified the new Settings order, the sender
      picker/card hiding low-count senders, and the portrait-locked activity under auto-rotate.
- [x] No schema change (v11), no new permissions, dependencies or network calls.

---

## جاری overdraft without interest, negative SMS balance & «قابل استفاده» ✅ (v1.10.0)

**Goal:** simplify the current account to a pure ceiling-based overdraft (no profit for now),
make SMS-reported balances including negative ones authoritative, and show how much credit is
still usable when the balance is negative.

- [x] **Profit/interest removed for now:** removed the annual rate field from
      `OverdraftFields`/account form/onboarding and the interest rows/parameter from
      `OverdraftSimulator`/`OverdraftSimulatorSheet`; `OverdraftPolicy` only keeps the ceiling,
      limits, suggestions, available credit and violation messages. The hidden
      `accounts.overdraftRateBps` column/backup field stays at default 2400 for compatibility
      (Room schema still **v11**, no migration). CURRENT type description no longer mentions
      «سود».
- [x] **Negative SMS `مانده` support:** `SmsParser` accepts leading/trailing minus
      (`-7,000,000 ریال`, `70,000,000- ریال`, `−۷,۰۰۰,۰۰۰ ریال`), Persian digits, Toman/Rial and
      bare Rial balances, plus zero balances; transaction amounts remain positive and separate.
- [x] **Balance always from the latest SMS of each account:** removed the «ثبت خودکار ماندهٔ
      بانک» preference/Settings switch; `IngestParsedSmsUseCase` and `AssignInboxSmsUseCase`
      always set the account balance to the reported `مانده` (negative allowed) and record a
      resolved `AUTO_APPLIED` audit row when it differs; duplicate/re-sync messages update too.
      `HistoricalSmsSyncUseCase` sorts messages oldest-first so the newest SMS for each account
      is applied last. Manual/ledger incomes stay additive: −7M balance + 27M salary → 20M, not
      27M.
- [x] **«قابل استفاده» math & display:** `OverdraftPolicy.availableCreditRials(balance, limit)` =
      `(balance + limit).coerceAtLeast(0)`; with ceiling 14M and balance −7M it shows
      «قابل استفاده: ۷,۰۰۰,۰۰۰ تومان». Displayed on negative جاری account rows, bank cards, the
      account edit form's overdraft panel and the add-transaction sheet, all privacy-masked.
- [x] **Manual entry enforcement unchanged:** only CURRENT accounts may go negative, within the
      ceiling; income is never blocked; non-current types stay non-negative.
- [x] **Tests:** negative balance parser cases (`SmsParserTest`), always-applied/negative balance
      ingest & sync tests (`IngestParsedSmsUseCaseTest`, `HistoricalSmsSyncUseCaseTest`), balance-only
      simulator cases (`OverdraftSimulatorTest`), available-credit math (`OverdraftPolicyTest`),
      updated form tests — **458 tests total**.
- [x] **Emulator verified:** `1.10.0-debug` over `1.9.0-debug`; temporary DB state
      (limit 140,000,000 Rials, balance −70,000,000 Rials) showed «بدهی اضافه برداشت: ۷,۰۰۰,۰۰۰
      تومان از سقف ۱۴,۰۰۰,۰۰۰» + «قابل استفاده: ۷,۰۰۰,۰۰۰ تومان» on the account row, the edit form
      showed the same «قابل استفاده از سقف اضافه برداشت» with no rate/سود field, the simulator
      had no سود row, and Settings showed the always-from-latest-SMS copy without a toggle. Data
      restored to baseline (schema v11, 3 accounts, 6105 transactions, `integrity_check = ok`).

---

## Sectionized accordion Settings menu ✅ (v1.11.0)

**Goal:** replace the stacked Settings cards with a menu-style, sectionized list where clicking a
row expands its section, matching the attached reference image.

- [x] **Accordion layout:** one rounded bordered `Surface` list containing `SettingsExpandableRow`
      items — icon at the leading edge, bold title, short end-aligned summary and a chevron
      (`ChevronLeft` collapsed / `ExpandMore` expanded). All sections are **collapsed by default**;
      tapping a row expands it and collapses the previously open section (`expandedSection` saved
      with `rememberSaveable`).
- [x] **Sections in order:** امنیت (lock/password/methods/privacy) → پیامک‌های بانکی (SMS
      permission/sync/review + «شناسه‌های فرستندهٔ شناسایی‌شده») → پشتیبان‌گیری و خروجی (JSON
      backup/restore + CSV) → شغل و درآمد (income profile) → ظاهر و نمایش (theme + display unit)
      → درباره و به‌روزرسانی (About + update check at the bottom). Collapsed summaries show live
      state (e.g. lock/privacy, SMS active/needs permission, income registered, app version).
- [x] **Embedded content without duplicate headers:** existing cards (`SecurityCard`,
      `SmsAutomationCard`, `DetectedSendersCard`, `BackupCard`, `IncomeProfileCard`, `ThemeCard`,
      `UnitCard`, `UpdateCard`, `SettingsCard`) gained `embedded = true` and render through the new
      `SettingsBlock` (no outer Surface/header when expanded; standalone styling preserved).
      `SettingsSectionTitle` and the stacked-card layout were removed.
- [x] **No schema/data/permission/network change.** Privacy hero card kept at the top.
- [x] **Emulator verified:** `1.11.0-debug` over `1.10.0-debug`; initially all six rows collapsed
      (امنیت، پیامک‌های بانکی، پشتیبان‌گیری و خروجی، شغل و درآمد، ظاهر و نمایش، درباره و به‌روزرسانی).
      Tapping امنیت showed lock/privacy switches without a duplicate header; tapping ظاهر و نمایش
      collapsed امنیت and showed theme chips + unit chips; tapping درباره و به‌روزرسانی showed
      About + current version + «برنامه به‌روز است» + «بررسی دوباره»; tapping پیامک‌های بانکی
      showed SMS sync/review plus the detected-senders block. Data untouched (schema v11,
      3 accounts, 6105 transactions). Tests unchanged at 458.

---

## Notification settings section & new-transaction category alert ✅ (v1.12.0)

**Goal:** gather every notification control in its own Settings section, and alert on a newly
recorded SMS transaction with «می‌خوای بنویسی برای چی بوده؟» so tapping it opens the detail
screen and lets the user choose the category right there.

- [x] **Settings → «اعلان‌ها» section:** added to the accordion between SMS and backup. Contains
      notification permission state with «فعال‌سازی» (requests POST_NOTIFICATIONS on Android 13+,
      otherwise opens the app's notification settings page), plus three switches stored locally
      and defaulting on: «اعلان تراکنش‌های جدید»، «یادآور بودجه»، «یادآور بدهی‌ها». All local; no
      amount in notification text.
- [x] **Moved existing notification UI:** removed the `BudgetReminderCard` from `BudgetsScreen`
      and `DebtReminderCard` from `DebtsScreen` (and their duplicate permission helpers); budget
      reminder & threshold workers and debt reminder workers now respect the new toggles
      (`BudgetReminderWorker`, `BudgetThresholdNotifier.evaluate`, `DebtReminderWorker`).
- [x] **New transaction alert:** `TransactionAlertNotifier` on channel `transaction_alerts`
      (created in `HesabYarApp`) posts title «تراکنش جدید ثبت شد» / text «می‌خوای بنویسی برای
      چی بوده؟» + hint «برای دیدن جزئیات و انتخاب دسته‌بندی لمس کنید.» with a PendingIntent
      carrying `MainActivity.EXTRA_OPEN_TRANSACTION_ID`. `SmsReceiver` calls it only for a live
      `SmsIngestResult.Inserted` (historical sync, duplicates, queued messages and manual entries
      never alert). Uses `AppNotifications.areEnabled` and the transaction-alert switch.
- [x] **Notification tap opens transaction detail:** `MainActivity` consumes the extra from
      `onCreate`/`onNewIntent`, keeps it across lock/onboarding, and `AppNavHost(openTransactionId,
      onOpenTransactionHandled)` navigates to `TransactionDetail` once.
- [x] **Set category directly in details:** `QuickCategoryCard` on `TransactionDetailScreen` asks
      «می‌خوای بنویسی برای چی بوده؟» when uncategorized and shows the matching category chips;
      tapping calls `TransactionDetailViewModel.setCategory`, which saves immediately via
      `UpdateTransactionUseCase` (preserving account/amount/date/note, ignoring categories of
      the wrong type) and shows «دسته‌بندی ثبت شد: …».
- [x] **Tests:** 3 new `TransactionDetailViewModelTest` cases for immediate category save, wrong
      type rejection and replacing a category while keeping the note/amount; 2
      `TransactionAlertNotifierTest` cases for exact alert wording and distinct channel — total
      **463 unit tests**. No schema change (v11), no new permission (POST_NOTIFICATIONS existed),
      no new dependency or network call.
- [x] **Emulator verified:** `1.12.0-debug` over `1.11.0-debug`; Settings showed «اعلان‌ها» row
      with active summary, expanding showed active status, three switches and the text including
      «می‌خوای بنویسی برای چی بوده؟»; toggling «اعلان تراکنش‌های جدید» persisted
      `transaction_alerts_enabled=false` and toggling back restored true. Starting MainActivity
      with `--el open_transaction_id 18222` (the notification tap payload) opened the transaction
      detail with «می‌خوای بنویسی برای چی بوده؟» and category chips; tapping «خوراک» wrote
      `categoryId=1` to that transaction immediately, then the transaction's category was restored
      to null. Database stayed schema v11 with 6105 transactions.

---

## Category picker UX, smarter categories & in-app updater ✅ (v1.13.0)

**Goal:** make categorizing a new SMS transaction feel finished, give the category list practical
Iranian-life defaults with search/recent/suggestions/custom entries, and update the app from
inside the app with a BitChord-style progress window.

- [x] **Category picker sheet:** `CategoryPickerSheet` opens automatically from the notification
      deep link (`openCategoryPicker=true`), otherwise from the detail card. It contains a search
      field, «پیشنهاد» (SMS-derived guess), «اخیراً استفاده شده» (newest DB categories for that
      type), all matching categories in a 3-column grid, and an inline «دسته‌بندی جدید» form.
      Choosing saves immediately, closes the sheet, updates the detail card and shows an exact
      «ثبت شد» Snackbar. A failed save keeps the sheet open with `categoryError`. Internal
      transfers show «انتقال بین حساب‌های خودت است و دسته‌بندی نمی‌خواهد.» and never open the picker.
- [x] **Expanded defaults:** kept all 16 original entries and «خرید» unchanged; appended 13 defaults:
      خرید اینترنتی، کارت به کارت (هزینه و درآمد)، شارژ و اینترنت، قسط و وام، بیمه، اجاره و شارژ
      ساختمان، پوشاک، حیوانات خانگی، خیریه، یارانه، بازگشت وجه، پروژه و فریلنسری.
      `SeedDefaultCategoriesUseCase` inserts only missing `(name, type)` rows, so upgrades add
      defaults once without duplicates, overwriting user categories or consuming ids.
- [x] **Custom categories & icons:** `CategoryRepo.insert` + `CategoryRules.suggestIconName` pick a
      fitting local icon automatically; `CategoryIcons` maps `swap_horiz` for کارت به کارت.
- [x] **Smart SMS suggestions:** `CategoryRules.suggestCategoryName` matches in-memory SMS wording
      by type; `IngestParsedSmsUseCase` stores only the resolved category id in the new
      `transactions.suggestedCategoryId` (Room v12, `MIGRATION_11_12`, `12.json`, backup field).
      Raw SMS text is still never persisted or logged; suggestions are never auto-applied.
- [x] **In-app updater:** `UpdateDialog` shows «تازه‌ها» (plain-text release notes from GitHub),
      download progress, Cancel/Retry, and install actions. `GitHubReleaseParser` now reads body,
      asset size and optional SHA-256 digest; `GitHubApkDownloadSource` streams only the exact
      `app-release.apk` release asset with GitHub-only redirects and digest verification into
      app cache; `UpdateDownloadManager` owns shared state; `ApkInstaller` uses `FileProvider`
      and Android's package installer (`REQUEST_INSTALL_PACKAGES`). `UpdateInstalledReceiver`
      tries to reopen the app after replacement. Android's system confirmation is still required.
- [x] **Release notes in Persian:** GitHub release notes for v1.13.0 and newer are written in
      Persian so the in-app «تازه‌ها» section is Farsi; the formatter only strips Markdown
      markers/links and never translates or invents text.
- [x] **Tests:** new `CategoryRulesTest`, `SeedDefaultCategoriesUseCaseTest`,
      `ReleaseNotesFormatterTest`, `UpdateDownloadPolicyTest`; extended detail ViewModel, ingest,
      parser, checker and backup tests — **492 unit tests** (from 463). Lint/assemble debug and
      release green.
- [x] **Emulator verified:** `1.13.0-debug` over `1.12.0-debug`, schema migrated 11→12 with all
      6105 transactions and `integrity_check=ok`; 29 categories seeded (new names/icons present);
      notification payload `--el open_transaction_id 18222` auto-opened the picker with «پیشنهاد»
      for خرید اینترنتی; tapping the suggestion closed the sheet, showed «ثبت شد» and wrote
      `categoryId=33`; reopening showed «اخیراً استفاده شده» and all new categories; inline custom
      category `TestShop` was created with an auto icon and saved; a temporary internal transfer
      showed the category note. For the updater a temporary `1.0.0-debug` build found GitHub
      v1.12.0, displayed «تازه‌ها» / «دریافت به‌روزرسانی», downloaded 3,853,017-byte
      `app-release.apk` with live progress (۰٪ → ۸۹٪ → کامل), opened Android's package installer
      with «Do you want to install an update…», and Cancel/close removed the cache file. Test DB
      changes and version name were restored afterwards.

---

## Cross-cutting gates (every phase)

- [x] `./gradlew testDebugUnitTest` and `assembleDebug` green.
- [ ] Light/dark, RTL, 360dp and tablet smoke test.
- [x] No new permissions/network without explicit approval.
- [x] No money as floating point; Rials in DB.
- [x] Room migration + schema JSON if entities changed.
- [x] `AGENT.md` phase table and this file updated.
- [x] Human review before the next phase starts (approved through 0.9.5 and for `v1.0.0`).

> The 360dp/tablet/light-dark device smoke pass is the one gate that has not been recorded as a
> separate run; verification so far used the 1600×900 emulator with light theme. Keep the box
> unchecked until that pass is done on physical/small-screen devices.

## Suggested GitHub labels

`phase-1` `phase-2` `phase-3` `phase-4` · `parser` `room` `ui` `security` `privacy`
`testing` `docs` · `blocked` `needs-review`
