package ir.hesabyar.app.presentation.components

import ir.hesabyar.app.domain.usecase.SmsSyncSummary
import ir.hesabyar.app.util.JalaliDate
import ir.hesabyar.app.util.PersianDigits

/** Shared Persian summary used by Settings and first-launch onboarding. */
fun SmsSyncSummary.toPersianSummary(): String {
    fun p(value: Int) = PersianDigits.toPersian(value)
    val base = "بررسی‌شده: ${p(scanned)} · ثبت‌شده: ${p(inserted)} · تکراری: ${p(duplicates)} · " +
        "در انتظار بررسی: ${p(queued)} · نادیده‌گرفته: ${p(ignored + failed)}"
    val oldest = oldestScannedAt?.let {
        "\nقدیمی‌ترین پیامک بررسی‌شده: ${JalaliDate.fromEpochMillis(it).formatShort()}"
    }.orEmpty()
    val oldestImported = when {
        oldestInsertedAt != null ->
            "\nقدیمی‌ترین تراکنش ثبت‌شده: ${JalaliDate.fromEpochMillis(oldestInsertedAt).formatShort()}"
        scanned > 0 && duplicates == 0 && queued == 0 ->
            "\nهیچ تراکنشی از این پیامک‌ها ثبت نشد."
        else -> ""
    }
    val gap = if (
        oldestScannedAt != null && oldestInsertedAt != null &&
        oldestInsertedAt - oldestScannedAt > DAY_MS
    ) {
        "\nپیامک‌های قدیمی‌تر بررسی شدند اما با هیچ حساب یا شناسهٔ فرستنده‌ای تطبیق نداشتند؛ " +
            "شناسهٔ فرستندهٔ آن‌ها را در «شناسه‌های فرستنده» اضافه کنید و دوباره همگام‌سازی کنید."
    } else {
        ""
    }
    val hint = if (ignored > 0) {
        "\nاگر پیامک بانکی نادیده مانده، شناسهٔ فرستندهٔ آن را در بخش «شناسه‌های فرستنده» به حساب اضافه کنید."
    } else {
        ""
    }
    return base + oldest + oldestImported + gap + hint
}

private const val DAY_MS = 24L * 60L * 60L * 1000L
