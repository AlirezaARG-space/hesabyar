package ir.hesabyar.app.domain.repository

import ir.hesabyar.app.domain.backup.BackupData
import ir.hesabyar.app.domain.backup.BackupSummary

interface BackupRepository {

    /** Snapshot of accounts, categories, transactions and savings goals. */
    suspend fun export(): BackupData

    /**
     * Replaces all financial data with [data] in one database transaction.
     *
     * Rows whose foreign keys point at missing parents are skipped and reported, so a damaged
     * file can never break Room's integrity checks.
     */
    suspend fun restore(data: BackupData): BackupSummary
}
