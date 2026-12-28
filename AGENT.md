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

- Exactly two public, read-only network capabilities, both added with explicit human approval:
  optional crypto prices from the public Nobitex API (`https://apiv2.nobitex.ir`, 0.3.0) and the
  GitHub updater: the update check against the public GitHub Releases API and download of the
  public release APK asset (`app-release.apk`; debug builds use `app-debug.apk`) from that
  release (`api.github.com` / `github.com` / `*.githubusercontent.com`, 1.7.0 check, 1.13.0
  in-app download, after the repository was made public). No other host, SDK or endpoint may
  be added without asking again.
- No accounts, analytics, crash reporting, ads, telemetry, cloud sync or remote config.
- Network requests must contain **no personal data** — only public coin symbols/quote currency
  for prices, or plain public-release GETs with no account, device, financial or SMS data for
  the update check/download (the installed version is compared locally).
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
| Charts | Custom Compose Canvas (category donut, six-month bars, 50/30/20 bucket donut) |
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
│       │   │   ├── backup/       # checksummed JSON codec + atomic replace-only restore
│       │   │   ├── local/        # Room entities, DAOs, AppDatabase, Converters, migrations
│       │   │   ├── mapper/       # entity <-> domain
│       │   │   ├── repository/   # repository implementations
│       │   │   └── sms/          # SmsReceiver, SmsInboxReader (Android boundary)
│       │   ├── domain/
│       │   │   ├── analytics/    # month ranges, category donut, 6-month series
│       │   │   ├── backup/       # BackupData DTOs + BackupFormatException
│       │   │   ├── bank/         # IranianBanks BIN catalogue
│       │   │   ├── crypto/       # coin catalogue + price math
│       │   │   ├── error/        # typed exceptions
│       │   │   ├── export/       # CSV builder (UTF-8 BOM, Excel escaping)
│       │   │   ├── ledger/       # pure balance deltas (transfer-safe)
│       │   │   ├── model/        # Account, Transaction, Category, Crypto*, SMS models
│       │   │   ├── repository/   # interfaces
│       │   │   ├── sms/          # normalizer, parser, router (pure Kotlin)
│       │   │   ├── sync/         # TransactionSyncSource + stubs + coordinator
│       │   │   └── usecase/      # manual, transfer, edit, SMS and crypto use cases
│       │   ├── di/               # Hilt modules
│       │   ├── presentation/
│       │   │   ├── accounts/     # list + add/edit form
│       │   │   ├── components/   # bank emblems/card, icon tiles, AppTopBar, transaction row, Jalali picker
│       │   │   ├── dashboard/
│       │   │   ├── debts/         # bank, personal, due-dated and continuous debts + payments
│       │   │   ├── finance/      # digital-asset wallets + live prices
│       │   │   ├── navigation/
│       │   │   ├── onboarding/   # first-launch name → lock → first account → ready
│       │   │   ├── security/     # biometric prompt + launch lock screen
│       │   │   ├── settings/     # permissions, sync, unit, lock, backup/CSV, about
│       │   │   ├── sms/          # unassigned SMS + reconciliation review
│       │   │   ├── theme/        # colors, Vazirmatn typography, shapes, privacy providers
│       │   │   └── transactions/ # list, filters, add sheet, detail/edit/delete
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
4. **Card numbers are 16 ASCII digits when present; card-less accounts are valid.** Domain
   `Account.cardNumber` uses `""` for a card-less account and `AccountEntity.cardNumber` stores
   `NULL` (schema v10); Persian digits and separators are normalised at the input boundary. A
   card-less account must have a supported bank chosen from `IranianBanks` (`SaveAccountUseCase`
   rejects one without a bank or with a partial/unknown card). Every saved account also needs at
   least one SMS sender ID — the sender is mandatory on the account form and onboarding.
5. **Bank detection is longest-BIN-first.** BluBank (`62198619`, `62198610`) must beat
   Saman (`621986`). Keep `IranianBanksTest` green.
6. **Jalali dates are computed, never hardcoded as strings.** `JalaliDate` is pure Kotlin and
   unit-tested; use it for every date label, grouping and month range.
7. **Persian UI is forced RTL** in `MainActivity` via `LocalLayoutDirection`. Don't rely on
   device locale for layout. The launcher label is localized by resource qualifier:
   `values/strings.xml` = `HesabYar`, `values-fa/strings.xml` = `حساب‌یار`.
8. **Only two public network capabilities, both GitHub/Nobitex-only.** `INTERNET` exists solely
   for Nobitex public price reads (`NobitexPriceDataSource`) and the GitHub updater
   (`GitHubReleaseDataSource` in `data/remote/` for metadata plus `GitHubApkDownloadSource` in
   `data/update/` for the public APK asset). No other dependency may perform network I/O; keep
   unit tests hermetic. The updater only accepts
   `https://github.com/AlirezaARG-space/hesabyar/releases/download/.../app-release.apk` (or
   `app-debug.apk` on debug builds) and redirects to `github.com` /
   `*.githubusercontent.com`.
9. **Deleting an account cascades its transactions** (`ON DELETE CASCADE`). The UI warns first.
10. **Room migrations matter.** v1 is the original baseline; v2 adds SMS review,
    reconciliation and crypto tables via `MIGRATION_1_2`; v3 adds `balanceAfterRials` via
    `MIGRATION_2_3`; v4 adds account budget columns via `MIGRATION_3_4`; v5 adds the
    `account_budgets` table via `MIGRATION_4_5`; v6 adds the legacy `categories.spendingBucket`
    via `MIGRATION_5_6`; v7 adds `bucket_entries` via `MIGRATION_6_7`; v8 adds `debts` via
    `MIGRATION_7_8`; v9 adds `transactions.debtId`/`debtAppliedRials` and `debts.autoLinkSms`
    via `MIGRATION_8_9`; v10 rebuilds `accounts` with nullable `cardNumber` (card-less accounts)
    via via `MIGRATION_9_10`; v11 adds `accounts.accountType` (`CURRENT` default),
    `overdraftLimitRials` (0 default) and `overdraftRateBps` (2400 default) via
    `MIGRATION_10_11`; v12 adds nullable `transactions.suggestedCategoryId` (derived category
    guess stored from in-memory SMS wording; no SMS text persisted) via `MIGRATION_11_12` and
    `12.json`. For every schema change:
    bump version, write a `Migration`, add/execute a migration check, commit the exported
    schema JSON (`1.json`, `2.json`, …). Never add `fallbackToDestructiveMigration()`.
