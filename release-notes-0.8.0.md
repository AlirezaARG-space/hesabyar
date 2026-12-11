# HesabYar 0.8.0

Phase 4 continues with **savings goals («قلک پس‌انداز»)**. You can now give each goal a target
amount, the amount saved so far and an optional Jalali deadline, and the app turns that into
progress, days left and a per-week saving hint. Goals are personal targets, not report categories:
they are filled in by hand and are not derived from transactions.

## What changed

- **Savings goal screen.** A new «قلک پس‌انداز» page (dashboard card → screen) lists every goal with
  its progress bar, saved/target amount, remaining amount, optional deadline and days left.
- **Create, edit, delete.** A single dialog creates a goal (name, target, current, optional
  deadline) and edits it later; deleting asks for confirmation. A snackbar confirms each change.
- **Weekly saving hint.** If a goal has a future deadline, the remaining amount is spread over the
  **whole weeks** left and rounded up, so the user is never short. A goal without a deadline, or
  with a deadline that already passed, shows no hint. An overdue goal is flagged in the error
  colour; an over-filled goal is treated as complete and its label may show more than ۱۰۰٪.
- **Summary card.** The screen and the dashboard card both show total saved vs. total target,
  overall progress and what is still missing across all goals.
- **Dashboard entry.** The dashboard has a «قلک پس‌انداز» card between the budget card and the
  month analytics. It opens the goal screen and shows the empty-state hint until the first goal
  exists.
- **Jalali deadline picker.** Reuses the existing month grid picker; the chosen day is stored as the
  start of that Jalali day.
- **Privacy mode** masks goal amounts and the dashboard card just like every other amount.
- **Manual by design.** `currentAmountRials` is edited by hand; goals are not linked to
  transactions yet (that remains an open 4.2 decision in `docs/PHASES.md`).
- **No schema change.** The existing `savings_goals` table is reused, so the database stays at
  schema v5 and backups keep carrying goals.

## Verified on the emulator

Installed `0.8.0-debug` (versionCode 25) over `0.7.2-debug` in place; schema stayed v5 and the
existing accounts, transactions, month-9 budgets and tags were untouched.

- The dashboard card switched from «هنوز قلکی نساخته‌اید» to the summary after a goal was created.
- Created a synthetic goal `۱۰,۰۰۰,۰۰۰` target / `۴,۰۰۰,۰۰۰` saved: the screen showed
  `۴,۰۰۰,۰۰۰ از ۱۰,۰۰۰,۰۰۰ تومان`, باقی‌مانده `۶,۰۰۰,۰۰۰` and `۴۰٪`; the amount echo read
  «ده میلیون تومان» / «چهار میلیون تومان».
- Picked a deadline of ۳۰ آذر ۱۴۰۵: the row showed «مهلت: ۳۰ آذر ۱۴۰۵ • ۱۰ روز مانده» and
  «پیشنهاد هفتگی: ۳,۰۰۰,۰۰۰ تومان» (۶,۰۰۰,۰۰۰ over two whole weeks).
- Edited the same goal, then deleted it through the confirmation dialog; the screen returned to the
  empty state and the dashboard card went back to the «ساخت قلک» prompt.
- The synthetic goal was removed afterwards, so only the pre-existing real data remains.

## Build details

- Version `0.8.0` (versionCode 25), debug APK.
- `lintDebug testDebugUnitTest assembleDebug` green; **289 unit tests**, 0 lint errors
  (5 pre-existing warnings).
- Debug APK SHA-256: `b8c79c402d9a6bf91d27833c2ddc3b8cc3c6cbca7de48f6143fc8655524e6f78`.
- Permissions unchanged: `RECEIVE_SMS`, `READ_SMS`, `INTERNET` plus `POST_NOTIFICATIONS`
  (Android 13+ only, for the local end-of-month reminder).
- No analytics, no cloud sync, `allowBackup=false`; all data stays on the device.
