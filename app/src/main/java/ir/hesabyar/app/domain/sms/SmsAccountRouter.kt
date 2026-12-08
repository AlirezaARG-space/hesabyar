package ir.hesabyar.app.domain.sms

import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.model.ParsedTransaction

/**
 * Decides which account a parsed bank SMS belongs to.
 *
 * The sender ID is the **only** way in: each account lists the sender IDs it accepts, and a
 * message whose sender matches nothing is dropped. This is deliberate — matching on bank
 * name or "the only account" previously imported personal card receipts and carrier
 * messages.
 *
 * When two accounts share a sender, the card's last four digits can still disambiguate; if
 * they cannot, the message is queued for the user instead of being guessed.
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
        val active = accounts.filter { it.isActive }
        if (active.isEmpty()) return Result.NoAccounts

        val candidates = active.filter { account ->
            account.smsSenderIds.any { SmsSenderIds.matches(it, parsed.sender) }
        }
        if (candidates.isEmpty()) return Result.UnknownSender
        if (candidates.size == 1) return Result.Matched(candidates.single())

        val byLastFour = candidates.filter { it.matchesLastFour(parsed.lastFour) }
        if (byLastFour.size == 1) return Result.Matched(byLastFour.single())

        return Result.Ambiguous(candidates)
    }

    private fun Account.matchesLastFour(lastFour: String?): Boolean {
        if (lastFour.isNullOrBlank()) return false
        return cardNumber.endsWith(lastFour) ||
            accountNumber?.endsWith(lastFour) == true ||
            iban?.endsWith(lastFour) == true
    }
}
