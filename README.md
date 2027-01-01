# HesabYar · حساب‌یار

**English** | [فارسی](README.fa.md)

HesabYar is a personal finance app for Iranian users that keeps your money data private on your
own phone. It is Persian, RTL and Jalali by design, stores amounts in Rials (shows Toman), and
works offline — no sign-up, no cloud sync, no ads or tracking.

> **Official fork of:** [`AlirezaARG-space/hesabyar`](https://github.com/AlirezaARG-space/hesabyar) (full history and MIT license preserved)
>
> **Fork version:** `v1.12.9` (based on upstream `v1.12.0` · upstream update checker disabled)
>
> **Fork APK download:** [`app-release.apk`](https://github.com/QuantumEchoSystem/hesabyar-fork/raw/apk-test/app-release.apk) (R8 release build, ~74.4 MiB)

**Upstream release history:** [v1.12.0](https://github.com/AlirezaARG-space/hesabyar/releases/tag/v1.12.0) ·
[Release history](RELEASES.md)

## What's new in this fork

- **Offline Persian OCR (`Khatkhan + Ketab v10` on ONNX Runtime):** replaces Tesseract with a fast, on-device neural OCR pipeline tailored for printed Persian text and Iranian bank receipts.
- **Precision-first receipt & SMS parser (`ReceiptOcrParser`):** line-by-line extractor tuned against 87 real Iranian bank SMS/text-receipt formats, supporting tracking/reference codes up to 40 digits, rejecting card/IBAN noise, and keeping the description field clear for quick entry.
- **Offline Persian speech-to-text (`Telegram TinyASR`, Rust/JNI):** fully on-device CPU-SIMD voice input for non-numeric text fields, featuring a walkie-talkie **hold-to-talk** button with a floating preview bar (cancel / approve) above the active field.
- **Scheduled auto-backup & granular manual backup/restore:**
  - Optional automatic backup every 4 days (replaces the previous backup within the same month and rotates monthly) saved to `Downloads/HesabYar` with full date/time filenames.
  - Separate manual actions for **data**, **receipt photos**, **data + photos**, and **CSV** export.
- **Private receipt storage & smart document scanner:** receipts are stored in the app's private directory so they don't clutter your gallery (with optional export to gallery). Includes **ML Kit Document Scanner** plus camera and gallery fallbacks.
- **Unified transaction form & clean category model:** add and edit flows share consistent behavior and validation. Category icons/logos are decoupled from transactions — categories are used strictly for reporting and filtering, while type indicators clearly distinguish expense, income, and transfer.
- **Cash / cashbox accounts (`AccountType.CASH`) & payment methods (`payment_methods`):** built-in defaults (**نقد**, **کارت‌به‌کارت**, **کارتخوان**, **انتقال بانکی**), inline custom creation, SMS auto-detection, chip filtering, and backup/CSV support.
- **UI & theme polish:** refined **OLED** and **High Contrast** surfaces/borders, smooth pull-out **Advanced Filter** drawer in Transactions, updated date badges, and enhanced in-app debug diagnostics (`AppLogStore` + startup log showing OCR/ASR status and build metadata).
- **Upstream update checker removed:** this fork build does not poll `AlirezaARG-space/hesabyar` on GitHub for updates.

## Download and install

1. Choose the APK that matches your device architecture:

| Architecture | Target devices | Size | Download |
|---|---|---:|---|
| **`arm64-v8a`** (recommended) | Most Android phones (2018+) | 74.40 MiB | [`app-arm64-v8a-release.apk`](https://github.com/QuantumEchoSystem/hesabyar-fork/raw/apk-test/app-arm64-v8a-release.apk) |
| **`armeabi-v7a`** | Older 32-bit Android phones | 74.21 MiB | [`app-armeabi-v7a-release.apk`](https://github.com/QuantumEchoSystem/hesabyar-fork/raw/apk-test/app-armeabi-v7a-release.apk) |
| **`x86_64`** | Desktop Android emulators | 75.72 MiB | [`app-x86_64-release.apk`](https://github.com/QuantumEchoSystem/hesabyar-fork/raw/apk-test/app-x86_64-release.apk) |

   *(For the original upstream release, see [`AlirezaARG-space/hesabyar` releases](https://github.com/AlirezaARG-space/hesabyar/releases/latest). The default [`app-release.apk`](https://github.com/QuantumEchoSystem/hesabyar-fork/raw/apk-test/app-release.apk) points to `arm64-v8a`.)*

2. Open the downloaded file on your phone and allow installs from your browser or file manager if Android asks.
   If Google Play Protect warns on a sideloaded test build (signed with a debug key), tap **More details → Install anyway**, or install via ADB:

   ```bash
   adb install -r app-arm64-v8a-release.apk
   ```

Requires **Android 8.0 (API 26)** or newer (`arm64-v8a`, `armeabi-v7a`, or `x86_64`). Your data stays on your device, so uninstalling the app removes it — export a backup first if you want to keep it.

## APK size breakdown (`v1.12.9` R8 release)

Most of the APK size comes from bundled offline AI models (~94%), while the Kotlin/Compose code itself is small:

| Component | Compressed in APK | Share |
|---|---:|---:|
| TinyASR Persian model (`assets/tinyasr/fa.tzf`) | 34.12 MiB | 45.9% |
| Ketab OCR recognizer (`assets/ketab/v10.onnx`) | 19.99 MiB | 26.9% |
| Khatkhan OCR detector (`assets/khatkhan/det.onnx`) | 7.21 MiB | 9.7% |
| ONNX Runtime native (`libonnxruntime.so`) | 5.99 MiB | 8.1% |
| App & library bytecode (`classes.dex`, R8) | 2.41 MiB | 3.2% |
| TinyASR VAD (`assets/tinyasr/silero_vad.onnx`) | 1.85 MiB | 2.5% |
| Resources, fonts, JNI bridges & metadata | ~2.7 MiB | 3.7% |

## Core features

- **Bank accounts & cashboxes:** manage bank accounts across 15 Iranian banks (with card-number bank detection and emblems) plus cashbox accounts. Supports جاری (with overdraft limit), کوتاه‌مدت, and قرض‌الحسنه.
- **Bank SMS import:** reads bank transaction SMS locally on the phone and keeps account balances in sync with the latest «مانده».
- **Budgets, goals & debts:** monthly budgets with 80%/100% local reminders, savings goals («قلک پس‌انداز»), and loan/debt installment tracking linked to transactions.
- **Notifications:** centralized under **Settings → اعلان‌ها**, including post-SMS category prompts, budget reminders, and debt reminders.
- **Insights & digital assets:** manual 50/30/20 breakdown, monthly charts, and digital asset tracking with optional live prices from Nobitex.
- **Privacy & security:** app lock (password + optional biometric/pattern), privacy mode to hide amounts, and portrait lock.

## Privacy

- Financial data, SMS content, receipt images, OCR, and voice recognition stay **100% on your device**.
- Raw SMS text is never saved or displayed in the app.
- The only external network call in this fork is **optional** live coin pricing from Nobitex. The GitHub update checker is disabled.
- No analytics, ads, crash reporting, or cloud sync. Data leaves the phone only when you export it yourself.

## License

MIT License — see [LICENSE](LICENSE). You are free to use, modify and share the code with attribution.

## For developers

Built with Kotlin `2.0.21`, Jetpack Compose (Material 3), Room `2.6.1`, Hilt `2.53.1`, ONNX Runtime, and a Rust/C JNI bridge for TinyASR. Requires JDK 17, Android SDK 35, and NDK 27 (if rebuilding native `libtinyasr_jni.so`).

```bash
./gradlew testDebugUnitTest                               # unit tests
./gradlew assembleDebug                                   # debug APK
./gradlew assembleRelease -PsignReleaseWithDebug=true     # R8 release APK (test-signed)
```

More details: [AGENT.md](AGENT.md) · [docs/PHASES.md](docs/PHASES.md) · [release notes index](RELEASES.md).
