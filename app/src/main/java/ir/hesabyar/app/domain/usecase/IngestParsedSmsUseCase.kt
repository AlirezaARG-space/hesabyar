package ir.hesabyar.app.domain.usecase

import ir.hesabyar.app.domain.model.ParsedTransaction
import ir.hesabyar.app.domain.model.Reconciliation
import ir.hesabyar.app.domain.model.Transaction
import ir.hesabyar.app.domain.model.TransactionType
import ir.hesabyar.app.domain.model.UnassignedSms
import ir.hesabyar.app.domain.repository.AccountRepository
import ir.hesabyar.app.domain.repository.DebtLinkRepository
import ir.hesabyar.app.domain.repository.PreferencesRepository
import ir.hesabyar.app.domain.repository.ReconciliationRepository
import ir.hesabyar.app.domain.repository.SmsInboxRepository
import ir.hesabyar.app.domain.repository.TransactionRepository
import ir.hesabyar.app.domain.sms.BankMessageHeuristics
import ir.hesabyar.app.domain.sms.SmsAccountRouter
import javax.inject.Inject
import javax.inject.Singleton

sealed interface SmsIngestResult {
    data class Inserted(
        val transactionId: Long,
        val accountId: Long,
        val reconciliationQueued: Boolean,
    ) : SmsIngestResult

    data class Duplicate(val hash: String) : SmsIngestResult

    data class Queued(val inboxId: Long, val reason: String) : SmsIngestResult

    data class Rejected(val reason: String) : SmsIngestResult

    /**
     * The message was parsed but belongs to no account (unknown sender, or no accounts).
     * It is not stored anywhere; a bank-like unknown sender is remembered as a suggestion.
     */
    data class Ignored(val reason: String) : SmsIngestResult
}

/**
 * Routes a parsed SMS to an account and persists it atomically through the repository.
 *
 * Unassigned messages are queued for manual review; a bank balance that differs from the
 * computed balance creates a pending reconciliation instead of silently overwriting it.
 */