11. **Bank emblems are original, licence-safe drawings.** `BankSymbols` + `BankLogo` draw every
    bank emblem from simple Canvas geometry (official trademarked bank logos are never bundled);
    unknown bank names fall back to the generic bank-building emblem. Adding a bank to
    `IranianBanks` requires adding a symbol mapping so `BankSymbolsTest` stays green. All icons
    and emblems are local; do not introduce network-loaded images.
12. **SMS sender IDs are required and picked through a GUI.** `SmsSenderSelector` shows selected
    sender IDs as removable chips and opens a Poolaki-style sheet backed by
    `LoadSmsSenderCandidatesUseCase`: with READ_SMS it scans the inbox on a background dispatcher
    (`@CpuDispatcher`), reduces each message in memory to sender ID + bank name + count, and lists
    only bank-like senders with **at least 3 messages** (`BankSmsSenders.MIN_BANK_SENDER_MESSAGES`)
    for ticking — senders seen once or twice are treated as noise and hidden from both this sheet
    and Settings' `DetectedSendersCard`; manual entry remains in the sheet. Raw message bodies are
    never logged, persisted or sent to the UI. Placeholder colours come from `appTextFieldColors()`
    (lighter grey) and every `OutlinedTextField` should pass it.
13. **Only جاری accounts may go negative, and only within their ceiling.** `AccountType` is
    `CURRENT` («جاری»), `SHORT_TERM` («کوتاه‌مدت») or `QARZ_AL_HASANEH` («قرض‌الحسنه»).
    `Account.overdraftLimitRials` is the agreed ceiling. **Profit/interest on overdraft is removed
    from the UI and calculations for now** (`v1.10.0`): `Account.overdraftRateBps` /
    `DEFAULT_OVERDRAFT_RATE_BPS = 2400` remain only as a hidden legacy column for DB/backup
    compatibility (current schema is v12; hidden legacy column) and are not shown, edited or compounded; the simulator is
    simple balance arithmetic. `OverdraftPolicy.violationMessage` is the single rule
    used by `AddTransactionUseCase`, `UpdateTransactionUseCase` and transaction deletion: an
    expense/transfer may take a `CURRENT` account to `balance >= -overdraftLimitRials`; a
    `CURRENT` account with limit 0 and every non-current account must stay >= 0. Income is never
    blocked and always adds to the current balance (negative −7M + 27M salary = 20M, never reset
    to 27M); SMS-ingested rows (`isManual = false`) bypass manual-entry policy as before.
    `SaveAccountUseCase` rejects negative new-account balances, rejects a ceiling below an
    existing debt, rejects negative balances on non-current types and zeroes non-current limits.
    `OverdraftSimulator` is pure (no persistence). The income profile (fixed salary / flexible
    monthly income in Rials) lives only in local preferences (`incomeType`,
    `monthlyIncomeRials`); suggestions are 3× salary or 1× monthly income and are always
    editable. Available credit is `OverdraftPolicy.availableCreditRials(balance, limit)` =
    `(balance + limit).coerceAtLeast(0)` — ceiling 14M with balance −7M leaves 7M «قابل استفاده» on
    the account row, bank card, account edit form and add-transaction sheet. Privacy mode masks
    every amount shown in these cards, fields and the simulator.
14. **Keep source files UTF-8 (no BOM) and never let Windows PowerShell re-encode them.**
    Windows PowerShell 5.1 `Get-Content` defaults to the ANSI code page, so reading a UTF-8 Kotlin
    file without `-Encoding UTF8` (or writing it back) double-encodes every Persian string.
    Use the edit/write tools or Python with `encoding="utf-8"` for source edits. `v1.6.1` is a
    hotfix because `OnboardingScreen.kt` was accidentally rewritten that way in 1.6.0; grep the
    repo for `Ø`/`Ù` mojibake before every release (`scan` all `.kt`/`.md`/`.xml`/`.json` files).
15. **Update check is foreground-only and local-compare; downloading/installing is in-app.**
    `RootViewModel.checkForUpdates()` runs from `MainActivity.onStart()` every time the app opens
    or foregrounds; Settings exposes the same shared `AppUpdateChecker` state and a manual
    «بررسی به‌روزرسانی» button. The single unauthenticated GET to
    `api.github.com/repos/AlirezaARG-space/hesabyar/releases/latest` is reduced by
    `GitHubReleaseParser` to tag/URL/release notes/APK asset URL + optional size/SHA-256 digest;
    `AppVersion.isNewer` compares the tag with `BuildConfig.VERSION_NAME` locally (handles `v`
    prefix and `-debug` suffix). Nothing about the update is persisted; failures keep the app
    usable. When a newer version exists, `UpdateDialog` (after unlock/onboarding) and Settings
    `UpdateCard` show «تازه‌ها» and a «دریافت به‌روزرسانی» action. `UpdateDownloadManager`
    (application scope, one job at a time) streams the APK from the exact GitHub release asset
    into `cache/updates/hesabyar-update.apk`, verifies the optional GitHub SHA-256 digest, exposes
    progress, and supports Cancel/Retry. «نصب به‌روزرسانی» hands the file via `FileProvider` to
    Android's package installer (`REQUEST_INSTALL_PACKAGES`; `ApkInstaller` opens the
    unknown-sources page when needed). The system installer's confirmation is mandatory and
    cannot be bypassed; after replacement `UpdateInstalledReceiver` tries to reopen `MainActivity`.
    The repository is public; release assets must keep the `app-release.apk` name (and
    `app-debug.apk` for debug builds, selected by `BuildConfig.DEBUG`). GitHub release notes are
    written in Persian because `UpdateDialog` shows them directly under «تازه‌ها». No silent
    install, no Play Store/other host and no new third-party dependency.
16. **Settings is a sectionized expandable accordion, and the shell is portrait-only.**
    `SettingsScreen` renders one rounded `Surface` list of `SettingsExpandableRow` items (icon,
    title, short end-aligned summary, chevron) that are **collapsed by default**; tapping a row
    expands it and collapses the previous one (`expandedSection` in `rememberSaveable`). Sections
    in order: امنیت، پیامک‌های بانکی (SMS automation + detected senders)، اعلان‌ها (permission +
    transaction/budget/debt notification switches)، پشتیبان‌گیری و خروجی، شغل و درآمد،
    ظاهر و نمایش (theme + unit)، درباره و به‌روزرسانی (About + update check at the bottom).
    Inner cards accept `embedded = true` and use `SettingsBlock` to drop their outer
    card/header so expanded content has no duplicated title; keep this menu-style hierarchy and
    do not go back to stacked cards. `MainActivity` is `android:screenOrientation="portrait"` in
    the manifest so a phone with auto-rotate on never rotates the UI, recreates the activity or
    re-triggers the app lock; do not switch to sensor orientation without adding a
    config-change-safe lock flow.
