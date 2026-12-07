package ir.hesabyar.app.data.mapper

import ir.hesabyar.app.data.local.entity.AccountEntity
import ir.hesabyar.app.data.local.entity.CategoryEntity
import ir.hesabyar.app.data.local.entity.SavingsGoalEntity
import ir.hesabyar.app.data.local.entity.TransactionEntity
import ir.hesabyar.app.data.local.entity.TransactionWithDetails
import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.model.Category
import ir.hesabyar.app.domain.model.SavingsGoal
import ir.hesabyar.app.domain.model.Transaction

fun AccountEntity.toDomain(): Account = Account(
    id = id,
    bankName = bankName,
    cardNumber = cardNumber,
    accountNumber = accountNumber,
    iban = iban,
    balanceRials = balanceRials,
    smsSenderId = smsSenderId,
    colorHex = colorHex,
    isActive = isActive,
)

fun Account.toEntity(): AccountEntity = AccountEntity(
    id = id,
    bankName = bankName,
    cardNumber = cardNumber,
    accountNumber = accountNumber,
    iban = iban,
    balanceRials = balanceRials,
    smsSenderId = smsSenderId,
    colorHex = colorHex,
    isActive = isActive,
)

fun TransactionEntity.toDomain(): Transaction = Transaction(
    id = id,
    accountId = accountId,
    targetAccountId = targetAccountId,
    type = type,
    amountRials = amountRials,
    categoryId = categoryId,
    timestamp = timestamp,
    description = description,
    rawSmsHash = rawSmsHash,
    isManual = isManual,
)

fun TransactionWithDetails.toDomain(): Transaction = transaction.toDomain().copy(
    accountName = accountName,
    targetAccountName = targetAccountName,
    categoryName = categoryName,
    categoryIconName = categoryIconName,
)

fun Transaction.toEntity(): TransactionEntity = TransactionEntity(
    id = id,
    accountId = accountId,
    targetAccountId = targetAccountId,
    type = type,
    amountRials = amountRials,
    categoryId = categoryId,
    timestamp = timestamp,
    description = description,
    rawSmsHash = rawSmsHash,
    isManual = isManual,
)

fun CategoryEntity.toDomain(): Category = Category(
    id = id,
    name = name,
    iconName = iconName,
    type = type,
    monthlyBudgetRials = monthlyBudgetRials,
)

fun Category.toEntity(): CategoryEntity = CategoryEntity(
    id = id,
    name = name,
    iconName = iconName,
    type = type,
    monthlyBudgetRials = monthlyBudgetRials,
)

fun SavingsGoalEntity.toDomain(): SavingsGoal = SavingsGoal(
    id = id,
    title = title,
    targetAmountRials = targetAmountRials,
    currentAmountRials = currentAmountRials,
    deadlineTimestamp = deadlineTimestamp,
)

fun SavingsGoal.toEntity(): SavingsGoalEntity = SavingsGoalEntity(
    id = id,
    title = title,
    targetAmountRials = targetAmountRials,
    currentAmountRials = currentAmountRials,
    deadlineTimestamp = deadlineTimestamp,
)
