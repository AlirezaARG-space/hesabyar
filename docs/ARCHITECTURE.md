# Hesabyar Architecture

Concise architecture guide and non-negotiable invariants for human contributors and AI agents working on `ir.hesabyar.app`.

## 1. Directory Map

All Kotlin source lives under `app/src/main/java/ir/hesabyar/app/`:

```text
app/src/main/java/ir/hesabyar/app/
├── data/
│   ├── backup/          # JSON backup serialization & restore (incl. BackupCategory)
│   ├── debug/           # Debug-only helpers
│   ├── local/
│   │   ├── dao/         # Room DAOs
│   │   └── entity/      # Room entities
│   ├── mapper/          # Entity <-> Domain mappers (e.g. Mappers.kt)
│   ├── notification/    # Local notification scheduling/dispatch
│   ├── receipt/         # Two-stage receipt image storage (ReceiptStorage)
│   ├── remote/          # Remote data sources
│   ├── repository/      # Repository implementations
│   ├── sms/             # Bank SMS receiver/ingestion pipeline
│   └── update/          # In-app update data layer
├── di/                  # Hilt dependency injection modules
├── domain/
│   ├── analytics/       # Financial analytics helpers
│   ├── backup/          # Backup contracts/models
│   ├── bank/            # Bank identification & formatting rules
│   ├── credit/          # Credit logic
│   ├── crypto/          # Cryptographic utilities
│   ├── debt/            # Debt/installment domain logic
│   ├── error/           # Domain error types
│   ├── export/          # Data export logic
│   ├── ledger/          # Ledger calculation rules
│   ├── model/           # Pure Kotlin domain models
│   ├── ocr/             # Offline OCR parsing (ReceiptOcrParser, AmountUnit)
│   ├── reminder/        # Reminder logic
│   ├── repository/      # Repository interfaces
│   ├── security/        # App lock / security contracts
│   ├── sms/             # SMS parsing rules
│   ├── sync/            # Sync contracts
│   ├── update/          # Update contracts
│   └── usecase/         # Application use cases
├── presentation/
│   ├── accounts/        # Accounts & cards screens
│   ├── budgets/         # Budgets screens
│   ├── components/      # Shared Compose UI components
│   ├── dashboard/       # Home dashboard
│   ├── debts/           # Debts & installments screens
│   ├── finance/         # Shared finance UI
│   ├── insights/        # Charts & insights
│   ├── navigation/      # Compose navigation graph
│   ├── onboarding/      # First-run onboarding
│   ├── savings/         # Savings goals screens
│   ├── security/        # PIN / biometric lock UI
│   ├── settings/        # Settings & appearance screens
│   ├── sms/             # SMS inbox / import review UI
│   ├── theme/           # Material 3 theming, palettes, OLED, typography
│   └── transactions/    # Transaction list, detail, add/edit & receipt scan
└── util/                # Shared utilities (digit normalization, formatting, etc.)
```

## 2. Key Invariants

### Money & Digit Normalization
- All monetary values are stored in the database as `Long` **Rials** (never `Double`/`Float`).
- Digit-bearing identifiers persisted in the DB — `trackingCode`, card/account numbers, IBANs, and SMS sender addresses — must be normalized to ASCII Latin digits (`0-9`).

### Room Database & Migrations
- Current schema: `version = 16` with explicit migrations `MIGRATION_1_2` through `MIGRATION_15_16`.
- `exportSchema = true` must remain enabled and exported schema JSON files must be kept in sync.
- **Never** use `fallbackToDestructiveMigration()`.

### Soft-Delete on Categories
- Categories use soft-delete via `isArchived` rather than hard deletion so historical transactions remain intact.
- `isArchived` must be preserved across `Mappers.kt` and JSON backup/restore (`BackupCategory`).

### Two-Stage Receipt Storage
- Receipt images follow a strict two-stage lifecycle via `ReceiptStorage`:
  1. `ReceiptStorage.stageToCache` — decode and re-encode as a clean JPEG, stripping EXIF/GPS/XMP metadata.
  2. `ReceiptStorage.commitToPictures` — promote the staged file only after the transaction is saved.
  3. `ReceiptStorage.deleteStaged` — clean up staged cache files on cancel or error.

### Offline OCR Pipeline
- On-device receipt recognition uses `KetabOcrEngine` with the bundled ONNX model (`v10.onnx`).
- Raw OCR output is parsed by `ReceiptOcrParser`, which applies Unicode `NFKC` normalization and converts amounts via `AmountUnit` (Rial/Toman) into `Long` Rials.

### Theme & Appearance Preferences
- User appearance preferences are stored in `SharedPreferences`:
  - `AppThemeMode` (including pure-black `OLED` with `surfaceTint = Transparent` and `HIGH_CONTRAST`)
  - `AppThemePalette`
  - `AppIconStyle`
  - `AppFontScale`
  - `AppFontFamily` (including `Vazirmatn` and `Estedad`)

### Build & Repository Conventions
- `app/build.gradle.kts` configures an `arm64-v8a` ABI filter for native libraries (e.g. ONNX Runtime).
- Save all source and documentation files as **UTF-8 without BOM**.
- Write git commit messages in **Persian**.
