package ir.hesabyar.app.data.backup

import ir.hesabyar.app.domain.backup.BackupAccount
import ir.hesabyar.app.domain.backup.BackupAccountBudget
import ir.hesabyar.app.domain.backup.BackupBucketEntry
import ir.hesabyar.app.domain.backup.BackupCategory
import ir.hesabyar.app.domain.backup.BackupData
import ir.hesabyar.app.domain.backup.BackupDebt
import ir.hesabyar.app.domain.backup.BackupFormatException
import ir.hesabyar.app.domain.backup.BackupSavingsGoal
import ir.hesabyar.app.domain.backup.BackupTransaction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest

class BackupJsonTest {

    private val snapshot = BackupData(
        appVersion = "test",
        accounts = listOf(
            BackupAccount(
                id = 7L,
                bankName = "بانک نمونه",
                cardNumber = "6037990000000000",
                accountNumber = "54321",
                iban = "IR000000000000000000000000",
                balanceRials = 5_432_100L,
                smsSenderIds = listOf("9830009417", "BankSample"),
                colorHex = "#123456",
                isActive = true,
            ),
        ),
        categories = listOf(
            BackupCategory(
                id = 11L,
                name = "خوراک",
                iconName = "restaurant",
                type = "EXPENSE",
                monthlyBudgetRials = 5_000_000L,
            ),
        ),
        transactions = listOf(
            BackupTransaction(
                id = 20L,
                accountId = 7L,
                type = "EXPENSE",
                amountRials = 1_200_000L,
                categoryId = 11L,
                timestamp = 1_700_000_000_000L,
                description = "ناهار، با \"دوست\"",
                rawSmsHash = null,
                isManual = true,
                balanceAfterRials = 4_232_100L,
                debtId = 41L,
                debtAppliedRials = 1_000_000L,
                suggestedCategoryId = 11L,
            ),
        ),
        savingsGoals = listOf(
            BackupSavingsGoal(
                id = 3L,
                title = "سفر",
                targetAmountRials = 50_000_000L,
                currentAmountRials = 10_000_000L,
            ),
        ),
        accountBudgets = listOf(
            BackupAccountBudget(
                accountId = 7L,
                year = 1405,
                month = 9,
                budgetRials = 3_000_000L,
            ),
        ),
        bucketEntries = listOf(
            BackupBucketEntry(
                id = 31L,
                year = 1405,
                month = 9,
                bucket = "NEEDS",
                amountRials = 2_500_000L,
                createdAt = 1_700_000_000_000L,
            ),
        ),
        debts = listOf(
            BackupDebt(
                id = 41L,
                title = "وام مسکن",
                creditor = "بانک نمونه",
                kind = "BANK",
                accountId = 7L,
                totalAmountRials = 20_000_000L,
                paidAmountRials = 5_000_000L,
                isContinuous = false,
                dueTimestamp = 1_800_000_000_000L,
                createdAt = 1_700_000_000_000L,
                autoLinkSms = true,
            ),
            BackupDebt(
                id = 42L,
                title = "قرض",
                kind = "PERSONAL",
                totalAmountRials = 1_000_000L,
                paidAmountRials = 0L,
                isContinuous = true,
            ),
        ),
    )

    @Test
    fun `round trip preserves every field`() {
        val decoded = BackupJson.decode(BackupJson.encode(snapshot))

        assertEquals(snapshot.copy(checksum = decoded.checksum), decoded)
        assertEquals(1, decoded.transactions.size)
        assertEquals(5_000_000L, decoded.categories.single().monthlyBudgetRials)
        assertEquals(listOf("9830009417", "BankSample"), decoded.accounts.single().smsSenderIds)
        assertEquals(3_000_000L, decoded.accountBudgets.single().budgetRials)
        assertEquals(1405, decoded.accountBudgets.single().year)
        assertEquals(9, decoded.accountBudgets.single().month)
        assertEquals(2_500_000L, decoded.bucketEntries.single().amountRials)
        assertEquals("NEEDS", decoded.bucketEntries.single().bucket)
        assertEquals(2, decoded.debts.size)
        assertEquals("وام مسکن", decoded.debts.first().title)
        assertEquals("BANK", decoded.debts.first().kind)
        assertEquals(20_000_000L, decoded.debts.first().totalAmountRials)
        assertEquals(5_000_000L, decoded.debts.first().paidAmountRials)
        assertTrue(decoded.debts.first().autoLinkSms)
        assertEquals(41L, decoded.transactions.single().debtId)
        assertEquals(1_000_000L, decoded.transactions.single().debtAppliedRials)
        assertEquals(11L, decoded.transactions.single().suggestedCategoryId)
        assertEquals(true, decoded.debts.last().isContinuous)
        assertNull(decoded.debts.last().dueTimestamp)
    }

