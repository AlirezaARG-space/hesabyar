package ir.hesabyar.app.data.backup

import ir.hesabyar.app.util.JalaliDate
import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoBackupArchiveNameTest {

    @Test
    fun `timestampStamp includes year month day hour minute second with zero padding`() {
        val originalTz = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                set(2026, Calendar.DECEMBER, 29, 7, 5, 9)
                set(Calendar.MILLISECOND, 0)
            }
            val date = JalaliDate(1405, 10, 8)

            assertEquals("1405-10-08_07-05-09", AutoBackupArchive.timestampStamp(date, cal.timeInMillis))
            assertEquals(
                "hesabyar_auto_1405-10-08_07-05-09.zip",
                AutoBackupArchive.archiveFileName("1405-10", date, cal.timeInMillis)
            )
        } finally {
            TimeZone.setDefault(originalTz)
        }
    }

    @Test
    fun `isSameMonthArchive matches legacy and timestamped files only for target month`() {
        assertTrue(AutoBackupArchive.isSameMonthArchive("hesabyar_auto_1405-10.zip", "1405-10"))
        assertTrue(AutoBackupArchive.isSameMonthArchive("hesabyar_auto_1405-10-08_07-05-09.zip", "1405-10"))
        assertTrue(AutoBackupArchive.isSameMonthArchive("hesabyar_auto_1405-10-08_07-05-09.zip.tmp", "1405-10"))

        assertFalse(AutoBackupArchive.isSameMonthArchive("hesabyar_auto_1405-09-30_23-59-59.zip", "1405-10"))
        assertFalse(AutoBackupArchive.isSameMonthArchive("hesabyar_auto_1405-11-01_00-00-00.zip", "1405-10"))
        assertFalse(AutoBackupArchive.isSameMonthArchive("hesabyar_auto_1405-10-08_07-05-09.zip", "1405-01"))
    }
}
