package ir.hesabyar.app.domain.model

/** Default annual overdraft rate assumption (24.00%) used until the user edits it. */
const val DEFAULT_OVERDRAFT_RATE_BPS = 2400

/**
 * Iranian bank account kinds.
 *
 * - [CURRENT] («جاری»): cheque/current account with no profit on the balance; the bank may
 *   grant an agreed overdraft ceiling ([Account.overdraftLimitRials]) so the balance can go
 *   negative up to that limit, with profit/interest charged on the used part.
 * - [SHORT_TERM] («کوتاه‌مدت»): short-term deposit account; earns profit and cannot go negative.
 * - [QARZ_AL_HASANEH] («قرض‌الحسنه»): interest-free account; cannot go negative.
 */
enum class AccountType(
    val labelFa: String,
    val descriptionFa: String,
) {
    CURRENT(
        labelFa = "جاری",
        descriptionFa = "چک و کارهای روزمره؛ با سقف اضافه برداشت (اعتبار) و سود روی بدهی",
    ),
    SHORT_TERM(
        labelFa = "کوتاه‌مدت",
        descriptionFa = "سپردهٔ کوتاه‌مدت با سود؛ برداشت بیش از موجودی ممکن نیست",
    ),
    QARZ_AL_HASANEH(
        labelFa = "قرض‌الحسنه",
        descriptionFa = "بدون سود و بدون اضافه برداشت؛ برداشت بیش از موجودی ممکن نیست",
    ),
}

/** How the user earns money; asked at onboarding to suggest an overdraft ceiling. */
enum class IncomeType(
    val labelFa: String,
    val descriptionFa: String,
) {
    FIXED_SALARY(
        labelFa = "کارمند / حقوق ثابت",
        descriptionFa = "حقوق ماهانهٔ ثابت و مشخص (کارمند یا بازنشسته)",
    ),
    FLEXIBLE(
        labelFa = "آزادکار / درآمد متغیر",
        descriptionFa = "آزادکار، پروژه‌ای یا درآمد ماهانهٔ متغیر",
    ),
}

/** Stored locally in preferences; never leaves the device. */
data class IncomeProfile(
    val incomeType: IncomeType,
    val monthlyIncomeRials: Long,
)