17. **Account balance always comes from the latest SMS `مانده` of that account.** Since v1.10.0
    the «ثبت خودکار ماندهٔ بانک» toggle/preference is gone: `IngestParsedSmsUseCase` (and
    `AssignInboxSmsUseCase`) always set the account balance to the reported `balanceRials`
    (including negative balances and zero) and write a resolved `AUTO_APPLIED` reconciliation
    audit row when it differs; duplicates/re-syncs also apply their reported balance.
    `HistoricalSmsSyncUseCase` sorts inbox messages oldest-first so the newest message of each
    account is applied last; live receives arrive in time order. `SmsParser` accepts negative SMS
    balances with a leading or trailing minus (`-7,000,000 ریال`, `70,000,000- ریال`,
    `−۷,۰۰۰,۰۰۰ ریال`) and bare Rial balances; transaction amounts stay positive and are never
    confused with the balance. Manual/ledger transactions remain additive until the next SMS
    balance arrives. Do not reintroduce a pending-balance reconciliation path or auto-apply opt-out
    without asking the user.
18. **All notification controls live in Settings → «اعلان‌ها»; the SMS transaction alert opens
    the detail screen for categorizing.** `PreferencesRepository` has three default-on switches:
    `transactionAlertsEnabled`, `budgetNotificationsEnabled`, `debtNotificationsEnabled`
    (`PreferencesRepositoryImpl` keys, `SettingsViewModel` flows/setters, `NotificationsCard` in
    Settings; old budget/debt reminder permission cards were removed from BudgetsScreen and
    DebtsScreen). `BudgetReminderWorker` + `BudgetThresholdNotifier.evaluate` respect the budget
    switch; `DebtReminderWorker` respects the debt switch. `TransactionAlertNotifier` (channel
    `transaction_alerts`, created in `HesabYarApp`, checked through `AppNotifications`) posts
    title «تراکنش جدید ثبت شد» and text «می‌خوای بنویسی برای چی بوده؟» with a hint, never an
    amount or raw SMS. `SmsReceiver` calls it only for `SmsIngestResult.Inserted` live SMS
    (historical sync, duplicates and queued messages never alert). Tapping uses
    `MainActivity.EXTRA_OPEN_TRANSACTION_ID`; `MainActivity` consumes the extra in
    `onCreate`/`onNewIntent` into a StateFlow and passes it to `AppNavHost(openTransactionId=…)`,
    which navigates to TransactionDetail once after onboarding/unlock. With
    `openCategoryPicker=true` (the notification path) the detail screen auto-opens
    `CategoryPickerSheet` for an uncategorized non-transfer transaction. The picker has search,
    «پیشنهاد» (from `suggestedCategoryId`), «اخیراً استفاده شده» (recent DB categories), all
    categories in a 3-column grid, and inline «دسته‌بندی جدید». `TransactionDetailViewModel`
    calls `CategoryRepository.insert` for a custom category (auto icon from
    `CategoryRules.suggestIconName`) and `setCategory`/`saveCategory` via
    `UpdateTransactionUseCase` preserving all other fields and only accepting a category of the
    transaction's own type. On success the sheet closes and a Snackbar says exactly «ثبت شد»;
    on failure the sheet stays open with `categoryError`. Internal transfers show «انتقال بین
    حساب‌های خودت است و دسته‌بندی نمی‌خواهد.» and never open the picker. Notification permission
    is requested in Settings (POST_NOTIFICATIONS already declared); everything is local.
19. **Category defaults, suggestions and custom categories.** `DefaultCategories.all` keeps the
    original 16 entries in place (so fresh-install ids stay stable) and appends the 13 defaults
    added in 1.13.0; «خرید» stays named «خرید» (not renamed). `SeedDefaultCategoriesUseCase`
    inserts only missing `(name, type)` defaults on start, never duplicates/overwrites existing
    rows and does not consume autoincrement ids for existing ones. `CategoryRules` maps
    in-memory SMS wording (`SmsTextNormalizer`) to a default category name; `IngestParsedSmsUseCase`
    resolves it against categories of the resolved transaction type and stores only the id in
    `transactions.suggestedCategoryId` (never raw SMS text, never auto-applied). Type-mismatched
    and internal-transfer suggestions are null. Picker search is space/ZWNJ/Arabic-letter
    tolerant via `CategoryRules.matchesQuery`.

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

