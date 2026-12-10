package ir.hesabyar.app.domain.usecase

/**
 * Narrow seam around [HistoricalSmsSyncUseCase] so screens such as onboarding can trigger a
 * one-shot import without depending on the whole SMS pipeline, and unit tests can stub it.
 */
fun interface SmsSyncRunner {
    suspend operator fun invoke(): SmsSyncSummary
}
