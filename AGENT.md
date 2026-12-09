# AGENT.md — HesabYar (حساب‌یار)

This file is the working contract for any agent or developer continuing this repository.
Read it before touching code, then follow `docs/PHASES.md`.

---

## 1. Product in one paragraph

HesabYar is a **privacy-first, offline-by-default personal finance app for Iranian users**.
It tracks bank accounts, manual income/expenses now, and (from Phase 2) automatically turns
Iranian bank SMS into transactions. The UI is Persian, fully RTL, uses **Vazirmatn**, the
**Jalali (Shamsi)** calendar, and stores every amount as **Rials in `Long`**.

**Non-negotiable privacy invariants**

- Exactly one network capability: optional crypto prices from the public Nobitex API
  (`https://apiv2.nobitex.ir`), added in 0.3.0 with explicit human approval. No other host,
  SDK or endpoint may be added without asking again.
- No accounts, analytics, crash reporting, ads, telemetry, cloud sync or remote config.
- Network requests must contain **no personal data** — only public coin symbols.
- All price logic has an offline path: cached last-known prices, and every non-crypto feature
  works with no connectivity.
- `android:allowBackup="false"` — the user moves data only through explicit export (Phase 3).
- SMS content never leaves the device and is never logged in full.

If a requested feature breaks any of these, stop and ask the human.

---

## 2. Stack and pinned versions

| Layer | Choice |
|---|---|
| Language | Kotlin 2.0.21, Coroutines + Flow |
| UI | Jetpack Compose Material 3, Compose BOM 2024.12.01 |
| Architecture | MVVM + Clean-ish layers (`domain`, `data`, `presentation`) |
| DI | Dagger Hilt 2.53.1 (KSP) |
| DB | Room 2.6.1 (KSP), schema export enabled |
| Navigation | Navigation Compose 2.8.5 |
| Calendar | Custom `JalaliDate` converter (no third-party lib) |
| Build | AGP 8.7.3, Gradle 8.11.1, JDK 17, compileSdk 35, minSdk 26 |
| Charts | Not yet — Vico in Phase 3 |
| Tests | JUnit 4, `kotlinx-coroutines-test` |

Version catalog: `gradle/libs.versions.toml`. Add dependencies there, never inline versions.

---

## 3. Repository layout

```
hesabyar/
├── AGENT.md
├── README.md
├── docs/
│   └── PHASES.md                 # task board: phases, acceptance criteria
├── gradle/libs.versions.toml
├── app/
│   ├── schemas/                  # exported Room schemas (commit these)
│   └── src/
│       ├── main/java/ir/hesabyar/app/
│       │   ├── HesabYarApp.kt    # @HiltAndroidApp + category seeding
│       │   ├── MainActivity.kt   # edge-to-edge, forced RTL
│       │   ├── data/
│       │   │   ├── local/        # Room entities, DAOs, AppDatabase, Converters, migrations
│       │   │   ├── mapper/       # entity <-> domain
│       │   │   ├── repository/   # repository implementations
│       │   │   └── sms/          # SmsReceiver, SmsInboxReader (Android boundary)
│       │   ├── domain/
│       │   │   ├── bank/         # IranianBanks BIN catalogue
│       │   │   ├── crypto/       # coin catalogue + price math
│       │   │   ├── error/        # typed exceptions
│       │   │   ├── model/        # Account, Transaction, Category, Crypto*, SMS models
│       │   │   ├── repository/   # interfaces
│       │   │   ├── sms/          # normalizer, parser, router (pure Kotlin)
│       │   │   ├── sync/         # TransactionSyncSource + stubs + coordinator
│       │   │   └── usecase/      # manual + SMS ingestion + crypto wallet use cases
│       │   ├── di/               # Hilt modules
│       │   ├── presentation/
│       │   │   ├── accounts/     # list + add/edit form
│       │   │   ├── components/   # bank card, transaction row, Jalali picker
│       │   │   ├── dashboard/
│       │   │   ├── finance/      # digital-asset wallets + live prices
│       │   │   ├── navigation/
│       │   │   ├── settings/     # permissions, historical sync, unit, roadmap
│       │   │   ├── sms/          # unassigned SMS + reconciliation review
│       │   │   ├── theme/        # colors, Vazirmatn typography, shapes
│       │   │   └── transactions/ # list, filters, add sheet
│       │   └── util/             # JalaliDate, PersianDigits, formatters
│       └── test/java/ir/hesabyar/app/   # unit tests + fakes
```

