package ir.hesabyar.app.domain.security

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * A salted, stretched hash of an unlock secret. Only this value is ever persisted — never
 * the password or the pattern itself.
 */
data class LockSecret(
    val saltBase64: String,
    val hashBase64: String,
    val iterations: Int,
)

/**
 * PBKDF2-HMAC-SHA256 hashing for the in-app password and pattern.
 *
 * The app password is the primary lock; fingerprint and pattern are optional shortcuts.
 * Both are stored as salted hashes so a preferences dump never reveals the secret.
 */
object LockSecretHasher {

    const val DEFAULT_ITERATIONS = 120_000
    const val MIN_PASSWORD_LENGTH = 6
    const val MAX_PASSWORD_LENGTH = 64
    const val MIN_PATTERN_NODES = 4
    const val MAX_PATTERN_NODES = 9

    private const val SALT_BYTES = 16
    private const val KEY_BITS = 256
    private val random = SecureRandom()

    fun isValidPassword(password: String): Boolean =
        password.length in MIN_PASSWORD_LENGTH..MAX_PASSWORD_LENGTH &&
            password.any { !it.isWhitespace() }

    fun isValidPattern(nodes: List<Int>): Boolean =
        nodes.size in MIN_PATTERN_NODES..MAX_PATTERN_NODES &&
            nodes.all { it in 0..8 } &&
            nodes.distinct().size == nodes.size

    /** Canonical secret for a pattern: `0-3-6-7`. Null when the pattern is invalid. */
    fun patternSecret(nodes: List<Int>): String? =
        if (isValidPattern(nodes)) nodes.joinToString("-") else null

    fun create(secret: String, iterations: Int = DEFAULT_ITERATIONS): LockSecret {
        val salt = ByteArray(SALT_BYTES).also(random::nextBytes)
        return create(secret, salt, iterations)
    }

    fun create(
        secret: String,
        salt: ByteArray,
        iterations: Int = DEFAULT_ITERATIONS,
    ): LockSecret {
        require(secret.isNotEmpty()) { "secret must not be empty" }
        require(iterations > 0) { "iterations must be positive" }
        return LockSecret(
            saltBase64 = Base64.getEncoder().encodeToString(salt),
            hashBase64 = Base64.getEncoder().encodeToString(derive(secret, salt, iterations)),
            iterations = iterations,
        )
    }

    fun createPattern(
        nodes: List<Int>,
        iterations: Int = DEFAULT_ITERATIONS,
    ): LockSecret? = patternSecret(nodes)?.let { create(it, iterations) }

    fun verify(secret: String, stored: LockSecret): Boolean {
        val salt = decode(stored.saltBase64) ?: return false
        val expected = decode(stored.hashBase64) ?: return false
        if (stored.iterations <= 0) return false
        val actual = runCatching { derive(secret, salt, stored.iterations) }.getOrNull() ?: return false
        return MessageDigest.isEqual(expected, actual)
    }

    fun verifyPattern(nodes: List<Int>, stored: LockSecret): Boolean {
        val secret = patternSecret(nodes) ?: return false
        return verify(secret, stored)
    }

    private fun decode(value: String): ByteArray? =
        runCatching { Base64.getDecoder().decode(value) }.getOrNull()?.takeIf { it.isNotEmpty() }

    private fun derive(secret: String, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(secret.toCharArray(), salt, iterations, KEY_BITS)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
