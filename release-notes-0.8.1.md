# HesabYar 0.8.1

Savings goals get a quick **«افزودن به قلک»** section. Instead of editing the goal every time, you
can add money on top of the collected amount with two preset chips («+۱۰۰» and «+۱,۰۰۰») or a
free-form «مبلغ دلخواه» field.

## What changed

- **Quick top-ups per goal.** Each goal card now has an «افزودن به قلک» row with:
  - `+۱۰۰` and `+۱,۰۰۰` chips, in the active display unit (Toman by default);
  - an amount field labelled «مبلغ دلخواه» with the unit suffix and the same digit grouping as
    every other money input;
  - an «افزودن» button that is enabled only for a positive amount.
- **Adds, never replaces.** A contribution is persisted with a single atomic SQL statement,
  `currentAmountRials = currentAmountRials + :delta`, so the collected amount, progress bar,
  remaining amount, weekly hint and dashboard summary all update immediately.
- **Guarded input.** Zero and negative amounts are rejected with a snackbar; the success message
  («مبلغ به قلک اضافه شد.») carries no amount, so privacy mode stays intact. All amounts in the
  section are masked by privacy mode like the rest of the screen.
- **No schema change.** The existing `savings_goals` table and schema v5 are reused; only a new
  DAO update query was added.
- **Tests.** The view model now has coverage for accumulating contributions, going past the target
  (over-filled goals report more than ۱۰۰٪), and rejecting non-positive amounts.

## Verified on the emulator

Installed `0.8.1-debug` (versionCode 26) in place over `0.8.0-debug`; the existing goal
«خرید مانیتور» (target ۶۰,۰۰۰,۰۰۰ تومان) was kept.

- `+۱۰۰` changed the total from `۰` to `۱۰۰` of ۶۰,۰۰۰,۰۰۰ with the snackbar
  «مبلغ به قلک اضافه شد.», without opening the edit dialog.
- The «مبلغ دلخواه» field showed its label and suffix; entering `۲۵۰,۰۰۰` and pressing «افزودن»
  moved the total to `۲۵۰,۱۰۰`.
- `+۱,۰۰۰` then moved it to `۲۵۱,۱۰۰` and refreshed remaining amount and the weekly hint.
- The test contributions were reverted afterwards; the goal is back to `۰` collected and no
  synthetic rows remain.

## Build details

- Version `0.8.1` (versionCode 26), debug APK.
- `lintDebug testDebugUnitTest assembleDebug` green; **292 unit tests**, 0 lint errors
  (5 pre-existing warnings).
- Debug APK SHA-256: `869259475f99e52f14856c3c9b40a47679bbcb6962c57771fb7156bb0b447862`.
- Permissions and schema unchanged; no analytics, no cloud sync, `allowBackup=false`.