    @Test
    fun `backup written before debts existed still validates`() {
        val withDebts = BackupJson.encode(snapshot)
        val withoutDebts = withDebts
            .replace(Regex(",\\s*\"debts\":\\s*\\[[\\s\\S]*?\\]\\s*\\}"), "\n}")
            .replace(Regex("\"checksum\": \"[0-9a-f]+\""), "\"checksum\": \"\"")
        val legacy = withoutDebts.replace(
            "\"checksum\": \"\"",
            "\"checksum\": \"${sha256(withoutDebts)}\"",
        )

        val decoded = BackupJson.decode(legacy)

        assertTrue(decoded.debts.isEmpty())
        assertEquals(1, decoded.transactions.size)
        assertEquals(2_500_000L, decoded.bucketEntries.single().amountRials)
    }

    @Test
    fun `backup written before the reported-balance field still validates`() {
        val withoutField = BackupJson.encode(snapshot)
            .replace(Regex(",\\s*\"balanceAfterRials\": -?\\d+"), "")
            .replace(Regex("\"checksum\": \"[0-9a-f]+\""), "\"checksum\": \"\"")
        val legacy = withoutField.replace(
            "\"checksum\": \"\"",
            "\"checksum\": \"${sha256(withoutField)}\"",
        )

        val decoded = BackupJson.decode(legacy)

        assertNull(decoded.transactions.single().balanceAfterRials)
        assertEquals(1_200_000L, decoded.transactions.single().amountRials)
    }

    @Test
    fun `backup written before debt links existed still validates`() {
        val withLinks = BackupJson.encode(snapshot)
        val withoutLinks = withLinks
            .replace(Regex(",\\s*\"debtId\":\\s*\\d+"), "")
            .replace(Regex(",\\s*\"debtAppliedRials\":\\s*\\d+"), "")
            .replace(Regex(",\\s*\"autoLinkSms\":\\s*(true|false)"), "")
            .replace(Regex("\"checksum\": \"[0-9a-f]+\""), "\"checksum\": \"\"")
        val legacy = withoutLinks.replace(
            "\"checksum\": \"\"",
            "\"checksum\": \"${sha256(withoutLinks)}\"",
        )

        val decoded = BackupJson.decode(legacy)

        assertEquals(1_200_000L, decoded.transactions.single().amountRials)
        assertNull(decoded.transactions.single().debtId)
        assertNull(decoded.transactions.single().debtAppliedRials)
        assertEquals(2, decoded.debts.size)
        assertFalse(decoded.debts.any { it.autoLinkSms })
    }

    @Test
    fun `card-less accounts round trip and legacy backups without a card number still validate`() {
        val cardless = snapshot.copy(
            accounts = listOf(snapshot.accounts.single().copy(cardNumber = null)),
        )
        val decodedCardless = BackupJson.decode(BackupJson.encode(cardless))
        assertNull(decodedCardless.accounts.single().cardNumber)
        assertEquals("بانک نمونه", decodedCardless.accounts.single().bankName)

        val withCard = BackupJson.encode(snapshot)
        val withoutCard = withCard
            .replace(Regex(",\\s*\"cardNumber\":\\s*\"[^\"]*\""), "")
            .replace(Regex("\"checksum\": \"[0-9a-f]+\""), "\"checksum\": \"\"")
        val legacy = withoutCard.replace(
            "\"checksum\": \"\"",
            "\"checksum\": \"${sha256(withoutCard)}\"",
        )

        val decodedLegacy = BackupJson.decode(legacy)
        assertNull(decodedLegacy.accounts.single().cardNumber)
        assertEquals(1, decodedLegacy.accounts.size)
    }

