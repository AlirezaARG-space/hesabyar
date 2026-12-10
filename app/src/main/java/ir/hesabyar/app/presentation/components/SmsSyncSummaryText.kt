package ir.hesabyar.app.presentation.components

import ir.hesabyar.app.domain.usecase.SmsSyncSummary
import ir.hesabyar.app.util.PersianDigits

/** Shared Persian summary used by Settings and first-launch onboarding. */
fun SmsSyncSummary.toPersianSummary(): String {
    fun p(value: Int) = PersianDigits.toPersian(value)
    val base = "بررسی‌شده: ${p(scanned)} · ثبت‌شده: ${p(inserted)} · تکراری: ${p(duplicates)} · " +
        "در انتظار بررسی: ${p(queued)} · نادیده‌گرفته: ${p(ignored + failed)}"
    return if (ignored > 0) {
        "$base\nاگر پیامک بانکی نادیده مانده، شناسهٔ فرستندهٔ آن را در بخش «شناسه‌های فرستنده» به حساب اضافه کنید."
    } else {
        base
    }
}
