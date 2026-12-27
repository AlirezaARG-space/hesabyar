package ir.hesabyar.app.data.mapper

import ir.hesabyar.app.data.local.entity.AccountEntity
import ir.hesabyar.app.data.local.entity.BucketEntryEntity
import ir.hesabyar.app.data.local.entity.CategoryEntity
import ir.hesabyar.app.data.local.entity.CryptoAssetEntity
import ir.hesabyar.app.data.local.entity.CryptoWalletEntity
import ir.hesabyar.app.data.local.entity.DebtEntity
import ir.hesabyar.app.data.local.entity.PaymentMethodEntity
import ir.hesabyar.app.data.local.entity.ReconciliationEntity
import ir.hesabyar.app.data.local.entity.SavingsGoalEntity
import ir.hesabyar.app.data.local.entity.SmsInboxEntity
import ir.hesabyar.app.data.local.entity.TransactionEntity
import ir.hesabyar.app.data.local.entity.TransactionWithDetails
import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.model.BucketEntry
import ir.hesabyar.app.domain.model.Category
import ir.hesabyar.app.domain.model.CryptoAsset
import ir.hesabyar.app.domain.model.CryptoWallet
import ir.hesabyar.app.domain.model.Debt
import ir.hesabyar.app.domain.model.PaymentMethod
import ir.hesabyar.app.domain.model.Reconciliation
import ir.hesabyar.app.domain.model.SavingsGoal
import ir.hesabyar.app.domain.model.Transaction
import ir.hesabyar.app.domain.model.UnassignedSms
import ir.hesabyar.app.domain.sms.SmsSenderIds

fun AccountEntity.toDomain(): Account = Account(
    id = id,
    bankName = bankName,
    cardNumber = cardNumber.orEmpty(),
    accountNumber = accountNumber,
    iban = iban,
    balanceRials = balanceRials,
    smsSenderIds = SmsSenderIds.parse(smsSenderIdsCsv),
    colorHex = colorHex,
    isActive = isActive,
    budgetTag = budgetTag,
    accountType = accountType,
    overdraftLimitRials = overdraftLimitRials,
    overdraftRateBps = overdraftRateBps,
)

fun Account.toEntity(): AccountEntity = AccountEntity(
    id = id,
    bankName = bankName,
    cardNumber = cardNumber.ifBlank { null },
    accountNumber = accountNumber,
    iban = iban,
    balanceRials = balanceRials,
    smsSenderIdsCsv = SmsSenderIds.format(smsSenderIds),
    colorHex = colorHex,
    isActive = isActive,
    budgetTag = budgetTag,
    accountType = accountType,
    overdraftLimitRials = overdraftLimitRials,
    overdraftRateBps = overdraftRateBps,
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
    balanceAfterRials = balanceAfterRials,
    debtId = debtId,
    debtAppliedRials = debtAppliedRials,
    paymentMethodId = paymentMethodId,
    attachmentUri = attachmentUri,
)

fun TransactionWithDetails.toDomain(): Transaction = transaction.toDomain().copy(
    accountName = accountName,
    targetAccountName = targetAccountName,
    accountLastFour = accountLastFour,
    targetAccountLastFour = targetAccountLastFour,
    categoryName = categoryName,
    categoryIconName = categoryIconName,
    paymentMethodName = paymentMethodName,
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
    balanceAfterRials = balanceAfterRials,
    debtId = debtId,
    debtAppliedRials = debtAppliedRials,
    paymentMethodId = paymentMethodId,
    attachmentUri = attachmentUri,
)

fun PaymentMethodEntity.toDomain(): PaymentMethod = PaymentMethod(
    id = id,
    name = name,
    iconName = iconName,
    isDefault = isDefault,
    sortOrder = sortOrder,
)