# signed release APK (needs the git-ignored keystore.properties at the repo root)
./gradlew assembleRelease
```

Release signing: `app/build.gradle.kts` reads `keystore.properties` from the repo root
(`storeFile`, `storePassword`, `keyAlias`, `keyPassword`). Keep the `.jks` outside the repository
and never commit the keystore or the properties file. Without the properties file the release
build is unsigned (`app-release-unsigned.apk`); CI only builds the debug APK and runs unit tests.
Moving from the debug package to the release package requires a JSON backup/restore because the
package ids and signatures differ.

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
| 3 | Onboarding, transfers, charts, password-first app lock, privacy mode, JSON/CSV, theme, card and year filters | **DONE** (`v1.0.0`; implementation, unit tests and debug APK verified) |
| 4 | Account budgets, savings goals, 50/30/20 insights | **DONE** (`v1.0.0`, refined in `v1.0.1`; per-month account budgets with end-of-month reminder and 80%/100% usage-threshold alerts, savings goals with quick top-ups, manual 50/30/20 insight and a tap-to-read dashboard donut; optional goal-to-transaction link not included by design) |
| 5 | Debt tracking (bank, personal, continuous) | **DONE** (`v1.1.0`, refined in `v1.2.0`–`v1.5.0`; due-dated or continuous debts, optional account link for bank debts, manual repayments that only lower the debt, expense transactions linked/unlinked to debts from transaction detail, automatic linking of loan/installment SMS expenses to a bank debt's account, due-date reminders, dashboard card, Room v10, backup support; `v1.4.0` adds original bank emblems for all 13 banks, expanded category icons and a full visual refresh; `v1.5.0` adds card-less accounts, mandatory SMS sender IDs, the inbox sender picker and lighter placeholders) |
| 6 | Account types, current-account overdraft, simulator, income profile | **DONE** (`v1.6.0`; جاری/کوتاه‌مدت/قرض‌الحسنه, optional ceiling and editable rate only on جاری, onboarding income step and Settings card, suggested ceiling 3× salary / 1× flexible income, read-only simulator, policy enforcement for manual add/edit/delete, Room v11, backup support; assumptions editable for review; `v1.6.1` hotfix restores the correct Persian onboarding text) |
| 7 | GitHub auto-update check | **DONE** (`v1.7.0`; public repo release feed read on every app open and from Settings «بررسی به‌روزرسانی»; local version compare; update dialog + release page link; no new permissions/dependencies/schema) |
| 8 | بانک رفاه & بانک خاورمیانه | **DONE** (`v1.8.0`; Refah BIN 589463 and Middle East Bank BINs 585947/505809 added to `IranianBanks`, original emblems `REFAH`/`MIDDLE_EAST`, keyword detection, no schema change) |
| 9 | Settings grouping, SMS noise filter, portrait lock | **DONE** (`v1.9.0`; section titles reorder security/SMS/backup to top, update check to bottom; senders with 1–2 messages hidden from picker + detected senders card via `MIN_BANK_SENDER_MESSAGES = 3`; `MainActivity` locked to portrait; no schema change) |
| 10 | جاری overdraft without interest, negative SMS balance, latest-SMS balance, «قابل استفاده» | **DONE** (`v1.10.0`; rate field/simulator interest removed, ceiling kept; SMS parser reads negative `مانده`; balance always applied from newest SMS per account (toggle removed); available credit shown when negative; no schema change) |

| 11 | Sectionized accordion Settings menu | **DONE** (`v1.11.0`; one rounded list of collapsed `SettingsExpandableRow`s - icon/title/summary/chevron - expanding one section at a time to embedded content; About + update check at bottom; no schema/data change) |
| 12 | Notification settings section + new-transaction category alert | **DONE** (`v1.12.0`; all notification controls moved from Budgets/Debts to Settings «اعلان‌ها» with permission enable + 3 switches; live SMS transaction posts «می‌خوای بنویسی برای چی بوده؟» notification; tapping opens TransactionDetail and QuickCategoryCard saves category; no schema change) |
| 13 | Category picker UX, expanded defaults, smart suggestions, custom categories, in-app updater | **DONE** (`v1.13.0`; picker auto-opens from notification, search + suggestion/recent/all grid, immediate save + close + «ثبت شد», 13 new defaults, custom category creation, SMS keyword category suggestions stored as id, Room v12 `suggestedCategoryId`, in-app GitHub APK download/progress/release notes/installer handoff with `REQUEST_INSTALL_PACKAGES`) |

Additional module delivered with Phase 2: **Finance → digital assets** (popular coins,
manual holdings, optional manual Rial value, wallet-connection stub). 0.3.0 adds live
public prices from Nobitex with a Toman/USD switch and a `SharedPreferences` price cache;
this was the app's only network call and sends no personal data (v1.7.0 adds the public GitHub
release check for updates).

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
asset. `v0.6.0` adds first-launch onboarding (with sender IDs, inbox sync and skip), internal
transfers, transaction detail/edit/delete, Jalali analytics, the app lock, privacy mode,
JSON backup/restore and CSV export. `v0.6.1` adds month-end balances on the dashboard and the
sync scan-range diagnostic. `v0.6.2` makes the app password mandatory with optional
fingerprint/pattern shortcuts, adds device-credential password recovery and the oldest-inserted
sync diagnostic. `v0.6.3` adds the all-months transaction view and the ignored-message breakdown.
`v0.6.4` keeps the month arrows fixed so step-by-step navigation reaches every imported month.
`v0.6.5` adds the light/dark/system theme switch, month/year/all transaction scopes, a per-card
filter with card balances, short-bank + last-four labels for same-bank cards, and month-end
balances anchored on each SMS's reported `مانده`. `v0.6.6` moves the privacy eye beside the
balance and adds the dashboard's card picker, which narrows the figures, charts and recent rows
to one card; the duplicated balance card is removed from the transactions tab. `v0.6.7` replaces
the separate fingerprint and pattern switches with one «روش ورود» dropdown and a shared dropdown
component for other multi-choice settings rows. `v0.6.8` adds a parser+router regression test for
the Bank Melli shape where every card shares one sender and the SMS names only the five-digit
`شماره حساب`, verified on the emulator with three Melli cards. `v0.7.0` started Phase 4 with
monthly category budgets; `v0.7.1` replaced that with whole-account budgets after review, and
`v0.7.2` made them per month: every expense on an account counts (including uncategorized SMS
rows), each account has a free-form tag such as «حساب پس‌انداز», and the next month can be planned
from the same screen. A WorkManager job reminds the user in the last three days of a month when
the upcoming month has no budget; the notification never contains amounts. `v0.8.0` adds savings
goals («قلک پس‌انداز»): target/current amounts, an optional Jalali deadline, progress, days left and
a weekly saving hint, with a summary card on the dashboard. `v0.8.1` adds quick top-ups (preset chips
and a free-form amount) that add on top of the collected amount; `v0.8.2` sets the presets to
100,000 and 1,000,000 Toman, shown as 1,000,000 and 10,000,000 in Rial. `v0.8.3` limits manual
transaction dates to today or earlier, in both the picker and the domain validation. `v0.9.0` adds
50/30/20 insights: each expense category stores a Needs/Wants/Savings bucket (schema v6, migration
5→6 backfills the built-in names and adds a «پس‌انداز» category), and the dashboard's analytics
card opens a monthly screen comparing the month's income with the recommended 50/30/20 split,
actual spend per bucket, uncategorized spend separately and an inline category mapping. Transfers
are excluded, zero/negative income yields no recommendations, and amounts respect privacy mode.
`v0.9.1` revises 4.3 after review: categories and transactions no longer feed the split. The screen
still suggests 50/30/20 of the month's income, and each bucket card has a plus button that reveals
an amount field whose hint shows the remaining suggested amount; every addition is a row in the
new `bucket_entries` table (schema v7, migration 6→7), accumulates on top, and is scoped to the
selected Jalali month. The legacy category column stays for schema compatibility but is never read
or written; the «پس‌انداز» category stays as a normal expense category. Bucket entries are included
in the JSON backup. Goal amounts are updated by hand; they are not linked to transactions yet.
`v0.9.2` tightens that flow after a second review: the insight is fixed to the running month (no
arrow into earlier months whose suggestions would be empty), each card lists its recorded amounts so
a wrong row can be deleted, closing the amount field with the X clears it, the dashboard analytics
card turns into a 50/30/20 donut coloured by bucket where a tap reveals the amount and its share of
income, and a savings goal can no longer be saved with a deadline before today.
`v0.9.3` refines the month rule after a follow-up question: the install month (`insight_start_month`,
captured on the app's first launch) is stored, and the insight opens on it but may move forward up
to the running month. A fresh install in دی therefore starts at دی; a device installed in آذر keeps
آذر as its first month. Entries remain scoped to their own month.
`v0.9.4` closes two review gaps: every transaction row shows its time of day (and the detail screen
has a «ساعت» row), and the 50/30/20 plus button now opens a small amount dialog instead of an inline
field, so the numeric keyboard can never hide the digits being typed. The per-entry delete list is
always visible instead of only while the field is open.
`v0.9.5` finishes 4.1's notification work: after an expense dated inside the running Jalali month is
saved or edited, the app checks each active account that has a budget for that month and posts a
local alert when its spending reaches 80% and again when it reaches 100%. The rule is the pure
`BudgetThresholdPlanner`; each account/month/threshold key (`1405-9:3:80`) is remembered in local
preferences so an alert is posted once even across restarts, a single large expense that jumps
straight past 100% posts only the 100% alert, and the notification names the account label and
month but never an amount. Income, transfers and backdated rows never trigger alerts.

`v1.0.0` closes Phase 4: version bump only since `v0.9.5`, no feature or schema change. The
`v1.0.0` release also adds `app-release.apk`: the minified release build (package `ir.hesabyar.app`)
signed with a project-owned RSA 4096 release key via Android's `apksigner` (v2 scheme). The
keystore lives outside the repo (`C:\Users\Alireza\hesabyar-signing\`, with a README there) and is
loaded through a git-ignored `keystore.properties` at the repo root; never commit either file. The
debug-signed `app-debug.apk` (`ir.hesabyar.app.debug`) stays attached for already-installed debug
users. All four phases are shipped; the only intentionally omitted item is linking savings-goal
contributions to transactions (4.2), which stays manual.
`v1.0.1` removes the «نقشه راه» (Roadmap) section from Settings entirely: the «نقشه راه» heading,
the Phase 4 row and the `RoadmapRow` composable are gone, so «درباره حساب‌یار» follows the display
unit card directly. Both APKs (signed release and debug) are attached to the release.
`v1.1.0` adds debt tracking («بدهی‌ها»): money the user owes, with an original amount and the
amount already paid (remaining is always `total - paid`). Each debt is either due-dated (Jalali
date, past dates allowed so older overdue debts can be entered) or continuous (no due date, never
overdue), and bank debts can optionally link to one of the user's accounts (`debts.accountId`,
`ON DELETE SET NULL`). Repayments are recorded by hand through a dialog that adds on top and
rejects overpayment; settled debts show «تسویه شد» and leave the active count. The screen is
reached from a new dashboard «بدهی‌ها» card, which shows remaining, active count, paid progress
and overdue count. Schema v8 adds the `debts` table (migration 7→8 and `8.json`); JSON backup
exports/restores debts. In 1.1.0 debts were manual tracking only and did not change account
balances or create transactions.
`v1.2.0` adds debt due-date reminders and optional linked repayments. A unique daily WorkManager
job (`DebtReminderWorker`, `debt_due_reminders`) evaluates active due-dated debts through the pure
`DebtReminderPlanner`: reminders are posted from three days before the due date through the due
day itself, once per debt and due timestamp (`debt_reminder_notified_keys`, e.g. `4:1797539400000`)
on the «یادآور بدهی» channel. Continuous and settled debts never alert; the notification names the
debt title and Jalali date (today / tomorrow / N days) and never an amount; keys are stored only
when the notification really posted. The debts screen has a reminder permission card (shared
POST_NOTIFICATIONS permission). The payment dialog also has a «ثبت همزمان از حساب» switch (off by
default, to avoid double counting SMS-imported installments): when enabled, the payment is also
created as a manual `EXPENSE` transaction on the selected active account (defaulting to the debt's
linked account) with description «بازپرداخت بدهی — <title>» and no category, so the account
balance decreases. The account is validated before anything is written and the transaction is
deleted again if the debt update fails. Overpayment and unknown/inactive accounts are rejected
before creating anything.
`v1.3.0` replaces that auto-created linked expense with transaction ↔ debt linking. Manual
repayments («ثبت پرداخت») now only lower the debt and never create a transaction or touch a
balance. Any `EXPENSE` transaction (SMS-imported or manual) can be linked to a debt from its
detail screen («وصل به بدهی», «تغییر بدهی», «حذف ارتباط»); linking adds
`min(amountRials, remaining)` to `debts.paidAmountRials` and stores `debtId` +
`debtAppliedRials` on the transaction in one Room transaction (`DebtLinkRepositoryImpl`).
Unlinking, deleting the expense, changing its type away from expense, or editing its amount
releases/re-applies exactly the stored applied amount (capped at the debt total); deleting a debt
clears links on its expenses without deleting them. `DebtSmsMatcher` covers automatic linking:
an ingested `EXPENSE` SMS whose normalized body contains one of `قسط`, `اقساط`, `وام`, `تسهیلات`,
`قرض`, `بدهی` is linked at ingest time when that account has exactly one debt with `autoLinkSms`
enabled and remaining > 0 (zero or several candidates ⇒ no auto-link, manual link instead). The
debt edit dialog shows the «ثبت خودکار پرداخت از پیامک» switch only for a bank debt with a linked
account (default on for new debts; stored false otherwise). Schema v9 (`MIGRATION_8_9`, `9.json`)
adds nullable `transactions.debtId`/`debtAppliedRials` and `debts.autoLinkSms` (existing bank
debts with an account are set to 1); JSON backup round-trips the fields and validates links
against existing debts and positive expense amounts.
`v1.4.0` is a visual and iconography release with no schema or behaviour change. `BankSymbols` maps
the catalogue banks to distinct `BankSymbol` values (Melli arches, Mellat sun, Saman diamonds,
Pasargad column, Keshavarzi sprout, Sepah shield, Tejarat globe, Saderat chevrons, EN Bank hexagon
spark, Parsian crown, BluBank droplet, Shahr skyline, Ayandeh sunrise; `v1.8.0` adds Refah's
sheltering bowl with a seed and Middle East Bank's compass star) and `BankLogo` draws them
with Canvas inside a brand gradient tile; unknown bank names get a generic bank-building emblem
and light brands automatically use a dark glyph. `BankCard` gained a gold chip, contactless waves,
an embossed watermark and English bank name. `CategoryIcons` now maps 45+ icon names to icons and
accents with a `CategoryBadge`; `IconTile`, `AppTopBar`, `SectionHeader` and `EmptyState` share
the tinted rounded style. Theme colours were refreshed for light/dark (explicit surface-container
tones, `surface` is white in light mode), bottom navigation uses filled selected icons,
`BudgetProgressBar` is animated, the dashboard has avatar/month pill/frosted figures/quick-action
tiles, Accounts and Transactions have gradient summary cards, Settings has a privacy hero card
with colour-coded tiles, and the launcher icon has a `<monochrome>` layer.
`v1.5.0` supports card-less bank accounts and makes SMS sender selection GUI-first. Schema v10
(`MIGRATION_9_10`, `10.json`) rebuilds `accounts` so `cardNumber` is nullable (unique index allows
many NULLs); `Account.cardNumber` is `""` in the domain and `CardFormatter`/`maskedCardOrAccount()`
show the five-digit account suffix (`حساب ۵۴۳۲۱`) instead of an empty mask. `BankPickerField` +
`BankPickerDialog` let the user choose any of the catalogue banks (15 since v1.8.0) from their emblems when there is no
card BIN to detect the bank from; the account form and onboarding both accept a card-less account
with a chosen bank and show «حساب بانکی بدون کارت» on the preview card. `SaveAccountUseCase`
requires a catalogue bank for card-less rows and at least one SMS sender ID for every account.
`SmsSenderSelector` (used on both forms) shows removable sender chips, an «الزامی» badge and the
«انتخاب شناسه از پیامک‌های گوشی» button. Its sheet requests READ_SMS/RECEIVE_SMS when needed,
scans the inbox via `LoadSmsSenderCandidatesUseCase` on `@CpuDispatcher`, groups by
`SmsSenderIds.identity`, and lists only bank-like senders (Melli/Mellat/etc. with emblem and
message count) with checkboxes plus a manual-entry row. `TransactionDao` joins fall back to the
account suffix for card-less rows, JSON backup reads/writes nullable `cardNumber` (missing field
= card-less, old files still load), and `appTextFieldColors()` gives every `OutlinedTextField`
a lighter grey placeholder. Tests grew to 395 (sender-candidate loader, card-less accounts,
mandatory sender, `SmsSenderIds` identity, backup legacy/cardless coverage).
`v1.6.0` introduces account kinds, overdraft and income-aware suggestions. Schema v11
(`MIGRATION_10_11`, `11.json`) adds `accounts.accountType` (`CURRENT` by default so existing
accounts stay current accounts without overdraft), `overdraftLimitRials` (0) and
`overdraftRateBps` (2400 = 24%). Onboarding gained an **INCOME** step between name and security
(fixed-salary employee or flexible freelancer + required monthly amount; persisted to preferences
only) and Settings has an editable «شغل و درآمد ماهانه» card/dialog for existing installs. The
account form and first-account onboarding step show `AccountTypeSelector` (جاری / کوتاه‌مدت /
قرض‌الحسنه) and, for جاری only, `OverdraftFields` with a suggested ceiling (3× fixed salary, 1×
flexible monthly income), editable annual rate (default 24%) and «شبیه‌ساز اضافه برداشت و سود»
sheet (`OverdraftSimulator`: daily spread of spending until the next income, lowest balance,
maximum overdraft, approximate interest, days in overdraft, whether income clears the debt, and
whether the ceiling is exceeded; nothing is persisted or applied). Accounts list/card rows show
the type badge, ceiling and negative «بدهی اضافه برداشت» state. JSON backup carries the new
fields with documented defaults; legacy backups missing them restore `CURRENT`/0/2400 (Gson does
not apply Kotlin defaults, so `BackupJson` fills missing keys). Tests reached 440 (policy,
simulator, add/edit/delete enforcement, mandatory fields, suggestions, preferences, backup
round-trip/legacy). The 24% rate and multiplier heuristics are editable assumptions for review,
not a claim about any specific bank's contract. `v1.6.1` is a hotfix with no behaviour or schema
change: the 1.6.0 build accidentally contained double-encoded (mojibake) Persian strings in
`OnboardingScreen.kt` only; 1.6.1 restores the correct UTF-8 text and bumps versionCode to 43.
`v1.7.0` adds the GitHub auto-update check. The repository became public at the user's request;
`GitHubReleaseParser` + `AppVersion` + `AppUpdateChecker` (shared singleton state) power both
`RootViewModel.checkForUpdates()` (called from `MainActivity.onStart()`, so every app open or
foreground triggers one check) and Settings → `UpdateCard` → «بررسی به‌روزرسانی». A newer release
shows a dismissible «به‌روزرسانی موجود است» dialog in `MainActivity` (only after onboarding and
unlock) and a download button in Settings; both open the GitHub release page via `ACTION_VIEW`.
No schema change (still v11), no new permissions or dependencies (`HttpURLConnection` + existing
Gson), and no data is persisted or sent besides the plain public-release GET. Tests reached 455
(`AppVersionTest`, `GitHubReleaseParserTest`, `AppUpdateCheckerTest`). Privacy copy in Settings
and docs now names both public endpoints (Nobitex prices + GitHub release check).
`v1.8.0` adds two more banks to `IranianBanks`: **بانک رفاه** (`nameFa="بانک رفاه"`,
`shortNameFa="رفاه"`, `nameEn="Bank Refah"`, colour `#0D47A1`, BIN `589463`) and
**بانک خاورمیانه** (`shortNameFa="خاورمیانه"`, `nameEn="Middle East Bank"`, colour `#006064`,
BINs `585947` and `505809`). `BankSymbol` gained `REFAH` (sheltering bowl + seed) and
`MIDDLE_EAST` (compass star), mapped by catalogue name and keyword fallbacks (`رفاه`/`refah`,
`خاورمیانه`/`khavar`/`middle east`); monogram for خاورمیانه is `خاور`. `SmsParser.detectBank`
matches both by text because `بانک رفاه` is a prefix of `بانک رفاه کارگران`; BIN detection
handles card numbers first. No schema change (still v11), no new permissions/dependencies, no
new sender-ID guesses. Tests reached 456 (new BIN and keyword cases + unique-emblem check
covers all 15). Emulator verified both banks in the picker, card preview and BIN auto-detection
(589463 → بانک رفاه, 585947 → بانک خاورمیانه).
`v1.9.0` reorganises Settings into three labelled groups — «امنیت و داده‌های مهم» (security, SMS
automation, detected senders, backup), «شخصی‌سازی و نمایش» (income profile, theme, unit) and
«درباره و به‌روزرسانی» (About then the update check at the very bottom) — via
`SettingsSectionTitle`. SMS noise filtering: `BankSmsSenders.MIN_BANK_SENDER_MESSAGES = 3` /
`hasEnoughBankMessages()` is used by `LoadSmsSenderCandidatesUseCase` (picker sheet) and by
`DetectedSendersCard` in Settings, so senders seen only once or twice never appear in any
sender-selection UI; manual entry still covers them, and picker copy states the 3-message rule.
`MainActivity` is portrait-locked in `AndroidManifest.xml` (`android:screenOrientation="portrait"`)
so auto-rotate never rotates/recreates the screen and never re-locks the app. No schema change
(still v11), no new permissions/dependencies/network. Tests updated for 3-message fixtures plus a
new 1–2-message exclusion case (`LoadSmsSenderCandidatesUseCaseTest`), total 457. Emulator verified
the new Settings order, hidden 1–2 message senders and portrait-only activity.
`v1.10.0` reworks جاری overdraft and SMS-derived balances. Profit/interest is removed from the
account form, onboarding, simulator and `OverdraftPolicy` for now: `OverdraftFields` has only the
ceiling (+ suggestion + negative-balance «قابل استفاده» preview), `OverdraftSimulator` is pure
balance arithmetic, and the hidden `overdraftRateBps` column/backup field stays at default 2400
for compatibility (no schema change). `SmsParser` parses negative `مانده` (leading `-`/`−`/`–`/`—`,
trailing minus, Persian digits, Toman/Rial, bare Rial) and zero balances. `IngestParsedSmsUseCase`
and `AssignInboxSmsUseCase` always apply the reported `مانده` (even negative) with a resolved
`AUTO_APPLIED` audit row; `HistoricalSmsSyncUseCase` sorts messages oldest-first so the last SMS of
each account wins; the auto-apply preference and Settings switch are removed. Available credit
`OverdraftPolicy.availableCreditRials(balance, limit)` is displayed as «قابل استفاده» on negative
جاری rows, bank cards, the edit form's overdraft panel, and the add-transaction sheet (ceiling 14M,
balance −7M → قابل استفاده 7M; −7M + 27M salary = 20M). Tests reached 458 (negative-balance parser
cases, always-applied/negative balance ingest/historical sync, simulator balance cases, available
credit). Emulator verified the negative account UI, edit form, simulator without سود, Settings
copy, and restored baseline data.
`v1.11.0` redesigns Settings as a sectionized accordion matching the user's reference image:
one rounded bordered list whose `SettingsExpandableRow`s show an icon, bold title, short
end-aligned summary and chevron (down/left) while collapsed; tapping expands that section and
collapses the others. Sections: امنیت (security+privacy), پیامک‌های بانکی (SMS automation +
detected senders), پشتیبان‌گیری و خروجی, شغل و درآمد, ظاهر و نمایش (theme + unit), درباره و
به‌روزرسانی (About + update check at the bottom). Existing cards gained `embedded = true` and
render through `SettingsBlock` without their outer Surface/header to avoid duplicate titles;
`SettingsSectionTitle` and the stacked-card layout were removed. No schema, data, permission or
network change. Tests unchanged at 458. Emulator verified collapsed accordion, expanding امنیت,
ظاهر و نمایش, درباره و به‌روزرسانی and پیامک‌های بانکی, single-section behavior, and the update
check inside the last section.
`v1.12.0` centralises notifications in Settings → «اعلان‌ها» (permission helper
`AppNotifications`, three toggles `transactionAlertsEnabled` / `budgetNotificationsEnabled` /
`debtNotificationsEnabled`; old `BudgetReminderCard` in BudgetsScreen and `DebtReminderCard` in
DebtsScreen removed). New `TransactionAlertNotifier` + `SmsReceiver` hook posts
«می‌خوای بنویسی برای چی بوده؟» for live inserted SMS transactions; `MainActivity`/`AppNavHost`
consume the notification extra and open `TransactionDetailScreen`, which gained
`QuickCategoryCard` backed by `TransactionDetailViewModel.setCategory` (immediate save through
`UpdateTransactionUseCase`). No schema/data change. Tests reached 463 (3 new detail quick-category
tests + 2 alert content/channel tests). Emulator verified the Settings notification section and
its persisted toggle, deep-link open with a transaction id, the quick category prompt and an
immediate category save (restored afterwards).
`v1.13.0` upgrades that flow end-to-end. `CategoryPickerSheet` (auto-opened from the notification
via `openCategoryPicker=true`) offers search, «پیشنهاد», «اخیراً استفاده شده», a 3-column grid and
inline custom-category creation; selecting saves immediately, closes the sheet and shows the
«ثبت شد» Snackbar, while a failure keeps the sheet open with an error. `DefaultCategories` keeps
«خرید» and appends 13 defaults (خرید اینترنتی، کارت به کارت ×2، شارژ و اینترنت، قسط و وام، بیمه،
اجاره و شارژ ساختمان، پوشاک، حیوانات خانگی، خیریه، یارانه، بازگشت وجه، پروژه و فریلنسری);
`SeedDefaultCategoriesUseCase` inserts only missing names. `CategoryRules` + ingest set the new
`suggestedCategoryId` (Room v12, `MIGRATION_11_12`, `12.json`) from SMS wording in memory without
persisting text. Internal transfers show an explanatory note instead of the picker. The updater is
now in-app: `UpdateDialog` shows «تازه‌ها» + progress + Cancel/Retry, `GitHubApkDownloadSource`
downloads only the exact GitHub release asset with safe redirects/digest check,
`UpdateDownloadManager` owns shared state and `ApkInstaller` hands the APK to Android's package
installer (`FileProvider`, `REQUEST_INSTALL_PACKAGES`); `UpdateInstalledReceiver` attempts to
reopen the app after replacement. No new third-party dependencies; new permission is the single
explicitly requested install-packages permission.