Single `:app` module is intentional for Phase 1. Do not split into modules until there is a
concrete build-time reason; the package boundaries already enforce the layers.

---

## 4. Domain rules you must not break

1. **Money is `Long` Rials.** Never store Toman, never use `Double`/`Float` for money.
   Display/input defaults to Toman (`AmountUnit.TOMAN`) and the user can switch to Rial in
   Settings; conversion is `/10` or `*10` in `MoneyFormatter`. Never write the display unit
   into the database.
2. **Transaction inserts/updates are atomic with balance changes.** They go through
   `TransactionRepositoryImpl` inside `database.withTransaction {}`. Do not adjust balances
   from ViewModels or use cases.
3. **`MAX_ACCOUNTS = 6`** is enforced in `AccountRepositoryImpl` under a `Mutex`, not only in UI.
4. **Card numbers are 16 ASCII digits** in the DB. Persian digits and separators are normalised
   at the input boundary.
5. **Bank detection is longest-BIN-first.** BluBank (`62198619`, `62198610`) must beat
   Saman (`621986`). Keep `IranianBanksTest` green.
6. **Jalali dates are computed, never hardcoded as strings.** `JalaliDate` is pure Kotlin and
   unit-tested; use it for every date label, grouping and month range.
7. **Persian UI is forced RTL** in `MainActivity` via `LocalLayoutDirection`. Don't rely on
   device locale for layout. The launcher label is localized by resource qualifier:
   `values/strings.xml` = `HesabYar`, `values-fa/strings.xml` = `حساب‌یار`.
8. **One network path only.** `INTERNET` exists solely for Nobitex public price reads in
   `data/remote/`. No other dependency may perform network I/O; keep unit tests hermetic.
9. **Deleting an account cascades its transactions** (`ON DELETE CASCADE`). The UI warns first.
10. **Room migrations matter.** v1 is the original baseline; v2 adds SMS review,
    reconciliation and crypto tables via `MIGRATION_1_2`. For every schema change:
    bump version, write a `Migration`, add/execute a migration check, commit the exported
    schema JSON (`1.json`, `2.json`, …). Never add `fallbackToDestructiveMigration()`.

### Money display decision

Internally: Rials. UI: Toman by default with a Settings toggle for Rial, Persian digits,
`,` grouping. The selected unit flows through `LocalAmountUnit` so every screen and money
input updates immediately. `UiMoney.display(1_500_000, TOMAN)` → `۱۵۰,۰۰۰ تومان`; money
inputs also echo the amount in Persian words (`AmountWordsPreview`). Odd Rials are floored
**visually only**; an untouched balance field keeps its exact stored Rial value.

### Persian text conventions

- UI copy is Persian, informal-but-clear (e.g. «ثبت تراکنش», «موجودی کل»).
- UI strings currently live inline in composables for speed. When a second locale is added,
  extract to `strings.xml` — do not partially extract now.
- Use `PersianDigits.toPersian()` at the display boundary; keep logic in ASCII digits.
- Use ZWNJ (نیم‌فاصله) in words like «حساب‌ها», «دسته‌بندی», «می‌شود».

---

## 5. Architecture conventions

- **State**: `ViewModel` exposes one immutable `data class ...UiState` as `StateFlow`, produced
  with `combine`/`map` + `stateIn(WhileSubscribed(5_000))`.
- **UI**: stateless-ish composables + `collectAsStateWithLifecycle()`. Navigation callbacks are
  passed down, screens never touch `NavController` directly.
- **Events**: one-shot results use `MutableSharedFlow` (see `AddTransactionEvent`).
- **Errors**: domain throws typed `AccountValidationException`, `AccountLimitReachedException`,
  `TransactionValidationException` with Persian messages; ViewModels catch and surface them.
  Rethrow `CancellationException`.
- **Use cases** hold cross-repository/business validation. Repositories own persistence and
  invariants (limit, atomicity, dedupe).
- **Fakes over mocks.** New tests should use the fakes in `app/src/test/.../testutil`.
- **No business logic in composables.** Formatting helpers are fine.

---

## 6. Build, test, run

Requirements: JDK 17, Android SDK 35 + Build Tools 35.

```bash
# unit tests (must pass before every commit that touches logic)
./gradlew testDebugUnitTest

# debug APK
./gradlew assembleDebug

# install on a connected device/emulator
./gradlew installDebug

# all checks
./gradlew lintDebug testDebugUnitTest assembleDebug
```

On Windows use `gradlew.bat`. Open the repo root in Android Studio and let it sync.

