# HesabYar · حساب‌یار

**English** | [فارسی](README.fa.md)

HesabYar is a personal finance app for Iranian users that keeps your money data private on your
own phone. It is Persian, RTL and Jalali by design, stores amounts in Rials (shows Toman), and
works offline — no sign-up, no cloud sync, no ads or tracking.

**Latest release:** [v1.13.0](https://github.com/AlirezaARG-space/hesabyar/releases/tag/v1.13.0) ·
[Download APK](https://github.com/AlirezaARG-space/hesabyar/releases/latest) ·
[Release history](RELEASES.md)

## Download and install

1. Open the [latest release](https://github.com/AlirezaARG-space/hesabyar/releases/latest) and
   download **`app-release.apk`** (recommended), or use the in-app updater described below.
2. Open the downloaded file on your phone and allow installs from your browser/file manager if
   Android asks. If the "Install anyway" button is missing, temporarily turn off Play Protect
   scanning or install from a computer with `adb install -r app-release.apk`.
3. `app-debug.apk` is only for phones that already have the debug version installed.

The app needs Android 8.0 or newer. Updates are checked automatically when you open the app, and
you can also tap «بررسی به‌روزرسانی» in Settings. When a newer version is available, the in-app
update window shows what's new, downloads the matching APK (`app-release.apk`; `app-debug.apk`
on debug builds) from the GitHub release with a progress bar (Cancel is available), and then
hands it to Android's installer; Android's own
confirmation screen still appears. The app reopens after the update. Your data stays on your
phone, so uninstalling the app removes it — use the built-in backup first if you want to keep it.

## What you can do

- **Bank accounts:** add up to 6 accounts from 15 Iranian banks (including بانک رفاه and بانک
  خاورمیانه), with or without a card number. The app detects the bank from the card number and
  shows original bank emblems.
- **Account types:** choose جاری، کوتاه‌مدت or قرض‌الحسنه. Only a جاری account can go negative, up
  to the **سقف اضافه برداشت** you set. When it is negative, the app shows how much credit is still
  usable («قابل استفاده»).
- **Bank SMS:** bank transaction messages are read on the phone and added automatically. The
  account balance always follows the latest «مانده» in that account's SMS — even when it is
  negative. Personal and one-off senders with fewer than 3 messages are not offered in the sender
  picker.
- **Budgets and goals:** set a monthly budget for each account, get local reminders at 80% and
  100%, and save toward goals in «قلک پس‌انداز».
- **Notifications:** all notification controls are together in **Settings → اعلان‌ها**. After a
  new bank SMS is recorded, a notification asks «می‌خوای بنویسی برای چی بوده؟» — tap it to open
  the transaction details; the category picker opens automatically, saves with one tap, closes,
  and confirms «ثبت شد». Budget and debt reminders can also be switched on or off there.
- **Categories:** searchable category picker with suggested (from SMS wording), recently used,
  and all categories in a compact grid. Includes خرید، خرید اینترنتی، کارت به کارت، شارژ و
  اینترنت، قسط و وام، بیمه، اجاره و شارژ ساختمان، پوشاک، حیوانات خانگی، خیریه and income categories
  such as یارانه، بازگشت وجه and پروژه و فریلنسری. You can add your own category right inside the
  picker. Transfers between your own accounts show a note instead of a category.
- **In-app updates:** the update window shows «تازه‌ها», downloads the release APK with progress
  and Cancel/Retry, and opens Android's installer (with the «نصب به‌روزرسانی» button).
- **Debts:** track bank loans and personal debts, their installments and due dates, and link
  expense transactions to a debt.
- **Insights and assets:** see a manual 50/30/20 breakdown, monthly charts, and track digital
  assets with optional live prices from Nobitex.
- **Privacy and security:** lock the app with a password (plus optional fingerprint or pattern),
  hide all amounts with privacy mode, and keep the screen upright even when auto-rotate is on.
- **Backup:** export a JSON backup or a CSV file for Excel, and restore your data on a new phone.

## Privacy

- Your financial data and SMS content stay on your phone. Raw SMS text is never saved or shown
  in the app.
- The app connects to only two public services: Nobitex for optional coin prices, and GitHub to
  check for and download a new release (including the release notes). No account, device or
  financial data is sent.
- No analytics, ads, crash reporting or cloud sync. System backup is disabled; data leaves the
  phone only when you export it yourself.

## Good to know

- The app interface is Persian; this repository has [English](README.md) and
  [Persian](README.fa.md) guides.
- All amounts are stored in Rials and shown in Toman by default (you can switch to Rials).
- The app asks for SMS permission only to import bank messages; it also works with manual entry.
- Latest release notes: [v1.13.0](https://github.com/AlirezaARG-space/hesabyar/releases/tag/v1.13.0) · [all releases](RELEASES.md).

## License

MIT License — see [LICENSE](LICENSE). You are free to use, modify and share the code with
attribution.

## For developers

Built with Kotlin, Jetpack Compose, Room and Hilt. Requires JDK 17 and Android SDK 35.

```bash
./gradlew testDebugUnitTest     # unit tests
./gradlew assembleDebug         # debug APK
./gradlew assembleRelease       # signed release APK (needs keystore.properties)
```

More details: [AGENT.md](AGENT.md) · [docs/PHASES.md](docs/PHASES.md) ·
[release notes index](RELEASES.md).