Detailed task lists and acceptance criteria: **`docs/PHASES.md`**.

### Phase 1 — completed surface

- Gradle/version catalog, Hilt, Room v1 with all four entities, DAOs, converters, FKs and indices.
- Repositories + mappers; atomic balance updates; 6-account limit.
- BIN catalogue for 15 Iranian banks with longest-prefix matching.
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
  Persian words preview, Jalali date, note), day-grouped list with filters and totals. The date
  picker allows today or any earlier day — future days are disabled and the next-month arrow stops
  at the current month, with the same rule enforced in the domain layer.
- Seeded default Persian categories.
- Settings screen with privacy statement and display-unit choice.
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

### Phase 3 — implemented surface (pending device verification and review)

- **First-launch onboarding:** name → optional app lock (device biometric/credential) →
  first account (card, suffix, optional sender IDs + inbox sync) or «فعلاً رد کن» →
  «همه چیز آماده است» → dashboard. Existing installs skip account creation.
- **Internal transfers:** third transaction type with source/destination, same-account and
  insufficient-balance checks, one `INTERNAL_TRANSFER` row, balances moved through
  `BalanceDeltas` inside the repository transaction; excluded from income/expense analytics.
- **Transaction detail/edit/delete:** edit reverses the old balance delta before applying the
  new one, atomically; delete reverses and removes the row.
