# HesabYar 0.9.3

A small follow-up to 0.9.2's month rule: the 50/30/20 insight now starts at the month this install
first ran and can move forward from there, so amounts recorded in an earlier month stay reachable
when the calendar moves on.

## What changed

- **Install month is stored.** On its first launch the app saves the current Jalali month
  (`insight_start_month`, e.g. `1405-9`) in local preferences. The value survives restarts and APK
  upgrades and is never recalculated, so the first month of the insight does not drift.
- **The insight opens there.** Opening «تحلیل ۵۰/۳۰/۲۰» shows the install month first. The left
  chevron walks forward one month at a time; the right chevron walks back but stops at the install
  month. The forward arrow is disabled on the running month, so empty future months are unreachable.
- **New installs start in their own month.** A device first launched in دی opens at دی; a device
  first launched in آذر keeps آذر as the first month. On upgrade from 0.9.2 the month of the first
  0.9.3 launch is captured, which keeps the existing data visible.
- **Per-month data stays per-month.** The selected month still drives both the income suggestion and
  the `bucket_entries` query, so an amount added while viewing مهر is stored and shown under مهر
  only.
- **Kept from 0.9.2.** Each card lists its amounts with a per-row delete, X clears the typed value,
  the dashboard donut reveals amount and share of income on tap, savings goals reject past deadlines,
  and privacy mode masks every amount on this screen.

## Verified on the emulator

Installed `0.9.3-debug` (versionCode 32) in place over `0.9.2-debug` (versionCode 31, DB v7).

- The database stayed at `PRAGMA user_version=7`; all **6105** transactions and 16 categories were
  preserved, with 0 `bucket_entries`.
- The first launch of 0.9.3 wrote `insight_start_month = 1405-9` (آذر) and did not rewrite it on a
  later restart.
- With the preference temporarily set to `1405-7` (مهر), the insight opened on **مهر ۱۴۰۵** with the
  right (previous) arrow disabled and the left (next) arrow enabled. Two left taps reached
  **آذر ۱۴۰۵**, where the next arrow turned disabled and the previous arrow stayed enabled.
- Restoring the preference to `1405-9` made the screen open on **آذر ۱۴۰۵** with both arrows dimmed,
  matching a fresh install in the running month.
- Income per month was correct while stepping: مهر suggested 12,260,000 تومان for needs from its own
  24,520,000 تومان income, and آذر showed 44,712,500 تومان from 89,425,000 تومان.
- No `AndroidRuntime` crash. Privacy was left off; no verification rows were written.

## Build details

- Version `0.9.3` (versionCode 32), debug APK.
- `lintDebug testDebugUnitTest assembleDebug` green; **316 unit tests**, 0 failures, 0 lint errors
  (5 warnings).
- Debug APK SHA-256: `9027A8EA20AF8DC4E7A1EDD2994FF55C7F76824EF6361668B1ED598387826866`.
- Room schema v7 unchanged (no migration this release). No new permissions, no new network calls,
  no analytics or cloud sync; `allowBackup=false`.