@Singleton
class IngestParsedSmsUseCase @Inject constructor(
    private val accountRepository: AccountRepository,
    private val transactionRepository: TransactionRepository,
    private val debtLinkRepository: DebtLinkRepository,
    private val smsInboxRepository: SmsInboxRepository,
    private val reconciliationRepository: ReconciliationRepository,
    private val preferencesRepository: PreferencesRepository,
) {

    suspend operator fun invoke(
        parsed: ParsedTransaction,
        receivedAt: Long = System.currentTimeMillis(),
        autoApplyBalance: Boolean = false,
    ): SmsIngestResult {
        if (parsed.amountRials <= 0L) {
            return SmsIngestResult.Rejected("مبلغ پیامک معتبر نیست.")
        }

        val accounts = accountRepository.getAccounts()
        return when (val routing = SmsAccountRouter.route(parsed, accounts)) {
            is SmsAccountRouter.Result.Matched ->
                insertTransaction(parsed, routing.account.id, autoApplyBalance)
            SmsAccountRouter.Result.UnknownSender -> {
                if (BankMessageHeuristics.isLikelyBankMessage(parsed)) {
                    preferencesRepository.rememberDetectedSender(parsed.sender, parsed.bankName)
                }
                SmsIngestResult.Ignored("شناسهٔ فرستنده در هیچ حسابی ثبت نشده است.")
            }
            SmsAccountRouter.Result.NoAccounts -> {
                if (BankMessageHeuristics.isLikelyBankMessage(parsed)) {
                    preferencesRepository.rememberDetectedSender(parsed.sender, parsed.bankName)
                }
                SmsIngestResult.Ignored("حساب فعالی برای ثبت این تراکنش وجود ندارد.")
            }
            is SmsAccountRouter.Result.Ambiguous -> queue(
                parsed = parsed,
                receivedAt = receivedAt,
                reason = "چند حساب همین شناسهٔ فرستنده را دارند؛ حساب را انتخاب کنید.",
            )
        }
    }

    private suspend fun insertTransaction(
        parsed: ParsedTransaction,
        accountId: Long,
        autoApplyBalance: Boolean,
    ): SmsIngestResult {
        val type = resolveType(parsed, accountId)
        val transactionId = transactionRepository.add(
            Transaction(
                accountId = accountId,
                type = type,
                amountRials = parsed.amountRials,
                timestamp = parsed.timestamp,
                description = parsed.bankName?.let { "تراکنش پیامکی — $it" } ?: "تراکنش پیامکی",
                rawSmsHash = parsed.hash,
                isManual = false,
                balanceAfterRials = parsed.balanceRials,
            ),
        )
        if (transactionId == -1L) {
            // Re-sync of an already imported message. Do not add a second transaction, but
            // still let the bank's reported balance correct the account: installs coming
            // from 0.5.0 have all their messages stored already, so this is the only way
            // `مانده` can reach the balance without deleting the history.
            backfillReportedBalance(parsed)
            applyBalanceOnly(parsed, accountId, autoApplyBalance)
            return SmsIngestResult.Duplicate(parsed.hash)
        }

        // An installment/loan SMS on an account with a single auto-link debt becomes that debt's
        // repayment without creating another transaction. Matching failures never block ingest.
        if (type == TransactionType.EXPENSE) {
            runCatching {
                debtLinkRepository.autoLinkSms(
                    transactionId = transactionId,
                    accountId = accountId,
                    smsBody = parsed.rawBody,
                    transactionType = type,
                )
            }
        }

        var reconciliationQueued = false
        val reportedBalance = parsed.balanceRials
        if (reportedBalance != null) {
            val updated = accountRepository.getAccount(accountId)
            if (updated != null && updated.balanceRials != reportedBalance) {
                if (autoApplyBalance) {
                    // Opt-in: trust the bank's reported balance, but keep an audit record.
                    accountRepository.setBalance(accountId, reportedBalance)
                    reconciliationRepository.add(
                        Reconciliation(
                            accountId = accountId,
                            transactionId = transactionId,
                            parsedBalanceRials = reportedBalance,
                            currentBalanceRials = updated.balanceRials,
                            observedAt = System.currentTimeMillis(),
                            resolvedAt = System.currentTimeMillis(),
                            resolution = RESOLUTION_AUTO_APPLIED,
                        ),
                    )
                } else {
                    reconciliationRepository.add(
                        Reconciliation(
                            accountId = accountId,
                            transactionId = transactionId,
                            parsedBalanceRials = reportedBalance,
                            currentBalanceRials = updated.balanceRials,
                            observedAt = System.currentTimeMillis(),
                        ),
                    )
                    reconciliationQueued = true
                }
            }
        }

        return SmsIngestResult.Inserted(
            transactionId = transactionId,
            accountId = accountId,
            reconciliationQueued = reconciliationQueued,
        )
    }

    /**
     * Unsigned SMS can be ambiguous (`انتقال` is used for both directions). When the bank
     * reports a balance and its difference from the account's current balance equals the
     * transaction amount, that difference is stronger evidence than the keyword.
     */
    private suspend fun resolveType(parsed: ParsedTransaction, accountId: Long): TransactionType {
        if (parsed.signProvided) return parsed.type
        val reported = parsed.balanceRials ?: return parsed.type
        val current = accountRepository.getAccount(accountId)?.balanceRials ?: return parsed.type
        val delta = reported - current
        return when (delta) {
            parsed.amountRials -> TransactionType.INCOME
            -parsed.amountRials -> TransactionType.EXPENSE
            else -> parsed.type
        }
    }

    /**
     * Backfills the reported balance on a message imported before that column existed.
     * This keeps month-end history accurate after an upgrade without re-adding rows.
     */
    private suspend fun backfillReportedBalance(parsed: ParsedTransaction) {
        val reported = parsed.balanceRials ?: return
        transactionRepository.setBalanceAfterForHash(parsed.hash, reported)
    }

    /**
     * Applies only the reported balance for an SMS whose transaction already exists.
     * Historical sync walks messages oldest-first, so the newest `مانده` always wins.
     */
    private suspend fun applyBalanceOnly(
        parsed: ParsedTransaction,
        accountId: Long,
        autoApplyBalance: Boolean,
    ) {
        if (!autoApplyBalance) return
        val reported = parsed.balanceRials ?: return
        val current = accountRepository.getAccount(accountId) ?: return
        if (current.balanceRials != reported) {
            accountRepository.setBalance(accountId, reported)
        }
    }

    private suspend fun queue(
        parsed: ParsedTransaction,
        receivedAt: Long,
        reason: String,
    ): SmsIngestResult {
        val preview = parsed.rawBody
            .replace(WHITESPACE, " ")
            .trim()
            .take(MAX_PREVIEW)
        val id = smsInboxRepository.add(
            UnassignedSms(
                amountRials = parsed.amountRials,
                type = parsed.type,
                timestamp = parsed.timestamp,
                bankName = parsed.bankName,
                sender = parsed.sender,
                lastFour = parsed.lastFour,
                balanceRials = parsed.balanceRials,
                hash = parsed.hash,
                confidence = parsed.confidence,
                receivedAt = receivedAt,
                reason = reason,
                bodyPreview = preview,
            ),
        )
        return if (id == -1L) {
            SmsIngestResult.Duplicate(parsed.hash)
        } else {
            SmsIngestResult.Queued(id, reason)
        }
    }

    private companion object {
        const val MAX_PREVIEW = 160
        const val RESOLUTION_AUTO_APPLIED = "AUTO_APPLIED"
        val WHITESPACE = Regex("\\s+")
    }
}