- **Analytics:** Compose Canvas category donut, six-month income/expense bars, Jalali month
  switcher, category legend on dashboard and transactions. Past months show the end-of-month
  total balance (later income/expense is reversed, cards created later are excluded).
- **Security:** `BiometricPrompt` (weak biometric or device PIN/pattern/password), launch lock,
  re-lock after 30 s in the background, re-auth before disabling, `FLAG_SECURE` only while the
  lock is on.
- **Privacy mode:** app-wide `LocalPrivacyMode` masks balances on dashboard, cards, accounts,
  transactions, SMS review and chart centre; persisted locally; forms remain editable.
- **Backup/restore:** checksummed, versioned JSON of accounts, categories, transactions and
  savings goals; SAF only; replace-only restore in one Room transaction with FK filtering.
- **CSV export:** UTF-8 BOM, Jalali + ISO dates, Rial + Toman columns, Persian labels,
  RFC-style escaping and formula-injection guard.

### Known limitations (intentional)

- Bank **official logos** are not bundled (trademarked). Cards use original brand-colour
  monogram emblems; swap them for official assets only if the human supplies licensed files.
- Balance stays editable in the account form for initial/reconciliation use; every SMS-applied
  balance is auditable as a resolved `AUTO_APPLIED` reconciliation row. Since v1.10.0 applying the
  latest SMS `مانده` is mandatory (no toggle) and profit/interest on overdraft is not modelled.
