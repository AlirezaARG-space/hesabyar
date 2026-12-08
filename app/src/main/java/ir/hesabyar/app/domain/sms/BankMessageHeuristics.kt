package ir.hesabyar.app.domain.sms

import ir.hesabyar.app.domain.model.ParsedTransaction

/**
 * Decides whether an *unmatched* message is worth surfacing as a suggested sender.
 *
 * Kept deliberately narrow: a message only qualifies when it comes from a known bank sender
 * or the parser recognised a supported bank name in the body. A friend's card receipt has
 * neither, so it is never offered as a bank sender.
 */
object BankMessageHeuristics {

    fun isLikelyBankMessage(parsed: ParsedTransaction): Boolean =
        BankSmsSenders.isKnownBankSender(parsed.sender) || parsed.bankName != null
}
