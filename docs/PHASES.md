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
- [x] Iranian BIN catalogue (13 banks) + longest-prefix detection + emblem monograms.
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
      preview, account, category, Jalali date picker, note, validation, saving state.
- [x] Transactions: day-grouped list, today/yesterday labels, filters, totals, empty state.
- [x] Settings: privacy statement, Toman/Rial display unit, roadmap, version.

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

## Phase 2 — SMS Automation Engine ⬜

**Goal:** bank SMS become transactions automatically, with a parser that is provably
correct on realistic Iranian formats and never double-counts.

**Gate:** parser and tests reviewed before wiring the receiver.

### 2.1 Sync abstraction
- [ ] `domain/sync/TransactionSyncSource`:
      `fun observeIncomingTransactions(): Flow<ParsedTransaction>`.
- [ ] `domain/model/ParsedTransaction` (amountRials, type, timestamp, bank hint, sender,
      last4/account hint, balanceRials?, rawBody, hash, confidence).
- [ ] `domain/sync/SyncCoordinator` that merges sources (SMS now, stubs later).
- [ ] `NotificationSyncSource` stub + `BankApiSyncSource` stub (empty flows, documented).

### 2.2 Parser (pure Kotlin, no Android imports)
- [ ] `SmsTextNormalizer`: Persian `۰-۹` and Arabic `٠-٩` → ASCII; Arabic `ي`/`ك` → Persian
      `ی`/`ک`; remove ZWNJ/RLM/LRM/bidi marks; normalize `،`/`٬`/`,`; collapse whitespace.
- [ ] `SmsParser` API: `parse(sender: String, body: String, receivedAt: Long): ParsedTransaction?`.
- [ ] Type detection: expense keywords (`برداشت`, `خرید`, `کسر`, `انتقال از`, `پرداخت`),
      income keywords (`واریز`, `افزایش`, `سود`, `انتقال به`, `بستانکار`), plus sign fallback.
- [ ] Amount extraction: labels `مبلغ`, `برداشت`, `واریز`, `خرید`; support `ریال`/`تومان`/
      `ریال` with ZWNJ; Toman → Rials ×10.
- [ ] Balance extraction (`مانده`, `موجودی`) and currency for it.
- [ ] Account/card hint: last 4 digits near `حساب`, `کارت`, `…۱۲۳۴`.
- [ ] Bank detection: sender ID map (`9830009417` etc.) + body bank name + BIN if present.
- [ ] Java date parsing from `1403/08/12 14:30` with fallback to receive time.
- [ ] Dedupe hash: SHA-256 of `sender + normalizedBody + timestampWindow` (e.g. ±60s bucket).
- [ ] Never throw; malformed input returns `null` with no crash/log of full body.
- [ ] `SmsParserTest` covering at least the four PRD samples:
      Melli withdrawal, Mellat deposit, Saman/BluBank purchase in Toman, Persian digits +
      mixed `انتقال وجه … کسر شد`; plus: no amount, negative/zero, huge amount, unknown bank,
      English digits, multiple amounts (pick labelled one), balance-only, promotional SMS
      (must be ignored), duplicate body, Toman vs Rial, Arabic yeh/kaf, ZWNJ.
- [ ] Target: 25+ parser tests, all green.

### 2.3 Account routing
- [ ] Match incoming sender to `AccountEntity.smsSenderId` (exact/contains).
- [ ] If multiple accounts or no sender match, match last-4-digit hint.
- [ ] If still ambiguous: store as "unassigned inbox" (new table) or prompt — decide with human;
      do not silently pick an account.

### 2.4 Receiver & ingestion
- [ ] Add `RECEIVE_SMS` / `READ_SMS` to manifest only now.
- [ ] `@AndroidEntryPoint` `SmsReceiver : BroadcastReceiver` for `SMS_RECEIVED`
      (works with app process start; no INTERNET).
- [ ] Parse → route → insert via `TransactionRepository` with `rawSmsHash`; balance auto-update.
- [ ] Optional: local notification "تراکنش ثبت شد" with amount/account (no full SMS).
- [ ] Duplicate SMS is ignored (`insert` returns -1).

### 2.5 Historical sync
- [ ] `SmsInboxReader` using `ContentResolver` + `Telephony.Sms.Inbox.CONTENT_URI`,
      projection limited to `_id, address, body, date`, paged.
- [ ] Filter to known bank senders + date range; skip already-hashed rows.
- [ ] Settings action «همگام‌سازی پیامک‌های قبلی» with progress + result summary.
- [ ] Runtime permission flow: rationale screen, denied state, "open settings" deep link,
      never crash on denial.

### 2.6 Reconciliation
- [ ] If parsed `balanceRials` differs from account balance, show a review sheet:
      «موجودی حساب به‌روزرسانی شود؟» with old/new.
- [ ] Applying creates an auditable adjustment (or updates balance with timestamp) — no silent
      overwrite; document choice.

### 2.7 Quality
- [ ] Parser and normalizer are unit-tested with no Android dependencies.
- [ ] Receiver/ingestion tested with fakes; a duplicate insert changes balance once.
- [ ] No SMS body in logs, no analytics, no network.
- [ ] Manual test on a device with real (or emulated) bank SMS for 3 banks.
- [ ] Update `AGENT.md` phase table; tag `v0.2.0-phase2`.

### Phase 2 acceptance criteria
- A bank SMS creates exactly one transaction, assigns the correct account, and updates balance.
- Duplicate/replayed SMS never double-counts.
- The 4 PRD sample SMS + 25 test cases parse correctly; promotional SMS is ignored.
- Permissions are requested with a rationale; denial leaves the app fully usable manually.
- Historical sync imports past bank SMS without duplicates.
- Parser has no Android imports and 100% of its tests pass.

