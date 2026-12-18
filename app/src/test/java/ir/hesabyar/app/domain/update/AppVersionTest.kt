package ir.hesabyar.app.domain.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppVersionTest {

    @Test
    fun `a newer release tag is detected`() {
        assertTrue(AppVersion.isNewer("v1.7.0", "1.6.1"))
        assertTrue(AppVersion.isNewer("1.6.2", "1.6.1"))
        assertTrue(AppVersion.isNewer("v1.10.0", "1.9.9"))
        assertTrue(AppVersion.isNewer("V2.0", "1.9.9"))
        assertTrue(AppVersion.isNewer("1.8.0", "1.7.0-debug"))
        assertFalse(AppVersion.isNewer("1.7.0", "1.7.0-debug"))
    }

    @Test
    fun `same or older release is not an update`() {
        assertFalse(AppVersion.isNewer("v1.6.1", "1.6.1"))
        assertFalse(AppVersion.isNewer("1.6.1", "1.6.1-debug"))
        assertFalse(AppVersion.isNewer("v1.6.0", "1.6.1"))
        assertFalse(AppVersion.isNewer("1.6.1", "1.7.0"))
        assertFalse(AppVersion.isNewer("1.7", "1.7.0"))
        assertFalse(AppVersion.isNewer("1.7.0", "1.7"))
    }

    @Test
    fun `debug suffix and leading v do not break comparison`() {
        assertEquals(listOf(1, 7, 0), AppVersion.numericParts("v1.7.0-debug"))
        assertEquals(listOf(1, 7, 0), AppVersion.numericParts("V1.7.0"))
        assertEquals(listOf(1, 7), AppVersion.numericParts("1.7"))
        assertFalse(AppVersion.isNewer("1.7.0-debug", "1.7.0"))
    }

    @Test
    fun `unparseable versions never count as updates`() {
        assertFalse(AppVersion.isNewer("", "1.6.1"))
        assertFalse(AppVersion.isNewer("latest", "1.6.1"))
        assertFalse(AppVersion.isNewer("v", "1.6.1"))
        assertFalse(AppVersion.isNewer("1..2", "1.6.1"))
        assertFalse(AppVersion.isNewer(".1", "1.6.1"))
        assertFalse(AppVersion.isNewer("1.6.1.", "1.6.1"))
        assertFalse(AppVersion.isNewer("abc1.2", "1.6.1"))
        assertFalse(AppVersion.isNewer("999999999999999999999.0", "1.6.1"))
        assertFalse(AppVersion.isNewer("v1.7.0", "dev"))
        assertNull(AppVersion.numericParts("dev"))
        assertNull(AppVersion.numericParts(""))
    }

    @Test
    fun `display name only strips the leading v`() {
        assertEquals("1.6.1", AppVersion.displayName("v1.6.1"))
        assertEquals("2.0", AppVersion.displayName("V2.0"))
        assertEquals("1.6.1", AppVersion.displayName("1.6.1"))
        assertEquals("1.6.1", AppVersion.displayName("  v1.6.1  "))
    }
}
