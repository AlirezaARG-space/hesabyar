package ir.hesabyar.app.domain.error

class AccountValidationException(message: String) : IllegalArgumentException(message)

class AccountLimitReachedException(val limit: Int) :
    IllegalStateException("حداکثر $limit حساب می‌توانید ثبت کنید.")

class TransactionValidationException(message: String) : IllegalArgumentException(message)