Room schema output: `app/schemas/ir.hesabyar.app.data.local.AppDatabase/1.json`.
Commit it. It is the migration safety net.

---

## 7. Phase status

| Phase | Scope | Status |
|---|---|---|
| 1 | Foundation, Room, RTL/Persian theme, Jalali, accounts, manual transactions | **DONE** (46 tests + debug APK verified) |
| 2 | SMS ingestion + parser + tests + permissions + reconciliation | **DONE** (117 tests + debug APK verified) |
| 2.5 | Crypto live prices (Nobitex), Toman/USD switch, offline cache | **DONE** (167 tests + debug APK verified) |
| 3 | Transfers, charts, biometric, privacy mode, JSON/CSV | Not started |
| 4 | Budgets, savings goals, 50/30/20 insights | Not started |

Additional module delivered with Phase 2: **Finance → digital assets** (popular coins,
manual holdings, optional manual Rial value, wallet-connection stub). 0.3.0 adds live
public prices from Nobitex with a Toman/USD switch and a `SharedPreferences` price cache;
this is the app's only network call and sends no personal data.

Published GitHub Releases: `v0.1.0` (Phase 1), `v0.1.1` (unit switch, previews,
bidi-safe cards, bank emblems, centered icon), `v0.2.0` (Phase 2 SMS engine), `v0.2.1`
(SMS recall + auto balance + install guide), `v0.3.0` (live crypto prices), `v0.4.0`
(sender-ID-only SMS import + working Nobitex batch fetch), `v0.5.0` (space-safe sender
IDs, account-number suffix matching, broader date/keyword parsing), `v0.5.1` (trailing
`+`/`-` direction, bare Rial balances, Bank Melli `MMDD-HH:MM` dates), `v0.5.2`
(re-sync applies the latest `مانده` even for already imported SMS), `v0.5.3` (historical
sync reads the newest inbox messages first instead of stopping months back), `v0.5.4`
(Bank Melli `حواله پل` / `انتقالی` / `خریداینترنتی` / `خرید شارژ` labels, sign-based fallback
for unknown labels, and balance-derived direction for unsigned transfers), and `v0.5.5`
(required five-digit account suffix, reliable dashboard tab from any screen, all-time import
from every registered sender, and Rial-aware transactions summary), each with a debug APK
asset.

Detailed task lists and acceptance criteria: **`docs/PHASES.md`**.

### Phase 1 — completed surface

- Gradle/version catalog, Hilt, Room v1 with all four entities, DAOs, converters, FKs and indices.
- Repositories + mappers; atomic balance updates; 6-account limit.
- BIN catalogue for 13 Iranian banks with longest-prefix matching.
- Persian digits, card formatting/masking/IBAN, Rial↔Toman helpers, amount words preview.
- Custom Jalali calendar: conversion, month lengths, leap years, formatting, month ranges,
  custom date picker, unit tests.
- Vazirmatn typography, light/dark Material 3 theme, forced RTL.
- Settings-controlled Toman/Rial display unit (`LocalAmountUnit`) with instant app-wide reformat.
- Bidi isolation for grouped digits so card numbers never mirror inside the RTL layout.
- Dashboard: net worth, active-account count, Jalali monthly income/expense, card carousel,
  recent transactions.
- Accounts: list, add, edit, delete-with-warning, live card preview, auto bank detection,
  brand-colour bank emblems (monogram tiles), IBAN/account number/multiple SMS sender IDs, active
  toggle, limit UI.
- Transactions: manual income/expense sheet (account, category, amount in the selected unit,
  Persian words preview, Jalali date, note), day-grouped list with filters and totals.
- Seeded default Persian categories.
- Settings/roadmap screen with privacy statement and display-unit choice.
- Unit tests: Jalali, BIN, card/money/Persian digits, amount words, bidi isolation, account
  limit, save-account, add-transaction.

### Phase 2 — completed surface

- Pure-Kotlin `SmsTextNormalizer` (Persian/Arabic digits, yeh/kaf, ZWNJ/bidi marks,
  separators) and `SmsParser` (type/amount/balance/date/account hints, bank detection,
  promotional/OTP filtering, SHA-256 dedupe hash, never throws).
- 45 parser/normalizer tests including the four PRD samples, Toman↔Rial, Persian digits,
  Arabic yeh/kaf, ZWNJ, dot/tab separators, duplicates, huge/zero/negative amounts,
  promo/OTP, dates, salary and available-balance wording.
