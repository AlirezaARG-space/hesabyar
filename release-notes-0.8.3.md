# HesabYar 0.8.3

A manual transaction can now be dated **today or any earlier day — never a future day**. Backdating
still works for recording an expense you forgot to enter, but a row can no longer land in a month
that has not started.

## What changed

- **Picker guard.** The shared Jalali picker takes an optional `maxDate`. The add-transaction sheet
  and the edit screen pass `maxDate = JalaliDate.today()`:
  - every day after today is greyed out and not tappable;
  - if a saved date were somehow ahead of today, the dialog opens on today instead;
  - the «next month» arrow is disabled once the view reaches the current month, so you cannot page
    into the future.
- **Domain guard.** `resolveDraft` (shared by add and update) rejects a timestamp after today with
  «تاریخ تراکنش نمی‌تواند بعد از امروز باشد.», so the rule also holds for direct use-case calls.
- **Unchanged elsewhere.** Savings-goal deadlines still accept future dates, and SMS-imported rows
  are untouched.
- **Tests.** New cases cover a rejected future date and accepted today/past dates.

## Verified on the emulator

Installed `0.8.3-debug` (versionCode 28) in place.

- Opened «ثبت تراکنش» → date picker on ۲۰ آذر ۱۴۰۵: days ۲۱–۳۰ rendered greyed out, and the
  next-month arrow was disabled (`enabled=false` in the semantics tree).
- Tapping a future day (۲۴) did nothing; no selection ring appeared.
- Selecting ۱۵ آذر updated the sheet to «تاریخ: ۱۵ آذر ۱۴۰۵», and selecting today (۲۰) worked too.
- No transaction was saved during the check, so the user's data is unchanged.

## Build details

- Version `0.8.3` (versionCode 28), debug APK.
- `lintDebug testDebugUnitTest assembleDebug` green; **295 unit tests**, 0 lint errors
  (5 pre-existing warnings).
- Debug APK SHA-256: `afbff65e9638519bf154ffc7a1423fcbd30737e6ca988ee39041b4372eaa700f`.
- Permissions and schema unchanged; no analytics, no cloud sync, `allowBackup=false`.
