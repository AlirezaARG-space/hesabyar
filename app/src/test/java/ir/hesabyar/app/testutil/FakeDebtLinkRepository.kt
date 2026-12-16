package ir.hesabyar.app.testutil

import ir.hesabyar.app.domain.model.TransactionType
import ir.hesabyar.app.domain.repository.DebtLinkRepository
import ir.hesabyar.app.domain.repository.DebtLinkResult

class FakeDebtLinkRepository : DebtLinkRepository {

    data class AutoLinkCall(
        val transactionId: Long,
        val accountId: Long,
        val smsBody: String,
        val transactionType: TransactionType,
    )

    val autoLinkCalls = mutableListOf<AutoLinkCall>()
    var autoLinkResult: Long? = null
    var linkResult: DebtLinkResult = DebtLinkResult.Failed("not stubbed")
    var unlinkResult: DebtLinkResult = DebtLinkResult.Failed("not stubbed")
    val linkCalls = mutableListOf<Pair<Long, Long>>()
    val unlinkCalls = mutableListOf<Long>()

    override suspend fun link(transactionId: Long, debtId: Long): DebtLinkResult {
        linkCalls += transactionId to debtId
        return linkResult
    }

    override suspend fun unlink(transactionId: Long): DebtLinkResult {
        unlinkCalls += transactionId
        return unlinkResult
    }

    override suspend fun autoLinkSms(
        transactionId: Long,
        accountId: Long,
        smsBody: String,
        transactionType: TransactionType,
    ): Long? {
        autoLinkCalls += AutoLinkCall(transactionId, accountId, smsBody, transactionType)
        return autoLinkResult
    }
}