- Crypto prices come only from the public Nobitex stats endpoint; holdings and wallet
  balances are manual. "Connect wallet" remains a UI stub until an API is approved.
- The update check only compares the installed version with the latest public GitHub release
  and opens the release page in the browser; it does not download or silently install APKs, and
  it is subject to GitHub's unauthenticated API rate limit (a failure leaves the app usable and
  shows a retry message in Settings).
- Historical SMS import parses every message locally but ingests only messages whose sender
  ID is registered on an account; unrelated personal messages are ignored and never stored.
- The «می‌خوای بنویسی برای چی بوده؟» alert is posted only for newly recorded live bank-SMS
  transactions (not historical imports, duplicates, queued messages or manual entries) and only
  when notifications are allowed; notification text never includes amounts or SMS bodies.

---

## 8. What to do next (post-1.0)

`v1.1.0` adds debt tracking on top of Phases 1–4; `v1.2.0` adds debt due-date reminders and the
optional linked repayment transaction; `v1.3.0` removes the auto-created expense and links
existing expense transactions to debts (manually from transaction detail, automatically from
loan/installment SMS for a single auto-link bank debt); `v1.4.0` refreshes the visuals with
original bank emblems for every supported bank, expanded category icons and updated light/dark
themes (no schema change); `v1.5.0` adds card-less accounts (schema v10), makes SMS sender IDs
mandatory and replaces the free-text sender field with the inbox-backed sender picker
(plus lighter placeholder text); `v1.6.0` adds account kinds (schema v11), جاری-only overdraft
with ceiling/rate, the onboarding/Settings income profile, ceiling suggestions and a read-only
simulator; `v1.6.1` hotfixes the double-encoded Persian onboarding text of 1.6.0; `v1.7.0` adds
the GitHub auto-update check on every app open and from Settings; `v1.8.0` adds بانک رفاه and
بانک خاورمیانه (BIN detection + emblems); `v1.9.0` groups Settings, hides 1–2 message SMS senders
and locks the app to portrait; `v1.10.0` removes overdraft profit/interest for now, accepts
negative SMS `مانده` values, always syncs each account balance from its latest SMS balance, and
shows «قابل استفاده» remaining credit on negative جاری accounts; `v1.11.0` turns Settings into an
expandable accordion menu; `v1.12.0` moves all notification controls into Settings → «اعلان‌ها»
and adds the «می‌خوای بنویسی برای چی بوده؟» new-transaction alert that opens the transaction
detail with quick category selection; `v1.13.0` adds the searchable category picker with immediate
save/«ثبت شد», 13 new defaults, custom categories and SMS-derived suggestions (schema v12), plus
the in-app GitHub update download/progress/installer flow. The Phase 4
verification list below remains the manual
acceptance checklist for a device pass. The remaining open item — linking savings-goal
contributions to transactions — stays manual unless a human asks for it.

