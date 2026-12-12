# HesabYar 0.9.2

Phase 4.3 gets a second round of review fixes: the manual 50/30/20 insight is now tied to the
running month, a wrong entry can be deleted, the amount field resets when closed, and the dashboard
shows the three buckets as a tap-to-read donut. Savings goals also refuse a deadline in the past.

## What changed

- **Starts at the running month.** The insight no longer has month arrows. It was introduced for
  amounts the user records from now on, so earlier months would only show an empty, misleading
  suggestion card. The dashboard's own month selector is unchanged.
- **Wrong entries can be fixed.** Each bucket card now lists the amounts recorded for the month with
  a delete button per row. Deleting one row leaves the others untouched, so a typo no longer forces
  a reset of the whole bucket.
- **X clears the field.** Closing the inline amount field with the X discards anything typed but not
  added. Reopening the plus starts from an empty field instead of restoring the old number.
- **Dashboard donut.** The analytics card draws Needs / Wants / Savings-and-debt slices in their
  bucket colours, including only buckets that actually have a recorded amount, so the chart fills
  in as the user records. Tapping a slice or its legend chip highlights it and shows the amount and
  its share of the month's income — the touch equivalent of a tooltip. A line under the chart holds
  the detail so it never covers the chart.
- **No past deadlines for goals.** The savings-goal date picker now gets a `minDate` of today, so
  earlier days and months are disabled. The view model rejects the same case as a second guard.
- **Privacy.** The donut total, the selected-slice detail and the entry list all go through the
  shared mask; privacy mode was verified with the chart on screen.
- **Kept.** The 0.9.1 rules still hold: income comes only from the month's `INCOME` rows, transfers
  are excluded, recommendations are 50/30/20 with the remainder in savings, zero/negative income
  explains itself, and entries are stored per month in `bucket_entries` (schema v7).

## Verified on the emulator

Installed `0.9.2-debug` (versionCode 31) in place over 0.9.1 (versionCode 30, DB v7).

- The database stayed at `PRAGMA user_version=7`; all **6105** transactions and 16 categories were
  preserved.
- The insight opened at آذر ۱۴۰۵ with no month arrows. The plus field accepted `۱۲۳۴`; closing with
  X and reopening showed an empty field and a disabled «افزودن».
- Adding 1,000 / 2,000 / 3,000 Toman produced rows `1405|9|NEEDS|10000`,
  `WANTS|20000`, `SAVINGS|30000` (Rial). The entry list showed each row, and deleting one dropped the
  table back to zero rows.
- The dashboard donut showed three coloured slices totalling ۶,۰۰۰ تومان; tapping the green slice
  showed «نیازها: ۱,۰۰۰ تومان — ۰٪ از درآمد» and dimmed the other slices.
- With privacy on, the donut centre and the tapped detail were masked (`••••••`); turning it off
  restored them.
- The savings-goal date picker opened on آذر ۱۴۰۵ with days 1–20 greyed out and the previous-month
  arrow disabled; the unit test also rejects a yesterday deadline.
- No `AndroidRuntime` crash from the app. Verification rows were deleted afterwards and privacy was
  left off.

## Build details

- Version `0.9.2` (versionCode 31), debug APK.
- `lintDebug testDebugUnitTest assembleDebug` green; **314 unit tests**, 0 failures, 0 lint errors
  (5 warnings, 3 informational).
- Debug APK SHA-256: `0E10A5D755543000990288AAE8E62591466CCC015D84E70C8E79EDA8C9AC1442`.
- Room schema v7 unchanged (no migration this release). No new permissions, no new network calls,
  no analytics or cloud sync; `allowBackup=false`.
