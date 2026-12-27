package ir.hesabyar.app.domain.sms

import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.model.ParsedTransaction

/**
 * Decides which account a parsed bank SMS belongs to.
 *
 * The sender ID is the normal way in: each account lists the sender IDs it accepts. When no
 * account claims the sender, a message that carries the last five digits of a configured
 * account number **and** still looks bank-like is accepted — this keeps imports working
 * after a bank rotates its short code. Personal messages have neither a matching account
 * suffix nor a bank sender/name, so they remain ignored.
 *
 * When two accounts share a sender, the card's last four digits, then the account
 * number's last five, disambiguate; if they cannot, the message is queued for the user
 * instead of being guessed.
 */
object SmsAccountRouter {

    sealed interface Result {
        data class Matched(val account: Account) : Result

        /** No active account accepts this sender, so the message must be ignored. */
        data object UnknownSender : Result

        /** The sender belongs to several accounts and last-four digits did not settle it. */
        data class Ambiguous(val candidates: List<Account>) : Result

        /** The user has no active accounts. */
        data object NoAccounts : Result
    }

    fun route(parsed: ParsedTransaction, accounts: List<Account>): Result {
        val active = accounts.filter {
            it.isActive && it.accountType != ir.hesabyar.app.domain.model.AccountType.CASH
        }
        if (active.isEmpty()) return Result.NoAccounts

        val candidates = active.filter { account ->
            account.smsSenderIds.any { SmsSenderIds.matches(it, parsed.sender) }
        }
        if (candidates.isEmpty()) {
            return routeByAccountNumber(parsed, active) ?: Result.UnknownSender
        }
        if (candidates.size == 1) return Result.Matched(candidates.single())

        val byLastFour = candidates.filter { it.matchesLastFour(parsed.lastFour) }
        if (byLastFour.size == 1) return Result.Matched(byLastFour.single())

        val byAccountSuffix = candidates.filter { it.matchesAccountSuffix(parsed.accountSuffix) }
        if (byAccountSuffix.size == 1) return Result.Matched(byAccountSuffix.single())

        return Result.Ambiguous(candidates)
    }

    /**
     * Escape hatch for an unregistered/rotated sender: accept it only when the message is
     * bank-like **and** its `شماره حساب` last five digits identify exactly one account.
     */
    private fun routeByAccountNumber(
        parsed: ParsedTransaction,
        active: List<Account>,
    ): Result.Matched? {
        val suffix = parsed.accountSuffix
        if (suffix.isNullOrBlank() || suffix.length < ACCOUNT_SUFFIX_DIGITS) return null
        if (!BankMessageHeuristics.isLikelyBankMessage(parsed)) return null

        val matches = active.filter { it.matchesAccountSuffix(suffix) }
        return if (matches.size == 1) Result.Matched(matches.single()) else null
    }

    private fun Account.matchesLastFour(lastFour: String?): Boolean {
        if (lastFour.isNullOrBlank()) return false
        return cardNumber.endsWith(lastFour) ||
            accountNumber?.endsWith(lastFour) == true ||
            iban?.endsWith(lastFour) == true
    }

    private fun Account.matchesAccountSuffix(suffix: String?): Boolean {
        if (suffix.isNullOrBlank()) return false
        return accountNumber?.endsWith(suffix) == true ||
            cardNumber.endsWith(suffix) ||
            iban?.endsWith(suffix) == true
    }

    private const val ACCOUNT_SUFFIX_DIGITS = 5
}