Per-account, per-month budgets and the end-of-month reminder shipped in `v0.7.2`; savings goals
in `v0.8.0`. Verify on a device/emulator:

1. The budget screen lists every active account with its own tag placeholder
   («مثلاً حساب پس‌انداز») and the selected month's total spend.
2. «ماه بعد» is selectable, saves an independent ceiling, and never changes the running month;
   clearing a next-month limit keeps this month's limit.
3. Setting a limit and a tag updates the account row, the summary and the dashboard card;
   the tag can be saved without a limit.
4. An uncategorized SMS expense counts: spending is summed by account, not by category.
5. Income and internal transfers never consume a budget; a selected card scopes the dashboard
   card to that account only.
6. Migration from 0.7.1 (schema v4) keeps accounts, transactions, balances and the old budget
   (seeded into the current month) intact.
7. In the last three days of a month with no next-month budget, the reminder notification is
   posted once (grant POST_NOTIFICATIONS first); planning the next month suppresses it.
8. A savings goal shows saved/target, remaining, percent and — with a future deadline — days left
   and a weekly hint; 100,000 / 1,000,000 Toman preset chips (1,000,000 / 10,000,000 in Rial) or a
   free-form amount add on top of the collected amount; editing and deleting update the screen and
   the dashboard card, and privacy mode masks the amounts.
9. 50/30/20 opens from the dashboard analytics card: income drives the 50/30/20 recommendations,
   the plus button on each bucket opens an amount dialog (kept above the keyboard) whose hint shows
   the remaining suggested amount, additions accumulate for that Jalali month only, and zero/negative
   income shows the explanatory state instead of percentages. Categories and expenses do not affect
   the split. The screen opens on the stored install month and steps forward to the running month.

10. Each active account with a budget for the running month posts an 80% alert when its current
    month expenses reach 80% of the limit and a 100% alert when they reach the limit; each alert is
    posted once per account and month, a jump straight past 100% posts only the 100% alert, and
    income, transfers, backdated rows and accounts without a budget never alert. The notification
    contains the account label and month, never an amount.

The 50/30/20 insight (4.3) is shipped with manual per-month amounts, per-entry deletion, navigation
bounded by the stored install month and a tap-to-read dashboard donut. Keep the privacy invariants
on every future change: no raw SMS logging, every balance change is auditable (resolved
`AUTO_APPLIED` audit rows, not silent), and parser tests must stay green. Tag a release only
after human review.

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
