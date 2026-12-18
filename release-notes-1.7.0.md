# HesabYar 1.7.0

The repository is now **public** (https://github.com/AlirezaARG-space/hesabyar), and the app checks
for a newer release **every time it opens** and from a new **Settings → «به‌روزرسانی برنامه»** card
with a manual **«بررسی به‌روزرسانی»** button.

## What's new

- **Public repository + update feed.** HesabYar reads the latest public release from
  `https://api.github.com/repos/AlirezaARG-space/hesabyar/releases/latest` with a single
  unauthenticated GET (no token, no account, no device or financial data; the installed version
  stays on the device and is compared locally). No new permissions and no new dependencies were
  added — it uses `HttpURLConnection`, Gson's tree parser (already bundled) and the existing
  `INTERNET` permission.
- **Automatic check on every app open / foreground.** `MainActivity.onStart()` triggers one
  update check through the shared `AppUpdateChecker`; only one request runs at a time. If a newer
  version exists and the app is unlocked and past onboarding, a dialog appears:
  «به‌روزرسانی موجود است» — «نسخهٔ جدید حساب‌یار X منتشر شده است (نسخهٔ فعلی شما Y)…» with
  **«دریافت نسخهٔ جدید»** (opens the GitHub release page in the browser) and **«بعداً»**
  (dismisses it for this version/session). The next fresh app open can prompt again.
- **Settings card.** A new «به‌روزرسانی برنامه» card shows:
  - the installed version (`نسخهٔ فعلی: …`);
  - state: «در حال بررسی…», «برنامه به‌روز است (آخرین نسخه: X).», «نسخهٔ جدید X موجود است.» with a
    «دریافت نسخهٔ جدید» button, or a Persian failure message when offline / rate-limited;
  - an always-available **«بررسی به‌روزرسانی» / «بررسی دوباره»** button (disabled while checking)
    that runs the same check on demand;
  - a note that only the public GitHub release metadata is read and no account/device data is
    sent.
- **Safe parsing and comparison.** The response is reduced to tag, release page URL and the
  `app-release.apk` asset URL; only `https://github.com/...` release pages and `https://` assets
  are accepted. Version comparison handles `v` prefixes and the `-debug` suffix
  (`1.7.0-debug` → 1.7.0) and never treats unparseable tags as an update.
- **Privacy copy updated.** Settings' privacy hero card, About card, manifest comment, README and
  `AGENT.md` now name both allowed public endpoints: Nobitex prices and the GitHub release check.
  Failures (offline, GitHub rate limit of 60 unauthenticated requests/hour per IP, HTTP errors)
  never block the app; Settings shows a retry message.
- **No schema or data change** (still Room v11); existing accounts, transactions and balances are
  untouched.

### Research/implementation notes

- GitHub's public Releases API requires a `User-Agent`; the request sends `HesabYar-Android` and
  `Accept: application/vnd.github+json` only.
- Because the repository is public, the check works without credentials. When a release is
  published with the project's `app-release.apk` asset, the card/dialog link points to the
  release page where both APKs are listed.
- The check does not download or install APKs itself and requests no `REQUEST_INSTALL_PACKAGES`
  permission; it opens the release page in the browser.

## Verified on the emulator

Installed `1.7.0-debug` (versionCode 44) over `1.6.1-debug` on the Android 9 LDPlayer image with
only `emulator-5554` targeted.

- **Auto check on app open:** after a force-stop and launch, opening Settings (without tapping the
  check button) showed «به‌روزرسانی برنامه»، «نسخهٔ فعلی: 1.7.0-debug»، «برنامه به‌روز است (آخرین
  نسخه: 1.6.1).» — the real GitHub API call succeeded and the local comparison against the
  installed 1.7.0 was correct.
- **Manual re-check:** tapping «بررسی دوباره» completes back to the up-to-date state; the button
  is driven by the same `AppUpdateChecker` as the auto check.
- **Update-available dialog end-to-end:** a temporary debug build with versionName `1.6.0` (same
  source) was installed; on launch the dialog appeared with «به‌روزرسانی موجود است»، «نسخهٔ جدید
  حساب‌یار 1.6.1 منتشر شده است (نسخهٔ فعلی شما 1.6.0-debug)…»، «بعداً» and «دریافت نسخهٔ جدید».
  Tapping «دریافت نسخهٔ جدید» opened Chrome on the GitHub release page
  (`com.android.chrome/ChromeTabbedActivity` became the resumed activity). The final debug build
  was then restored to `1.7.0-debug`.
- **Data untouched:** database remains schema 11 with 3 accounts / 6105 transactions and the
  previous balances; no prefs were modified by the update feature.

## Build details

- Version `1.7.0` (versionCode 44). Room schema **v11** (`11.json`), unchanged.
- `lintDebug testDebugUnitTest assembleDebug assembleRelease` green; **455 unit tests**, 0
  failures (`AppVersionTest`, `GitHubReleaseParserTest`, `AppUpdateCheckerTest` added). Lint: 0
  errors, 54 warnings (same pre-existing dependency/AGP and manifest/SDK notices).
- **Release APK** (`app-release.apk`, package `ir.hesabyar.app`, versionName `1.7.0`,
  versionCode 44): 3,836,605 bytes, SHA-256
  `F3418AC1427509BF456A3CEB95C59F6DF457A27642D9A46F8D39789E63712F24`; signed with the project
  release key (certificate SHA-256
  `995a9b80467f21ff49f9ed0c2af55ec7c80c5963e8b4e5a8958b7f353bad5510`).
- **Debug APK** (`app-debug.apk`, package `ir.hesabyar.app.debug`, versionName `1.7.0-debug`,
  versionCode 44): 22,855,751 bytes, SHA-256
  `E54462E6465C776B1DB06C36051DF03875033DAF6B34F59D383B36CE9ED47601`.

## Known limitations

- GitHub's unauthenticated API allows 60 requests per hour per IP; opening the app very
  frequently in one hour can hit that limit. The card then shows a Persian retry message and the
  next manual/open check retries normally.
- The update check only notifies and opens the GitHub release page; installation stays manual
  (download `app-release.apk` and install it over the existing app — same package and signing
  key, data preserved).
- The repository became public at the user's request; history/workflow files and source are now
  publicly readable, while the release keystore remains outside the repository.