fun PaymentMethod.toEntity(): PaymentMethodEntity = PaymentMethodEntity(
    id = id,
    name = name,
    iconName = iconName,
    isDefault = isDefault,
    sortOrder = sortOrder,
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

fun BucketEntryEntity.toDomain(): BucketEntry = BucketEntry(
    id = id,
    year = year,
    month = month,
    bucket = bucket,
    amountRials = amountRials,
    createdAt = createdAt,
)

fun BucketEntry.toEntity(): BucketEntryEntity = BucketEntryEntity(
    id = id,
    year = year,
    month = month,
    bucket = bucket,
    amountRials = amountRials,
    createdAt = createdAt,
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

fun DebtEntity.toDomain(): Debt = Debt(
    id = id,
    title = title,
    creditor = creditor,
    kind = kind,
    accountId = accountId,
    totalAmountRials = totalAmountRials,
    paidAmountRials = paidAmountRials,
    isContinuous = isContinuous,
    dueTimestamp = dueTimestamp,
    createdAt = createdAt,
    autoLinkSms = autoLinkSms,
)

fun Debt.toEntity(): DebtEntity = DebtEntity(
    id = id,
    title = title,
    creditor = creditor,
    kind = kind,
    accountId = accountId,
    totalAmountRials = totalAmountRials,
    paidAmountRials = paidAmountRials,
    isContinuous = isContinuous,
    dueTimestamp = dueTimestamp,
    createdAt = createdAt,
    autoLinkSms = autoLinkSms,
)

fun SmsInboxEntity.toDomain(): UnassignedSms = UnassignedSms(
    id = id,
    amountRials = amountRials,
    type = type,
    timestamp = timestamp,
    bankName = bankName,
    sender = sender,
    lastFour = lastFour,
    balanceRials = balanceRials,
    hash = hash,
    confidence = confidence,
    receivedAt = receivedAt,
    reason = reason,
    bodyPreview = bodyPreview,
)

fun UnassignedSms.toEntity(): SmsInboxEntity = SmsInboxEntity(
    id = id,
    amountRials = amountRials,
    type = type,
    timestamp = timestamp,
    bankName = bankName,
    sender = sender,
    lastFour = lastFour,
    balanceRials = balanceRials,
    hash = hash,
    confidence = confidence,
    receivedAt = receivedAt,
    reason = reason,
    bodyPreview = bodyPreview,
)

fun ReconciliationEntity.toDomain(): Reconciliation = Reconciliation(
    id = id,
    accountId = accountId,
    transactionId = transactionId,
    parsedBalanceRials = parsedBalanceRials,
    currentBalanceRials = currentBalanceRials,
    observedAt = observedAt,
    resolvedAt = resolvedAt,
    resolution = resolution,
)

fun Reconciliation.toEntity(): ReconciliationEntity = ReconciliationEntity(
    id = id,
    accountId = accountId,
    transactionId = transactionId,
    parsedBalanceRials = parsedBalanceRials,
    currentBalanceRials = currentBalanceRials,
    observedAt = observedAt,
    resolvedAt = resolvedAt,
    resolution = resolution,
)

fun CryptoAssetEntity.toDomain(): CryptoAsset = CryptoAsset(
    id = id,
    symbol = symbol,
    nameFa = nameFa,
    nameEn = nameEn,
    colorHex = colorHex,
    sortOrder = sortOrder,
    isPopular = isPopular,
)

fun CryptoAsset.toEntity(): CryptoAssetEntity = CryptoAssetEntity(
    id = id,
    symbol = symbol,
    nameFa = nameFa,
    nameEn = nameEn,
    colorHex = colorHex,
    sortOrder = sortOrder,
    isPopular = isPopular,
)

fun CryptoWalletEntity.toDomain(): CryptoWallet = CryptoWallet(
    id = id,
    assetId = assetId,
    label = label,
    amount = amount,
    valueRials = valueRials,
    address = address,
    isConnected = isConnected,
    updatedAt = updatedAt,
)

fun CryptoWallet.toEntity(): CryptoWalletEntity = CryptoWalletEntity(
    id = id,
    assetId = assetId,
    label = label,
    amount = amount,
    valueRials = valueRials,
    address = address,
    isConnected = isConnected,
    updatedAt = updatedAt,
)