- `SmsAccountRouter` matches **only** on the sender IDs registered on an account (several per
  account, comma-separated in the existing `smsSenderId` column); last-four digits only break
  a tie between accounts that share a sender. Unknown senders are ignored, never imported;
  bank-like unknown senders appear in Settings as one-tap suggestions. Ambiguous SMS is never
  silently assigned.
- `IngestParsedSmsUseCase` inserts non-manual transactions with `rawSmsHash`, queues
  unassigned SMS, and reconciles the bank-reported balance. Auto-apply of the reported
  balance is **on by default** (auditable, toggleable) so a historical import ends with the
  true bank balance instead of double-counting past activity; turning it off leaves a
  pending reconciliation for manual approval.
- `SmsReceiver` (`@AndroidEntryPoint`, multipart-safe, `goAsync`), manifest permissions
  (`RECEIVE_SMS`, `READ_SMS`, telephony optional), runtime permission rationale and
  "open app settings" fallback in Settings.
- Historical inbox import (`SmsInboxReader` + `HistoricalSmsSyncUseCase`) parses every
  message locally and ingests only messages whose sender ID is registered on an account;
  unknown senders are dropped (a bank-like one is offered as a Settings suggestion). The
  import starts at the very first message on the device and covers every sender registered
  on any account, with progress/summary in Settings.
- Review screen for unassigned SMS and balance reconciliations; unresolved reconciliations
  still require an explicit user action.
- `TransactionSyncSource` abstraction + `SmsSyncSource`, `NotificationSyncSource` and
  `BankApiSyncSource` stubs (empty flows, no network).
- Room v2 migration adds `sms_inbox`, `reconciliations`, `crypto_assets`, `crypto_wallets`;
  exported schema `2.json` committed.
- Localized launcher label: `HesabYar` (default/English) and `حساب‌یار` (`values-fa`).
- Offline Finance tab: seeded popular coins (BTC, ETH, USDT, …), manual decimal holdings,
  optional manual Rial value, edit/delete, and a documented "connect wallet later" stub.

### Known Phase 1 limitations (intentional)

- Bank **official logos** are not bundled (trademarked). Cards use original brand-colour
  monogram emblems; swap them for official assets only if the human supplies licensed files.
- Dashboard analytics are totals only; charts are Phase 3.
- Balance is editable in the account form. This is for initial/reconciliation use; Phase 2 will
  add an explicit SMS-driven reconciliation flow so edits are traceable.
- No transaction edit/delete UI yet (repository already supports delete; UI is Phase 3).
- `INTERNAL_TRANSFER` exists in the schema and is rejected by the use case until Phase 3.
- Crypto prices come only from the public Nobitex stats endpoint; holdings and wallet
  balances are manual. "Connect wallet" remains a UI stub until an API is approved.
- Historical SMS import parses every message locally but ingests only messages whose sender
  ID is registered on an account; unrelated personal messages are ignored and never stored.

---

## 8. What to do next (Phase 3 kick-off)

Phase 2 is complete and awaiting review. Follow `docs/PHASES.md` → Phase 3:

1. Internal transfers with atomic source/destination balance updates.
2. Transaction detail/edit/delete UI (repository already supports delete).
3. Vico/Compose charts, Jalali month switcher, category breakdown.
4. Optional biometric lock + privacy mode.
5. JSON backup/restore and CSV export (SAF only, no storage permission, no cloud).

Keep the Phase 2 invariants: no raw SMS logging, every balance change is auditable (auto-
apply is opt-out, not silent), and parser tests must stay green. Do not start Phase 3 until
the human reviews this phase.

---

## 9. Definition of done (every phase)

- [ ] Feature works in both light and dark theme, RTL, small (360dp) and large screens.
- [ ] All money stored as Rials; no floating point.
- [ ] `./gradlew testDebugUnitTest` green.
- [ ] `./gradlew assembleDebug` green; lint has no new errors.
- [ ] New logic has tests (parser regexes require many tests).
- [ ] Docs updated: this file's phase table + `docs/PHASES.md`.
- [ ] No new permissions, dependencies, or network access without explicit human approval.
- [ ] Manual smoke test: add account → add expense → dashboard/list update → relaunch persists.

---

## 10. Git workflow

- Default branch: `main`.
- Work per phase on a branch: `phase/2-sms-engine`.
- Conventional commits: `feat:`, `fix:`, `test:`, `docs:`, `chore:`.
- Never commit `local.properties`, keystores, real bank SMS, card numbers or IBANs.
- Use fake/synthetic data in tests only.
- Push and open a PR; the human reviews each phase before the next begins.
