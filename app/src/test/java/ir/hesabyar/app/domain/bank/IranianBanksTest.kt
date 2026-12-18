package ir.hesabyar.app.domain.bank

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IranianBanksTest {

    @Test
    fun `detects major bank BINs`() {
        assertEquals("بانک ملی ایران", IranianBanks.detect("6037991234567890")?.nameFa)
        assertEquals("بانک ملت", IranianBanks.detect("6104331234567890")?.nameFa)
        assertEquals("بانک سامان", IranianBanks.detect("6219861234567890")?.nameFa)
        assertEquals("بانک پاسارگاد", IranianBanks.detect("5022291234567890")?.nameFa)
        assertEquals("بانک کشاورزی", IranianBanks.detect("6037701234567890")?.nameFa)
        assertEquals("بانک تجارت", IranianBanks.detect("6273531234567890")?.nameFa)
        assertEquals("بانک شهر", IranianBanks.detect("5047061234567890")?.nameFa)
    }

    @Test
    fun `detects Refah and Middle East Bank BINs`() {
        assertEquals("بانک رفاه", IranianBanks.detect("5894631234567890")?.nameFa)
        assertEquals("بانک خاورمیانه", IranianBanks.detect("5859471234567890")?.nameFa)
        assertEquals("بانک خاورمیانه", IranianBanks.detect("5058091234567890")?.nameFa)
    }

    @Test
    fun `longest BIN wins for BluBank over Saman`() {
        assertEquals("بلوبانک", IranianBanks.detect("6219861912345678")?.nameFa)
        assertEquals("بلوبانک", IranianBanks.detect("6219861012345678")?.nameFa)
        assertEquals("بانک سامان", IranianBanks.detect("6219869912345678")?.nameFa)
    }

    @Test
    fun `accepts Persian digits and separators`() {
        assertEquals("بانک ملی ایران", IranianBanks.detect("۶۰۳۷-۹۹۱۲-۳۴۵۶-۷۸۹۰")?.nameFa)
        assertEquals("بانک ملت", IranianBanks.detect("6104 3312 3456 7890")?.nameFa)
    }

    @Test
    fun `returns null for unknown or short numbers`() {
        assertNull(IranianBanks.detect("9999991234567890"))
        assertNull(IranianBanks.detect("60379"))
        assertNull(IranianBanks.detect(""))
    }

    @Test
    fun `resolves stored account names for the emblem`() {
        assertEquals("بانک ملت", IranianBanks.byName("بانک ملت")?.nameFa)
        assertNull(IranianBanks.byName("بانک ناشناخته"))
    }

    @Test
    fun `monograms stay short enough for the emblem tile`() {
        assertEquals("ملت", IranianBanks.monogram("بانک ملت"))
        assertEquals("سا", IranianBanks.monogram("بانک سامان"))
        assertEquals("نوین", IranianBanks.monogram("بانک اقتصاد نوین"))
        assertEquals("رفاه", IranianBanks.monogram("بانک رفاه"))
        assertEquals("خاور", IranianBanks.monogram("بانک خاورمیانه"))
        assertEquals("نا", IranianBanks.monogram("بانک ناشناخته"))
    }
}
