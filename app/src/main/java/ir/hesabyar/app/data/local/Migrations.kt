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
 * This was the first 0.9.0 design. The insight now uses manual per-month bucket entries, but the
 * column and this migration stay in place: 0.9.0 shipped them, so removing the column would need a
 * destructive rebuild. The field is no longer read or written by the app.
 *
 * Existing rows are backfilled with the same defaults a fresh install received; «سایر»
 * deliberately stays unmapped. A «پس‌انداز» expense category is added when missing, because it
 * remains a useful category for recording savings transactions.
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

/**
 * v6 -> v7: manual 50/30/20 bucket entries per Jalali month.
 *
 * The insight stops deriving spending from category mappings. Each plus-button addition is stored
 * as its own row, and the month's bucket total is the sum of those rows, so the user can record
 * several amounts through the month. No data from v6 is migrated: the old mapping was never used
 * as a transaction of its own, and inventing entries from it would double-count real expenses.
 */
val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `bucket_entries` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `year` INTEGER NOT NULL,
                `month` INTEGER NOT NULL,
                `bucket` TEXT NOT NULL,
                `amountRials` INTEGER NOT NULL,
                `createdAt` INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_bucket_entries_year_month` " +
                "ON `bucket_entries` (`year`, `month`)",
        )
    }
}

/**
 * v7 -> v8: debts the user owes.
 *
 * A debt is either due-dated (`isContinuous` 0 with `dueTimestamp`) or continuous (no deadline).
 * Bank debts can point at one of the user's accounts; deleting that account clears the link
 * (`ON DELETE SET NULL`) but keeps the debt itself.
 */
val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `debts` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `title` TEXT NOT NULL,
                `creditor` TEXT,
                `kind` TEXT NOT NULL,
                `accountId` INTEGER,
                `totalAmountRials` INTEGER NOT NULL,
                `paidAmountRials` INTEGER NOT NULL,
                `isContinuous` INTEGER NOT NULL,
                `dueTimestamp` INTEGER,
                `createdAt` INTEGER NOT NULL,
                FOREIGN KEY(`accountId`) REFERENCES `accounts`(`id`)
                    ON UPDATE NO ACTION ON DELETE SET NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_debts_accountId` ON `debts` (`accountId`)",
        )
    }
}

/**
 * v8 -> v9: explicit transaction <-> debt links and automatic SMS matching flag.
 *
 * `transactions.debtId`/`debtAppliedRials` record when an expense counts as a repayment of a debt
 * and exactly how much was added to that debt's paid total, so unlinking, deleting or editing the
 * transaction can release the same amount. `debts.autoLinkSms` turns on automatic matching for a
 * bank debt linked to an account; existing bank debts with a linked account start with it on
 * (only new SMS containing loan/installment words are affected), personal debts stay off.
 */
val MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `transactions` ADD COLUMN `debtId` INTEGER")
        db.execSQL("ALTER TABLE `transactions` ADD COLUMN `debtAppliedRials` INTEGER")
        db.execSQL(
            "ALTER TABLE `debts` ADD COLUMN `autoLinkSms` INTEGER NOT NULL DEFAULT 0",
        )
        db.execSQL(
            "UPDATE `debts` SET `autoLinkSms` = 1 " +
                "WHERE `kind` = 'BANK' AND `accountId` IS NOT NULL",
        )
    }
}

/**
 * v9 -> v10: allow card-less bank accounts.
 *
 * Some bank accounts have no debit card; `cardNumber` becomes nullable so those rows store NULL
 * (SQLite unique indexes allow many NULLs, so any number of card-less accounts can coexist).
 * SQLite cannot relax a NOT NULL constraint in place, so the table is rebuilt with the same
 * columns and rows; child tables keep referencing `accounts` by name.
 */