    @Test
    fun `account types and overdraft settings round trip and legacy backups use defaults`() {
        val typed = snapshot.copy(
            accounts = listOf(
                snapshot.accounts.single().copy(
                    accountType = "CURRENT",
                    overdraftLimitRials = 600_000_000L,
                    overdraftRateBps = 2450,
                ),
            ),
        )
        val decodedTyped = BackupJson.decode(BackupJson.encode(typed))
        val typedAccount = decodedTyped.accounts.single()
        assertEquals("CURRENT", typedAccount.accountType)
        assertEquals(600_000_000L, typedAccount.overdraftLimitRials)
        assertEquals(2450, typedAccount.overdraftRateBps)

        val withOverdraft = BackupJson.encode(snapshot)
        val withoutOverdraft = withOverdraft
            .replace(Regex(",\\s*\"accountType\":\\s*\"[^\"]*\""), "")
            .replace(Regex(",\\s*\"overdraftLimitRials\":\\s*-?\\d+"), "")
            .replace(Regex(",\\s*\"overdraftRateBps\":\\s*\\d+"), "")
            .replace(Regex("\"checksum\": \"[0-9a-f]+\""), "\"checksum\": \"\"")
        val legacy = withoutOverdraft.replace(
            "\"checksum\": \"\"",
            "\"checksum\": \"${sha256(withoutOverdraft)}\"",
        )

        val decodedLegacy = BackupJson.decode(legacy)
        val legacyAccount = decodedLegacy.accounts.single()
        assertEquals("CURRENT", legacyAccount.accountType)
        assertEquals(0L, legacyAccount.overdraftLimitRials)
        assertEquals(2400, legacyAccount.overdraftRateBps)
    }

    private fun sha256(text: String) = MessageDigest.getInstance("SHA-256")
        .digest(text.toByteArray())
        .joinToString("") { "%02x".format(it) }

    @Test
    fun `backup written before category suggestions existed still validates`() {
        val withSuggestion = BackupJson.encode(snapshot)
        val withoutSuggestion = withSuggestion
            .replace(Regex(",\\s*\"suggestedCategoryId\":\\s*\\d+"), "")
            .replace(Regex("\"checksum\": \"[0-9a-f]+\""), "\"checksum\": \"\"")
        val legacy = withoutSuggestion.replace(
            "\"checksum\": \"\"",
            "\"checksum\": \"${sha256(withoutSuggestion)}\"",
        )

        val decoded = BackupJson.decode(legacy)

        assertEquals(1_200_000L, decoded.transactions.single().amountRials)
        assertNull(decoded.transactions.single().suggestedCategoryId)
    }

    @Test
    fun `tampered amount is rejected by the checksum`() {
        val json = BackupJson.encode(snapshot)
            .replace("\"amountRials\": 1200000", "\"amountRials\": 9900000")

        val error = runCatching { BackupJson.decode(json) }.exceptionOrNull()

        assertTrue(error is BackupFormatException)
    }

    @Test
    fun `newer format version is rejected`() {
        val json = BackupJson.encode(snapshot.copy(formatVersion = 99))

        val error = runCatching { BackupJson.decode(json) }.exceptionOrNull()

        assertTrue(error is BackupFormatException)
        assertTrue(error?.message.orEmpty().contains("نسخه"))
    }

    @Test
    fun `garbage and empty files are rejected`() {
        assertTrue(runCatching { BackupJson.decode("not json") }.exceptionOrNull() is BackupFormatException)
        assertTrue(runCatching { BackupJson.decode("   ") }.exceptionOrNull() is BackupFormatException)
        assertTrue(runCatching { BackupJson.decode("{}") }.exceptionOrNull() is BackupFormatException)
    }

    @Test
    fun `checksum accepts uppercase hex`() {
        val json = BackupJson.encode(snapshot)
        val decoded = BackupJson.decode(json)
        val upper = json.replace(decoded.checksum, decoded.checksum.uppercase())

        assertEquals(decoded, BackupJson.decode(upper))
    }
}
