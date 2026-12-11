package ir.hesabyar.app.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * v1 -> v2: SMS review inbox, reconciliation queue, and the offline crypto/finance tables.
 *
 * Every statement matches the exported schema in `app/schemas/.../2.json`; Room validates
 * the result at open time, so drift fails loudly instead of losing data.
 */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `sms_inbox` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `amountRials` INTEGER NOT NULL,
                `type` TEXT NOT NULL,
                `timestamp` INTEGER NOT NULL,
                `bankName` TEXT,
                `sender` TEXT NOT NULL,
                `lastFour` TEXT,
                `balanceRials` INTEGER,
                `hash` TEXT NOT NULL,
                `confidence` REAL NOT NULL,
                `receivedAt` INTEGER NOT NULL,
                `reason` TEXT NOT NULL,
                `bodyPreview` TEXT NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_sms_inbox_hash` ON `sms_inbox` (`hash`)",
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `reconciliations` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `accountId` INTEGER NOT NULL,
                `transactionId` INTEGER,
                `parsedBalanceRials` INTEGER NOT NULL,
                `currentBalanceRials` INTEGER NOT NULL,
                `observedAt` INTEGER NOT NULL,
                `resolvedAt` INTEGER,
                `resolution` TEXT,
                FOREIGN KEY(`accountId`) REFERENCES `accounts`(`id`)
                    ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent(),
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_reconciliations_accountId` " +
                "ON `reconciliations` (`accountId`)",
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_reconciliations_transactionId` " +
                "ON `reconciliations` (`transactionId`)",
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `crypto_assets` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `symbol` TEXT NOT NULL,
                `nameFa` TEXT NOT NULL,
                `nameEn` TEXT NOT NULL,
                `colorHex` TEXT NOT NULL,
                `sortOrder` INTEGER NOT NULL,
                `isPopular` INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_crypto_assets_symbol` " +
                "ON `crypto_assets` (`symbol`)",
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `crypto_wallets` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `assetId` INTEGER NOT NULL,
                `label` TEXT NOT NULL,
                `amount` TEXT NOT NULL,
                `valueRials` INTEGER,
                `address` TEXT,
                `isConnected` INTEGER NOT NULL,
                `updatedAt` INTEGER NOT NULL,
                FOREIGN KEY(`assetId`) REFERENCES `crypto_assets`(`id`)
                    ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent(),
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_crypto_wallets_assetId` " +
                "ON `crypto_wallets` (`assetId`)",
        )

        // The savings goal table was declared in v2 but missed by the first migration.
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `savings_goals` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `title` TEXT NOT NULL,
                `targetAmountRials` INTEGER NOT NULL,
                `currentAmountRials` INTEGER NOT NULL,
                `deadlineTimestamp` INTEGER
            )
            """.trimIndent(),
        )
    }
}

/**
 * v2 -> v3: keep the bank-reported balance attached to each imported SMS transaction.
 *
 * Historical month balances then come from what the bank actually said at that time instead
 * of being back-computed from today's balance. Older rows stay null until the next inbox sync
 * backfills them.
 */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `transactions` ADD COLUMN `balanceAfterRials` INTEGER")
    }
}

/**
 * v3 -> v4: whole-account monthly budgets.
 *
 * A budget belongs to the account, not to a category: every expense from that card counts,
 * including SMS-imported rows that were never categorized. The optional tag is a free-form
 * badge (for example «حساب پس‌انداز») shown next to the account on the budget page.
 */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `accounts` ADD COLUMN `monthlyBudgetRials` INTEGER")
        db.execSQL("ALTER TABLE `accounts` ADD COLUMN `budgetTag` TEXT")
    }
}

/**
 * v4 -> v5: budgets become per month so next month can be planned.
 *
 * 0.7.1 stored one limit per account. That value is carried into the current Jalali month;
 * later months start empty on purpose, which is what enables the end-of-month reminder.
 * The old `accounts.monthlyBudgetRials` column stays for schema compatibility but is unused.
 */
val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `account_budgets` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `accountId` INTEGER NOT NULL,
                `year` INTEGER NOT NULL,
                `month` INTEGER NOT NULL,
                `budgetRials` INTEGER NOT NULL,
                FOREIGN KEY(`accountId`) REFERENCES `accounts`(`id`)
                    ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent(),
        )
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_account_budgets_accountId_year_month` " +
                "ON `account_budgets` (`accountId`, `year`, `month`)",
        )

        val today = ir.hesabyar.app.util.JalaliCalendar.today()
        db.execSQL(
            "INSERT INTO `account_budgets` (`accountId`, `year`, `month`, `budgetRials`) " +
                "SELECT `id`, ?, ?, `monthlyBudgetRials` FROM `accounts` " +
                "WHERE `monthlyBudgetRials` IS NOT NULL AND `monthlyBudgetRials` > 0",
            arrayOf(today.year, today.month),
        )
    }
}

/**
 * v5 -> v6: a 50/30/20 bucket per category.
 *
 * The bucket is stored on the category (not derived from its name at read time) so the user
 * can re-map a category later without losing history. Existing rows are backfilled with the
 * same defaults a fresh install receives; «سایر» deliberately stays unmapped. A «پس‌انداز»
 * expense category is added when missing, because without one the savings bucket would have
 * nothing to represent.
 */
val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `categories` ADD COLUMN `spendingBucket` TEXT")
        db.execSQL(
            "UPDATE `categories` SET `spendingBucket` = 'NEEDS' " +
                "WHERE `type` = 'EXPENSE' " +
                "AND `name` IN ('خوراک', 'حمل‌ونقل', 'قبوض', 'سلامت', 'آموزش')",
        )
        db.execSQL(
            "UPDATE `categories` SET `spendingBucket` = 'WANTS' " +
                "WHERE `type` = 'EXPENSE' " +
                "AND `name` IN ('خرید', 'سرگرمی', 'سفر', 'هدیه')",
        )
        db.execSQL(
            "UPDATE `categories` SET `spendingBucket` = 'SAVINGS' " +
                "WHERE `type` = 'EXPENSE' " +
                "AND `name` IN ('پس‌انداز', 'پس‌انداز و بدهی')",
        )
        db.execSQL(
            "INSERT INTO `categories` " +
                "(`name`, `iconName`, `type`, `monthlyBudgetRials`, `spendingBucket`) " +
                "SELECT 'پس‌انداز', 'savings', 'EXPENSE', NULL, 'SAVINGS' " +
                "WHERE NOT EXISTS (" +
                "SELECT 1 FROM `categories` WHERE `name` = 'پس‌انداز' AND `type` = 'EXPENSE'" +
                ")",
        )
    }
}
