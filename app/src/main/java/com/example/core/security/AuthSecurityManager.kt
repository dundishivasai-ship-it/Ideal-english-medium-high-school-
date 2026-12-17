package com.example.core.security

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.concurrent.ConcurrentHashMap
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PhoneNumberNormalizer {
    const val DEFAULT_COUNTRY_CODE = "+91"

    /**
     * Normalizes an Indian mobile number input into strict E.164 format (+91XXXXXXXXXX).
     * Accepts 10-digit numbers ("9876543210"), "09876543210", "919876543210", or "+91 98765 43210".
     * Returns null if the number does not contain a valid 10-digit Indian mobile number.
     */
    fun normalizeIndianMobile(raw: String): String? {
        val stripped = raw.trim().replace(Regex("[\\s\\-().]"), "")
        if (stripped.isEmpty()) return null

        val digitsOnly = when {
            stripped.startsWith("+91") -> stripped.removePrefix("+91")
            stripped.startsWith("91") && stripped.length == 12 -> stripped.removePrefix("91")
            stripped.startsWith("0") && stripped.length == 11 -> stripped.removePrefix("0")
            else -> stripped
        }

        if (digitsOnly.length != 10 || !digitsOnly.all { it.isDigit() }) {
            return null
        }
        return "$DEFAULT_COUNTRY_CODE$digitsOnly"
    }

    /**
     * Extracts up to 10 local digits from user input for the +91 prefixed input box.
     */
    fun sanitizeLocalDigits(input: String): String {
        val cleaned = input.trim().replace(Regex("[\\s\\-()]"), "")
        val withoutPrefix = when {
            cleaned.startsWith("+91") -> cleaned.removePrefix("+91")
            cleaned.startsWith("91") && cleaned.length > 10 -> cleaned.removePrefix("91")
            else -> cleaned
        }
        return withoutPrefix.filter { it.isDigit() }.take(10)
    }

    fun formatDisplay(normalizedOrRaw: String): String {
        val norm = normalizeIndianMobile(normalizedOrRaw) ?: return normalizedOrRaw
        val local = norm.removePrefix(DEFAULT_COUNTRY_CODE)
        return "$DEFAULT_COUNTRY_CODE ${local.substring(0, 5)} ${local.substring(5)}"
    }
}

object PasswordSecurityUtil {
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 100_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16
    private const val PREFIX = "pbkdf2_sha256"

    private val secureRandom = SecureRandom()

    fun hashPassword(password: String): String {
        val salt = ByteArray(SALT_BYTES)
        secureRandom.nextBytes(salt)
        val derived = deriveKey(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
        val saltB64 = Base64.getEncoder().encodeToString(salt)
        val hashB64 = Base64.getEncoder().encodeToString(derived)
        return "$PREFIX$$ITERATIONS$$saltB64$$hashB64"
    }

    fun verifyPassword(password: String, storedHash: String): Boolean {
        val parts = storedHash.split("$")
        if (parts.size != 4 || parts[0] != PREFIX) return false
        val iterations = parts[1].toIntOrNull() ?: return false
        if (iterations < 10_000) return false
        return runCatching {
            val salt = Base64.getDecoder().decode(parts[2])
            val expected = Base64.getDecoder().decode(parts[3])
            val actual = deriveKey(password.toCharArray(), salt, iterations, expected.size * 8)
            MessageDigest.isEqual(expected, actual)
        }.getOrDefault(false)
    }

    fun validatePasswordStrength(password: String): String? {
        if (password.length < 8) {
            return "Password must be at least 8 characters long."
        }
        if (!password.any { it.isLetter() } || !password.any { it.isDigit() }) {
            return "Password must include at least one letter and one number."
        }
        return null
    }

    fun generateRecoveryCode(): String {
        val num = 100_000 + secureRandom.nextInt(900_000)
        return num.toString()
    }

    private fun deriveKey(
        chars: CharArray,
        salt: ByteArray,
        iterations: Int,
        keyLengthBits: Int,
    ): ByteArray {
        val spec = PBEKeySpec(chars, salt, iterations, keyLengthBits)
        return try {
            val factory = SecretKeyFactory.getInstance(ALGORITHM)
            factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}

data class RateLimitStatus(
    val allowed: Boolean,
    val remainingAttempts: Int,
    val retryAfterSeconds: Long = 0L,
)

class LoginRateLimiter(
    private val maxFailedAttempts: Int = 5,
    private val windowMs: Long = 15 * 60_000L,
    private val lockoutMs: Long = 5 * 60_000L,
) {
    private data class AttemptBucket(
        val failureTimestamps: MutableList<Long> = mutableListOf(),
        var lockedUntilMs: Long = 0L,
    )

    private val buckets = ConcurrentHashMap<String, AttemptBucket>()

    @Synchronized
    fun checkAllowed(identifier: String, nowMs: Long = System.currentTimeMillis()): RateLimitStatus {
        val key = identifier.trim().lowercase()
        val bucket = buckets[key] ?: return RateLimitStatus(true, maxFailedAttempts)
        pruneOldAttempts(bucket, nowMs)

        if (bucket.lockedUntilMs > nowMs) {
            val waitSec = ((bucket.lockedUntilMs - nowMs) + 999L) / 1000L
            return RateLimitStatus(allowed = false, remainingAttempts = 0, retryAfterSeconds = waitSec)
        }

        if (bucket.lockedUntilMs != 0L && bucket.lockedUntilMs <= nowMs) {
            bucket.lockedUntilMs = 0L
            bucket.failureTimestamps.clear()
        }

        val remaining = (maxFailedAttempts - bucket.failureTimestamps.size).coerceAtLeast(0)
        return RateLimitStatus(allowed = true, remainingAttempts = remaining)
    }

    @Synchronized
    fun recordFailure(identifier: String, nowMs: Long = System.currentTimeMillis()): RateLimitStatus {
        val key = identifier.trim().lowercase()
        val bucket = buckets.getOrPut(key) { AttemptBucket() }
        pruneOldAttempts(bucket, nowMs)

        if (bucket.lockedUntilMs > nowMs) {
            val waitSec = ((bucket.lockedUntilMs - nowMs) + 999L) / 1000L
            return RateLimitStatus(allowed = false, remainingAttempts = 0, retryAfterSeconds = waitSec)
        }

        bucket.failureTimestamps.add(nowMs)
        return if (bucket.failureTimestamps.size >= maxFailedAttempts) {
            bucket.lockedUntilMs = nowMs + lockoutMs
            val waitSec = (lockoutMs + 999L) / 1000L
            RateLimitStatus(allowed = false, remainingAttempts = 0, retryAfterSeconds = waitSec)
        } else {
            val remaining = (maxFailedAttempts - bucket.failureTimestamps.size).coerceAtLeast(0)
            RateLimitStatus(allowed = true, remainingAttempts = remaining)
        }
    }

    @Synchronized
    fun recordSuccess(identifier: String) {
        buckets.remove(identifier.trim().lowercase())
    }

    @Synchronized
    fun clearAll() {
        buckets.clear()
    }

    private fun pruneOldAttempts(bucket: AttemptBucket, nowMs: Long) {
        val cutoff = nowMs - windowMs
        bucket.failureTimestamps.removeAll { it < cutoff }
    }
}
