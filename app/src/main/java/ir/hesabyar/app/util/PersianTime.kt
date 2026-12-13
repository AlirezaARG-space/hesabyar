package ir.hesabyar.app.util

import java.time.Instant
import java.time.ZoneId

/**
 * Wall-clock time of an epoch millisecond value, rendered in Persian digits.
 *
 * Transactions store a full timestamp; lists group them by Jalali day and this supplies the
 * time-of-day part so the user can tell when a payment actually happened.
 */
object PersianTime {

    /** ۱۴:۰۵ for 14:05 local time. */
    fun format(millis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String {
        val time = Instant.ofEpochMilli(millis).atZone(zoneId).toLocalTime()
        val hour = time.hour.toString().padStart(2, '0')
        val minute = time.minute.toString().padStart(2, '0')
        return PersianDigits.toPersian("$hour:$minute")
    }
}