val MIGRATION_9_10 = object : Migration(9, 10) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `accounts_new` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `bankName` TEXT NOT NULL,
                `cardNumber` TEXT,
                `accountNumber` TEXT,
                `iban` TEXT,
                `balanceRials` INTEGER NOT NULL,
                `smsSenderId` TEXT,
                `colorHex` TEXT NOT NULL,
                `isActive` INTEGER NOT NULL,
                `monthlyBudgetRials` INTEGER,
                `budgetTag` TEXT
            )
            """.trimIndent(),
        )
        db.execSQL(
            "INSERT INTO `accounts_new` (`id`, `bankName`, `cardNumber`, `accountNumber`, `iban`, " +
                "`balanceRials`, `smsSenderId`, `colorHex`, `isActive`, `monthlyBudgetRials`, `budgetTag`) " +
                "SELECT `id`, `bankName`, `cardNumber`, `accountNumber`, `iban`, `balanceRials`, " +
                "`smsSenderId`, `colorHex`, `isActive`, `monthlyBudgetRials`, `budgetTag` FROM `accounts`",
        )
        db.execSQL("DROP TABLE `accounts`")
        db.execSQL("ALTER TABLE `accounts_new` RENAME TO `accounts`")
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_accounts_cardNumber` ON `accounts` (`cardNumber`)",
        )
    }
}

/**
 * v10 -> v11: account kinds and overdraft settings for current accounts.
 *
 * Every existing account becomes a «جاری» (CURRENT) account with no agreed overdraft ceiling
 * (0) and the editable default annual overdraft rate of 24.00% (2400 bps). Users can switch an
 * account to کوتاه‌مدت or قرض‌الحسنه and set the ceiling/rate of current accounts in the edit
 * form; existing balances and foreign keys are untouched.
 */
val MIGRATION_10_11 = object : Migration(10, 11) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `accounts` ADD COLUMN `accountType` TEXT NOT NULL DEFAULT 'CURRENT'")
        db.execSQL("ALTER TABLE `accounts` ADD COLUMN `overdraftLimitRials` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `accounts` ADD COLUMN `overdraftRateBps` INTEGER NOT NULL DEFAULT 2400")
    }
}

/**
 * v11 -> v12: modular payment/receipt methods (`payment_methods`) and optional
 * `transactions.paymentMethodId` foreign key (`ON DELETE SET NULL`).
 *
 * Also seeds the four built-in methods (نقد, کارت‌به‌کارت, کارتخوان, انتقال بانکی).
 * Rebuilding `transactions` lets SQLite attach the foreign key constraint cleanly so Room's
 * schema verification matches the entity definition.
 */
val MIGRATION_11_12 = object : Migration(11, 12) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `payment_methods` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `name` TEXT NOT NULL,
                `iconName` TEXT NOT NULL,
                `isDefault` INTEGER NOT NULL,
                `sortOrder` INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_payment_methods_name` " +
                "ON `payment_methods` (`name`)",
        )
        db.execSQL(
            "INSERT OR IGNORE INTO `payment_methods` (`name`, `iconName`, `isDefault`, `sortOrder`) " +
                "VALUES ('نقد', 'cash', 1, 0), " +
                "('کارت‌به‌کارت', 'card_to_card', 1, 1), " +
                "('کارتخوان', 'pos', 1, 2), " +
                "('انتقال بانکی', 'bank_transfer', 1, 3)",
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `transactions_new` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `accountId` INTEGER NOT NULL,
                `targetAccountId` INTEGER,
                `type` TEXT NOT NULL,
                `amountRials` INTEGER NOT NULL,
                `categoryId` INTEGER,
                `timestamp` INTEGER NOT NULL,
                `description` TEXT,
                `rawSmsHash` TEXT,
                `isManual` INTEGER NOT NULL,
                `balanceAfterRials` INTEGER,
                `debtId` INTEGER,
                `debtAppliedRials` INTEGER,
                `paymentMethodId` INTEGER,
                FOREIGN KEY(`accountId`) REFERENCES `accounts`(`id`)
                    ON UPDATE NO ACTION ON DELETE CASCADE,
                FOREIGN KEY(`targetAccountId`) REFERENCES `accounts`(`id`)
                    ON UPDATE NO ACTION ON DELETE SET NULL,
                FOREIGN KEY(`categoryId`) REFERENCES `categories`(`id`)
                    ON UPDATE NO ACTION ON DELETE SET NULL,
                FOREIGN KEY(`paymentMethodId`) REFERENCES `payment_methods`(`id`)
                    ON UPDATE NO ACTION ON DELETE SET NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            "INSERT INTO `transactions_new` (`id`, `accountId`, `targetAccountId`, `type`, " +
                "`amountRials`, `categoryId`, `timestamp`, `description`, `rawSmsHash`, `isManual`, " +
                "`balanceAfterRials`, `debtId`, `debtAppliedRials`, `paymentMethodId`) " +
                "SELECT `id`, `accountId`, `targetAccountId`, `type`, `amountRials`, `categoryId`, " +
                "`timestamp`, `description`, `rawSmsHash`, `isManual`, `balanceAfterRials`, " +
                "`debtId`, `debtAppliedRials`, NULL FROM `transactions`",
        )
        db.execSQL("DROP TABLE `transactions`")
        db.execSQL("ALTER TABLE `transactions_new` RENAME TO `transactions`")
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_transactions_accountId` ON `transactions` (`accountId`)",
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_transactions_targetAccountId` ON `transactions` (`targetAccountId`)",
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_transactions_categoryId` ON `transactions` (`categoryId`)",
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_transactions_paymentMethodId` ON `transactions` (`paymentMethodId`)",
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_transactions_timestamp` ON `transactions` (`timestamp`)",
        )
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_transactions_rawSmsHash` ON `transactions` (`rawSmsHash`)",
        )
    }
}

/**
 * v12 -> v13: optional receipt image attachment stored as a MediaStore content URI pointing to
 * `Pictures/HesabYar/`. Only the URI lives in Room so the database stays fast and small.
 */
val MIGRATION_12_13 = object : Migration(12, 13) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `transactions` ADD COLUMN `attachmentUri` TEXT")
    }
}

/**
 * v13 -> v14: remove separate `payment_methods` table and `transactions.paymentMethodId`.
 * Cashboxes (`AccountType.CASH`) and bank accounts now represent payment/receipt channels directly.
 */
val MIGRATION_13_14 = object : Migration(13, 14) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `transactions_new` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `accountId` INTEGER NOT NULL,
                `targetAccountId` INTEGER,
                `type` TEXT NOT NULL,
                `amountRials` INTEGER NOT NULL,
                `categoryId` INTEGER,
                `timestamp` INTEGER NOT NULL,
                `description` TEXT,
                `rawSmsHash` TEXT,
                `isManual` INTEGER NOT NULL,
                `balanceAfterRials` INTEGER,
                `debtId` INTEGER,
                `debtAppliedRials` INTEGER,
                `attachmentUri` TEXT,
                FOREIGN KEY(`accountId`) REFERENCES `accounts`(`id`)
                    ON UPDATE NO ACTION ON DELETE CASCADE,
                FOREIGN KEY(`targetAccountId`) REFERENCES `accounts`(`id`)
                    ON UPDATE NO ACTION ON DELETE SET NULL,
                FOREIGN KEY(`categoryId`) REFERENCES `categories`(`id`)
                    ON UPDATE NO ACTION ON DELETE SET NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            "INSERT INTO `transactions_new` (`id`, `accountId`, `targetAccountId`, `type`, " +
                "`amountRials`, `categoryId`, `timestamp`, `description`, `rawSmsHash`, `isManual`, " +
                "`balanceAfterRials`, `debtId`, `debtAppliedRials`, `attachmentUri`) " +
                "SELECT `id`, `accountId`, `targetAccountId`, `type`, `amountRials`, `categoryId`, " +
                "`timestamp`, `description`, `rawSmsHash`, `isManual`, `balanceAfterRials`, " +
                "`debtId`, `debtAppliedRials`, `attachmentUri` FROM `transactions`",
        )
        db.execSQL("DROP TABLE `transactions`")
        db.execSQL("ALTER TABLE `transactions_new` RENAME TO `transactions`")
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_transactions_accountId` ON `transactions` (`accountId`)",
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_transactions_targetAccountId` ON `transactions` (`targetAccountId`)",
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_transactions_categoryId` ON `transactions` (`categoryId`)",
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_transactions_timestamp` ON `transactions` (`timestamp`)",
        )
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_transactions_rawSmsHash` ON `transactions` (`rawSmsHash`)",
        )
        db.execSQL("DROP TABLE IF EXISTS `payment_methods`")
    }
}

/**
 * v14 -> v15: optional ASCII-digit tracking/reference code (`شماره پیگیری` / `مرجع`).
 */
val MIGRATION_14_15 = object : Migration(14, 15) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `transactions` ADD COLUMN `trackingCode` TEXT")
    }
}

/**
 * v15 -> v16: soft-delete flag for categories so archiving preserves historical transaction links.
 */
val MIGRATION_15_16 = object : Migration(15, 16) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `categories` ADD COLUMN `isArchived` INTEGER NOT NULL DEFAULT 0")
    }
}
