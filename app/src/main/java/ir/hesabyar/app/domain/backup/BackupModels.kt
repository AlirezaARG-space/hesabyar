package ir.hesabyar.app.domain.backup

/**
 * Portable, Room-independent snapshot of the user's financial data.
 *
 * Only the four core tables are backed up. SMS review queues, reconciliation state and the
 * crypto catalogue are derived/transient and are rebuilt on the next sync.
 */
data class BackupData(
    val formatVersion: Int = CURRENT_FORMAT_VERSION,
    val appVersion: String = "",
    val exportedAt: Long = System.currentTimeMillis(),
    val checksum: String = "",
    val accounts: List<BackupAccount> = emptyList(),
    val categories: List<BackupCategory> = emptyList(),
    val transactions: List<BackupTransaction> = emptyList(),
    val savingsGoals: List<BackupSavingsGoal> = emptyList(),
    val accountBudgets: List<BackupAccountBudget> = emptyList(),
    val bucketEntries: List<BackupBucketEntry> = emptyList(),
    val debts: List<BackupDebt> = emptyList(),
    val paymentMethods: List<BackupPaymentMethod> = emptyList(),
) {
    companion object {
        /** Bump only when an older app can no longer read the new shape. */
        const val CURRENT_FORMAT_VERSION = 1
    }
}

data class BackupAccount(
    val id: Long,
    val bankName: String,
    /** Null/omitted for card-less bank accounts (older backups may also lack this field). */
    val cardNumber: String? = null,
    val accountNumber: String? = null,
    val iban: String? = null,
    val balanceRials: Long,
    val smsSenderIds: List<String> = emptyList(),
    val colorHex: String,
    val isActive: Boolean = true,
    /**
     * Legacy 0.7.1 single-account budget. Still read when a backup predates per-month budgets,
     * so restoring an old file seeds the current month. New exports also carry [accountBudgets].
     */
    val monthlyBudgetRials: Long? = null,
    val budgetTag: String? = null,
    /** «CURRENT» (جاری), «SHORT_TERM» (کوتاه‌مدت) or «QARZ_AL_HASANEH» (قرض‌الحسنه). */
    val accountType: String = "CURRENT",
    /** Overdraft ceiling in Rials for current accounts. */
    val overdraftLimitRials: Long = 0L,
    /** Annual overdraft rate in basis points (2400 = 24.00%). */
    val overdraftRateBps: Int = 2400,
)

/** One account's budget for one Jalali month. */
data class BackupAccountBudget(
    val accountId: Long,
    val year: Int,
    val month: Int,
    val budgetRials: Long,
)

data class BackupCategory(
    val id: Long,
    val name: String,
    val iconName: String,
    val type: String,
    val monthlyBudgetRials: Long? = null,
)

/** One manual 50/30/20 amount for a Jalali month and bucket. */
data class BackupBucketEntry(
    val id: Long,
    val year: Int,
    val month: Int,
    val bucket: String,
    val amountRials: Long,
    val createdAt: Long,
)

data class BackupTransaction(
    val id: Long,
    val accountId: Long,
    val targetAccountId: Long? = null,
    val type: String,
    val amountRials: Long,
    val categoryId: Long? = null,
    val timestamp: Long,
    val description: String? = null,
    val rawSmsHash: String? = null,
    val isManual: Boolean = true,
    /** Balance the bank reported in the SMS that created this row, when it carried one. */
    val balanceAfterRials: Long? = null,
    /** Debt this expense is linked to as a repayment, plus the amount applied to its paid total. */
    val debtId: Long? = null,
    val debtAppliedRials: Long? = null,
    /** Optional modular payment/receipt method ID (v12). */
    val paymentMethodId: Long? = null,
    /** Optional receipt photo content URI in `Pictures/HesabYar/` (v13). */
    val attachmentUri: String? = null,
)

/** One modular payment/receipt method (e.g. نقد, کارت‌به‌کارت, کارتخوان, custom). */
data class BackupPaymentMethod(
    val id: Long,
    val name: String,
    val iconName: String = "payments",
    val isDefault: Boolean = false,
    val sortOrder: Int = 0,
)

/** One debt the user owes. [kind] is `BANK` or `PERSONAL`; continuous debts have no due date. */
data class BackupDebt(
    val id: Long,
    val title: String,
    val creditor: String? = null,
    val kind: String = "PERSONAL",
    val accountId: Long? = null,
    val totalAmountRials: Long,
    val paidAmountRials: Long = 0L,
    val isContinuous: Boolean = false,
    val dueTimestamp: Long? = null,
    val createdAt: Long = 0L,
    val autoLinkSms: Boolean = false,
)

data class BackupSavingsGoal(
    val id: Long,
    val title: String,
    val targetAmountRials: Long,
    val currentAmountRials: Long,
    val deadlineTimestamp: Long? = null,
)

data class BackupSummary(
    val accounts: Int,
    val categories: Int,
    val transactions: Int,
    val savingsGoals: Int,
    val skippedTransactions: Int,
    val accountBudgets: Int = 0,
    val bucketEntries: Int = 0,
    val debts: Int = 0,
    val paymentMethods: Int = 0,
) {
    val total: Int
        get() = accounts + categories + transactions + savingsGoals + accountBudgets +
            bucketEntries + debts + paymentMethods
}

class BackupFormatException(message: String, cause: Throwable? = null) : Exception(message, cause)