---

## Phase 3 — Analytics, Security & Portability ⬜

**Goal:** the app becomes a complete daily driver: transfers, charts, lock, backup/export.

### 3.1 Internal transfers
- [ ] UI: «انتقال بین حساب‌ها» with source/destination (must differ) + amount + date + note.
- [ ] Deduct source, add destination atomically; one `INTERNAL_TRANSFER` row.
- [ ] Excluded from income/expense totals and category charts.
- [ ] Validation: same account, insufficient balance warning, inactive accounts.
- [ ] Transaction detail/edit/delete UI (delete reverses balance atomically).

### 3.2 Dashboard analytics
- [ ] Vico (or Compose Charts) donut of expenses by category for the Jalali month.
- [ ] Income vs expense bar/line for last 6 Jalali months.
- [ ] Month switcher (previous/next Jalali month) on dashboard/transactions.
- [ ] Category breakdown list with percentages; empty/loading states.
- [ ] Chart colours accessible in light/dark; legends in Persian.

### 3.3 Security
- [ ] Optional biometric lock on launch and on return from background (>30s).
- [ ] `BiometricPrompt` with device-credential fallback (PIN/pattern/password).
- [ ] Settings toggle + re-auth before disabling.
- [ ] No screenshot in recents (`FLAG_SECURE`) when lock is enabled — decide with human.
- [ ] Lock state never blocks Room migrations or data integrity.

### 3.4 Privacy mode
- [ ] Eye toggle on dashboard masks every balance as `••••••`.
- [ ] Mask propagates to cards, totals, transactions, account list.
- [ ] Preference persists locally (DataStore/SharedPreferences); default off.
- [ ] Amounts still usable in forms; only display is masked.

### 3.5 Backup / restore (JSON)
- [ ] Export all 4 tables + schema version + timestamps to JSON via SAF (`CreateDocument`).
- [ ] Import with validation: schema version, checksums, conflict strategy (replace/merge) chosen
      by user, confirmation dialog, all-or-nothing transaction.
- [ ] Never require storage permission (SAF only); no cloud.
- [ ] Tests for round-trip serialization and invalid/corrupt files.

### 3.6 CSV export
- [ ] Export transactions with UTF-8 **BOM** so Excel shows Persian correctly.
- [ ] Columns: date (Jalali + ISO), account, type, amount Rials, amount Toman, category, note,
      source (manual/SMS), hash.
- [ ] Proper escaping of commas/quotes/newlines; SAF `CreateDocument`.

### 3.7 Quality
- [ ] Unit tests: transfer balances/totals, backup round-trip, CSV escaping, privacy masking state.
- [ ] Instrumented/UI smoke tests for lock and transfer flows (optional but preferred).
- [ ] Update docs; tag `v0.3.0-phase3`.

### Phase 3 acceptance criteria
- A transfer moves money between own accounts without changing income/expense reports.
- Dashboard charts match repository totals for the selected Jalali month.
- Biometric lock gates the UI but never loses data; fallback to device credential works.
- Privacy mode hides every balance and survives relaunch.
- Backup on one install restores identically on another; CSV opens correctly in Excel.

---

## Phase 4 — Smart Financial Assistant ⬜

**Goal:** proactive, local-only budgeting and savings guidance.

### 4.1 Category budgets
- [ ] Set/edit `monthlyBudgetRials` per expense category (UI + repository).
- [ ] Progress per category for the current Jalali month (spent/limit, remaining).
- [ ] Local notifications at 80% and 100% via WorkManager/notification channel.
- [ ] Notify at most once per threshold per category per month (persist notification state).
- [ ] Budget overview screen + dashboard card; over-budget styling.
- [ ] Unit tests for threshold calculation and once-per-threshold logic.

### 4.2 Savings goals (قلک پس‌انداز)
- [ ] CRUD goals: title, target, current, optional deadline.
- [ ] Progress UI + remaining amount + days left.
- [ ] Suggested weekly saving = remaining / weeks left (guard zero/negative deadlines).
- [ ] Optional contributions linked to a transaction (decide semantics with human).
- [ ] Unit tests for progress and suggestions.

### 4.3 50/30/20 insights
- [ ] Map categories to Needs/Wants/Savings (stored mapping, editable later).
- [ ] Monthly income split vs recommended 50/30/20 with Persian explanations.
- [ ] Handle zero/negative income and transfers (excluded).
- [ ] Unit tests for allocation math and edge cases.

### 4.4 Quality
- [ ] Notification permission (Android 13+) rationale; app remains usable without it.
- [ ] No background network; WorkManager local only.
- [ ] Update docs; tag `v1.0.0`.

### Phase 4 acceptance criteria
- Budget thresholds notify at 80%/100% exactly once per month per category.
- Savings goal progress and weekly suggestion are correct for edge dates.
- 50/30/20 insights reconcile with monthly income/expense totals.
- All notifications are local, cancellable, and require no account.

---

## Cross-cutting gates (every phase)

- [ ] `./gradlew testDebugUnitTest` and `assembleDebug` green.
- [ ] Light/dark, RTL, 360dp and tablet smoke test.
- [ ] No new permissions/network without explicit approval.
- [ ] No money as floating point; Rials in DB.
- [ ] Room migration + schema JSON if entities changed.
- [ ] `AGENT.md` phase table and this file updated.
- [ ] Human review before the next phase starts.

## Suggested GitHub labels

`phase-1` `phase-2` `phase-3` `phase-4` · `parser` `room` `ui` `security` `privacy`
`testing` `docs` · `blocked` `needs-review`
