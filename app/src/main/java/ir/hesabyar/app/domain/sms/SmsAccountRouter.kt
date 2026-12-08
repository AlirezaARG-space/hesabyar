package ir.hesabyar.app.domain.sms

import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.model.ParsedTransaction

/**
 * Decides which account a parsed bank SMS belongs to.
 *
 * Order of evidence:
 * 1. exact/contains sender ID match,
 * 2. last four digits of card / account / IBAN,
 * 3. bank name,
 * 4. a single active account (no ambiguity).
 *
 * If evidence still points at more than one account, the SMS is **not** silently
 * assigned; it is queued in the review inbox instead.
 */
object SmsAccountRouter {

    sealed interface Result {
        data class Matched(val account: Account) : Result
        data class Unassigned(val reason: String) : Result
    }

    fun route(parsed: ParsedTransaction, accounts: List<Account>): Result {
        val active = accounts.filter { it.isActive }
        if (active.isEmpty()) {
            return Result.Unassigned("حساب فعالی برای ثبت این تراکنش وجود ندارد.")
        }
        if (active.size == 1) {
            return Result.Matched(active.single())
        }

        val bySender = active.filter { account ->
            val senderId = account.smsSenderId?.trim().orEmpty()
            senderId.isNotEmpty() && senderMatches(senderId, parsed.sender)
        }
        var candidates = bySender

        if (candidates.isEmpty()) {
            candidates = byLastFour(parsed.lastFour, active)
        }
        if (candidates.isEmpty()) {
            candidates = byBank(parsed.bankName, active)
        }
        if (candidates.isEmpty()) {
            candidates = active
        }

        if (candidates.size > 1 && parsed.lastFour != null) {
            val refined = byLastFour(parsed.lastFour, candidates)
            if (refined.size == 1) return Result.Matched(refined.single())
        }
        if (candidates.size > 1 && parsed.bankName != null) {
            val refined = byBank(parsed.bankName, candidates)
            if (refined.size == 1) return Result.Matched(refined.single())
        }

        return if (candidates.size == 1) {
            Result.Matched(candidates.single())
        } else {
            Result.Unassigned(
                "حساب این پیامک به‌طور قطعی مشخص نشد؛ لطفاً حساب را دستی انتخاب کنید.",
            )
        }
    }

    private fun senderMatches(stored: String, incoming: String): Boolean {
        val a = stored.filter { it.isDigit() }
        val b = incoming.filter { it.isDigit() }
        if (a.isEmpty() || b.isEmpty()) {
            return stored.equals(incoming, ignoreCase = true)
        }
        return a == b || a.contains(b) || b.contains(a)
    }

    private fun byLastFour(lastFour: String?, accounts: List<Account>): List<Account> {
        if (lastFour.isNullOrBlank()) return emptyList()
        return accounts.filter { account ->
            account.cardNumber.endsWith(lastFour) ||
                account.accountNumber?.endsWith(lastFour) == true ||
                account.iban?.endsWith(lastFour) == true
        }
    }

    private fun byBank(bankName: String?, accounts: List<Account>): List<Account> {
        if (bankName.isNullOrBlank()) return emptyList()
        return accounts.filter { it.bankName == bankName }
    }
}
