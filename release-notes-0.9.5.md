# HesabYar 0.9.5

Phase 4.1's last open item: local **80% / 100% budget alerts**. When an expense in the running
Jalali month takes an account's spending to 80% of that account's monthly budget, the app posts a
local notification; reaching 100% posts a second one. Nothing leaves the device and the notification
never contains an amount.

## What changed

- **Two thresholds per account and month.** Spending is the sum of that month's `EXPENSE` rows on
  the account — the same rule the budget screen uses. Income, internal transfers and rows dated in
  another month never count. An account without a budget for the running month is never checked.
- **Evaluated right after a write.** `TransactionRepositoryImpl` asks `BudgetThresholdNotifier` to
  re-check the month after every inserted or edited transaction that is a current-month expense
  (manual entries, SMS imports and edits all go through the same path). A failure in the alert path
  is logged without amounts and never rolls back the transaction.
- **Once per account and month.** The pure `BudgetThresholdPlanner` compares spending with the
  limit (`spent × 100 ≥ budget × 80`, `spent ≥ budget`). Announced keys such as `1405-9:3:80` and
  `1405-9:3:100` are stored in local preferences, so restarts and repeated expenses in the same
  month cannot repeat an alert. A new month starts with fresh keys.
- **Skipped lower step.** One large expense that jumps straight past 100% posts only the 100% alert
  and remembers both keys; a later expense cannot then announce 80% after the budget is already
  gone.
- **Private by content.** Alerts go to a new «هشدار بودجه» channel. The title says the threshold
  was reached and the text names only the account label (bank name + last four digits, e.g.
  «بانک ملی ایران ۵۱۲۷») and the Jalali month. No balance, amount or card number is included.
- **Permission-aware.** If notification permission or the app-level notification toggle is off, no
  keys are recorded; once notifications are enabled, the current state is reported on the next
  expense. The notification card on the budget screen now explains both the 80%/100% alerts and
  the end-of-month reminder and requests the same permission for them.
- **Settings roadmap** now lists the usage alerts as active instead of pending.

## Verified on the emulator

Installed `0.9.5-debug` (versionCode 34) in place over `0.9.4-debug` (versionCode 33, DB v7), with
the three accounts, budgets for آذر ۱۴۰۵ and existing data untouched.

- The database stayed at `PRAGMA user_version=7`; **6105** transactions, 16 categories and 3
  `bucket_entries` were preserved, and the new `budget_alerts` channel appeared next to the
  reminder channel.
- **Already over budget (account ۴۶۶۳, 114%):** adding a 1,000 تومان expense posted notification
  `7301` — «به سقف بودجهٔ این ماه رسیدید» / «هزینه‌های «بانک ملی ایران ۴۶۶۳» به ۱۰۰٪ بودجهٔ آذر
  ۱۴۰۵ رسیده است…» — and stored keys `1405-9:1:80` and `1405-9:1:100`. A second 1,000 تومان
  expense did not repost or add keys.
- **80% crossing (account ۵۱۲۷, budget 20,000,000 تومان):** a 14,900,000 تومان expense brought
  spending to exactly 16,000,000 تومان (80%). Notification `7303` arrived with «به ۸۰٪ بودجهٔ این ماه
  رسیدید» and key `1405-9:3:80`.
- **100% crossing:** a following 4,000,000 تومان expense brought spending to exactly 20,000,000
  تومان; the same slot `7303` was replaced by «به سقف بودجهٔ این ماه رسیدید» for account ۵۱۲۷ and
  key `1405-9:3:100` was added.
- **Not triggered:** a 50,000,000 تومان income on account ۳۴۸۹ and a backdated 90,000,000 تومان
  expense dated ۱۰ آبان on the same account (which would be 90% of its budget if counted in آذر)
  produced no notification and no keys for that account.
- The budget screen showed «اعلان‌های بودجه فعال است» with the updated description.
- No `AndroidRuntime` crash and no «Budget threshold check failed» log. All six verification
  transactions were deleted through the app (balances back to 27,999,000 Rial total / ۲,۷۹۹,۹۰۰
  تومان), their tray notifications were cleared and the notified keys were removed from preferences
  so the emulator is back to a clean pre-alert state.

## Build details

- Version `0.9.5` (versionCode 34), debug APK.
- `lintDebug testDebugUnitTest assembleDebug` green; **330 unit tests**, 0 failures, 0 lint errors
  (5 warnings).
- Debug APK SHA-256: `EB78190F5A704FE15D7FE0151A041FCC8A079A13118DBC36FAD6B71AE829A1BB`.
- Room schema v7 unchanged (no migration; only a read-only DAO sum query was added). No new
  permissions, no new network calls, no analytics or cloud sync; `allowBackup=false`.
