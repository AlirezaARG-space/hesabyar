package ir.hesabyar.app.domain.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LockSecretTest {

    private fun fast(secret: String, salt: ByteArray = ByteArray(16) { it.toByte() }) =
        LockSecretHasher.create(secret, salt, iterations = 1_000)

    @Test
    fun `a password verifies only with the same value`() {
        val stored = fast("my-secret-password")

        assertTrue(LockSecretHasher.verify("my-secret-password", stored))
        assertFalse(LockSecretHasher.verify("my-secret-passwore", stored))
        assertFalse(LockSecretHasher.verify("", stored))
    }

    @Test
    fun `the salt changes the hash`() {
        val first = LockSecretHasher.create("same-password", ByteArray(16) { 1 }, 1_000)
        val second = LockSecretHasher.create("same-password", ByteArray(16) { 2 }, 1_000)

        assertNotEquals(first.hashBase64, second.hashBase64)
        assertTrue(LockSecretHasher.verify("same-password", first))
        assertTrue(LockSecretHasher.verify("same-password", second))
    }

    @Test
    fun `malformed stored values never authenticate`() {
        val stored = LockSecret(saltBase64 = "not-base64!", hashBase64 = "nope", iterations = 1_000)
        assertFalse(LockSecretHasher.verify("anything", stored))

        val zeroIterations = fast("password").copy(iterations = 0)
        assertFalse(LockSecretHasher.verify("password", zeroIterations))
    }

    @Test
    fun `password length rules accept six to sixty four characters`() {
        assertFalse(LockSecretHasher.isValidPassword("12345"))
        assertTrue(LockSecretHasher.isValidPassword("123456"))
        assertTrue(LockSecretHasher.isValidPassword("a".repeat(64)))
        assertFalse(LockSecretHasher.isValidPassword("a".repeat(65)))
        assertFalse(LockSecretHasher.isValidPassword("      "))
    }

    @Test
    fun `patterns need four distinct nodes inside the grid`() {
        assertFalse(LockSecretHasher.isValidPattern(listOf(0, 1, 2)))
        assertTrue(LockSecretHasher.isValidPattern(listOf(0, 1, 2, 5)))
        assertFalse(LockSecretHasher.isValidPattern(listOf(0, 1, 1, 2)))
        assertFalse(LockSecretHasher.isValidPattern(listOf(0, 1, 2, 9)))
        assertTrue(LockSecretHasher.isValidPattern(listOf(0, 1, 2, 5, 8, 7, 6, 3, 4)))
        assertFalse(LockSecretHasher.isValidPattern(listOf(0, 1, 2, 5, 8, 7, 6, 3, 4, 4)))
    }

    @Test
    fun `a pattern verifies as one canonical secret`() {
        val stored = LockSecretHasher.createPattern(listOf(0, 3, 6, 7), iterations = 1_000)
        assertNotNull(stored)

        assertTrue(LockSecretHasher.verifyPattern(listOf(0, 3, 6, 7), stored!!))
        assertFalse(LockSecretHasher.verifyPattern(listOf(0, 3, 6, 8), stored))
        assertFalse(LockSecretHasher.verifyPattern(listOf(0, 3, 6), stored))
    }

    @Test
    fun `an invalid pattern cannot become a stored secret`() {
        assertNull(LockSecretHasher.createPattern(listOf(0, 1, 2)))
        assertNull(LockSecretHasher.createPattern(listOf(4, 4, 4, 4)))
    }
}
