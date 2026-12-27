package ir.hesabyar.app.domain.usecase

import ir.hesabyar.app.domain.bank.IranianBanks
import ir.hesabyar.app.domain.credit.OverdraftPolicy
import ir.hesabyar.app.domain.error.AccountValidationException
import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.model.AccountType
import ir.hesabyar.app.domain.model.DEFAULT_OVERDRAFT_RATE_BPS
import ir.hesabyar.app.domain.repository.AccountRepository
import ir.hesabyar.app.domain.sms.SmsSenderIds
import ir.hesabyar.app.util.PersianDigits
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Validates and normalises an account before it reaches the repository.
 * New rows are also subject to [AccountRepository]'s MAX_ACCOUNTS limit.
 */
@Singleton
class SaveAccountUseCase @Inject constructor(
    private val accountRepository: AccountRepository,
) {
    suspend operator fun invoke(account: Account): Long {
        if (account.accountType == AccountType.CASH) {
            val name = account.bankName.trim()
            if (name.isEmpty()) {
                throw AccountValidationException("نام صندوق یا کیف نقد را وارد کنید.")
            }
            if (account.balanceRials < 0L) {
                throw AccountValidationException("موجودی صندوق نقد نمی‌تواند منفی باشد.")
            }
            val color = account.colorHex.trim().takeIf { it.startsWith("#") && it.length == 7 }
                ?: DEFAULT_CASH_COLOR_HEX
            val normalized = account.copy(
                bankName = name,
                cardNumber = "",
                accountNumber = null,
                iban = null,
                smsSenderIds = emptyList(),
                colorHex = color,
                balanceRials = account.balanceRials,
                accountType = AccountType.CASH,
                overdraftLimitRials = 0L,
                overdraftRateBps = DEFAULT_OVERDRAFT_RATE_BPS,
            )
            return if (normalized.id == 0L) {
                accountRepository.addAccount(normalized)
            } else {
                accountRepository.updateAccount(normalized)
                normalized.id
            }
        }

        val digits = PersianDigits.normalize(account.cardNumber).filter { it.isDigit() }
        val bank = if (digits.isEmpty()) {
            // Card-less bank accounts: the bank must be chosen explicitly from the catalogue.
            IranianBanks.byName(account.bankName.trim())
                ?: throw AccountValidationException("بانک را انتخاب کنید یا شماره کارت را وارد کنید.")
        } else {
            if (digits.length != 16) {
                throw AccountValidationException("شماره کارت باید ۱۶ رقم باشد.")
            }
            IranianBanks.detect(digits)
                ?: throw AccountValidationException(
                    "بانک این کارت شناسایی نشد. شماره کارت یکی از بانک‌های پشتیبانی‌شده را وارد کنید.",
                )
        }

        val iban = account.iban
            ?.trim()
            ?.replace(" ", "")
            ?.uppercase()
            ?.ifEmpty { null }
        if (iban != null && (!iban.startsWith("IR") || iban.length != 26)) {
            throw AccountValidationException("شماره شبا باید با IR شروع شود و ۲۴ رقم داشته باشد.")
        }

        val accountSuffix = account.accountNumber
            ?.let { PersianDigits.normalize(it).filter { ch -> ch.isDigit() } }
            ?.ifEmpty { null }
        if (accountSuffix != null && accountSuffix.length < ACCOUNT_SUFFIX_DIGITS) {
            throw AccountValidationException("۵ رقم آخر شماره حساب باید ۵ رقم باشد.")
        }
        // The suffix is required for every new account; older rows are still editable so
        // that adding a sender from Settings keeps working until the user fills it in.
        if (accountSuffix == null && account.id == 0L) {
            throw AccountValidationException("وارد کردن ۵ رقم آخر شماره حساب الزامی است.")
        }

        val senderIds = account.smsSenderIds.mapNotNull { SmsSenderIds.normalize(it) }
            .distinctBy { it.lowercase() }
        if (senderIds.isEmpty()) {
            throw AccountValidationException("حداقل یک شناسهٔ فرستندهٔ پیامک انتخاب کنید.")
        }

        val accountType = account.accountType
        val rateBps = if (accountType == AccountType.CURRENT) {
            if (account.overdraftRateBps !in 0..OverdraftPolicy.MAX_RATE_BPS) {
                throw AccountValidationException("نرخ سود اضافه برداشت معتبر نیست.")
            }
            account.overdraftRateBps
        } else {
            DEFAULT_OVERDRAFT_RATE_BPS
        }
        val overdraftLimit = if (accountType == AccountType.CURRENT) {
            account.overdraftLimitRials.coerceAtLeast(0L)
        } else {
            0L
        }
        val balance = account.balanceRials
        if (balance < 0L) {
            if (account.id == 0L) {
                throw AccountValidationException("موجودی اولیهٔ حساب نمی‌تواند منفی باشد.")
            }
            if (accountType != AccountType.CURRENT) {
                throw AccountValidationException(
                    "حساب‌های کوتاه‌مدت و قرض‌الحسنه امکان اضافه برداشت ندارند؛ موجودی نمی‌تواند منفی باشد.",
                )
            }
            if (balance < -overdraftLimit) {
                throw AccountValidationException("سقف اضافه برداشت نمی‌تواند از بدهی فعلی حساب کمتر باشد.")
            }
        }

        val normalized = account.copy(
            cardNumber = digits,
            bankName = bank.nameFa,
            colorHex = bank.colorHex,
            iban = iban,
            accountNumber = accountSuffix?.takeLast(ACCOUNT_SUFFIX_DIGITS),
            smsSenderIds = senderIds,
            balanceRials = balance,
            accountType = accountType,
            overdraftLimitRials = overdraftLimit,
            overdraftRateBps = rateBps,
        )

        return if (normalized.id == 0L) {
            accountRepository.addAccount(normalized)
        } else {
            accountRepository.updateAccount(normalized)
            normalized.id
        }
    }

    private companion object {
        const val ACCOUNT_SUFFIX_DIGITS = 5
        const val DEFAULT_CASH_COLOR_HEX = "#0F766E"
    }
}
