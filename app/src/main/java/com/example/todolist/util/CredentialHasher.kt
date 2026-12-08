package com.example.todolist.util

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Slow, salted credential storage for the app's on-device profiles.
 * Legacy SHA-256 and plaintext values are accepted only so existing profiles can
 * sign in once; TodoDatabaseHelper immediately replaces them with this format.
 */
internal object CredentialHasher {
    private const val FORMAT = "p2"
    private const val DEFAULT_ITERATIONS = 310_000
    const val PIN_ITERATIONS = 120_000
    private const val KEY_BITS = 256
    private const val SALT_BYTES = 16

    private val secureRandom = SecureRandom()

    fun isEncoded(value: String): Boolean = value.startsWith("p2\$")

    fun hash(value: String, iterations: Int = DEFAULT_ITERATIONS): String {
        val (algorithm, factoryName) = preferredAlgorithm()
        return encode(value, algorithm, factoryName, iterations)
    }

    /** Rehash an old plaintext or unsalted SHA-256 verifier without changing its login password. */
    fun migrateLegacy(storedValue: String): String {
        val (algorithm, factoryName) = preferredAlgorithm()
        return encode(storedValue, "legacy-$algorithm", factoryName, DEFAULT_ITERATIONS)
    }

    fun needsRehash(stored: String): Boolean {
        if (!isEncoded(stored)) return true
        val parts = stored.split('\$')
        if (parts.size != 5 || parts[0] != FORMAT) return true
        val iterations = parts[2].toIntOrNull() ?: return true
        val preferred = preferredAlgorithm().first
        return parts[1].startsWith("legacy-") || iterations < DEFAULT_ITERATIONS ||
            parts[1] != preferred
    }

    private fun encode(value: String, algorithm: String, factoryName: String, iterations: Int): String {
        val salt = ByteArray(SALT_BYTES).also(secureRandom::nextBytes)
        val derivedKey = derive(value, salt, iterations, factoryName)
        val encoder = java.util.Base64.getEncoder()
        return listOf(
            FORMAT,
            algorithm,
            iterations.toString(),
            encoder.encodeToString(salt),
            encoder.encodeToString(derivedKey)
        ).joinToString("\$")
    }

    fun verify(value: String, stored: String): Boolean {
        if (!isEncoded(stored)) return verifyLegacy(value, stored)

        val parts = stored.split('\$')
        if (parts.size != 5 || parts[0] != FORMAT) return false
        val iterations = parts[2].toIntOrNull()?.takeIf { it in 10_000..1_000_000 } ?: return false
        val decoder = java.util.Base64.getDecoder()
        val salt = runCatching { decoder.decode(parts[3].trim()) }.getOrNull() ?: return false
        val expected = runCatching { decoder.decode(parts[4].trim()) }.getOrNull() ?: return false
        val (factoryName, candidates) = when (parts[1]) {
            "legacy-sha256" -> "PBKDF2WithHmacSHA256" to
                listOf(value, VoiceAndShareHelper.hashSha256(value))
            "legacy-sha1" -> "PBKDF2WithHmacSHA1" to
                listOf(value, VoiceAndShareHelper.hashSha256(value))
            "sha256" -> "PBKDF2WithHmacSHA256" to listOf(value)
            "sha1" -> "PBKDF2WithHmacSHA1" to listOf(value)
            else -> return false
        }
        return candidates.any { candidate ->
            val actual = runCatching { derive(candidate, salt, iterations, factoryName) }.getOrNull()
                ?: return@any false
            MessageDigest.isEqual(actual, expected)
        }
    }

    private fun verifyLegacy(value: String, stored: String): Boolean {
        if (MessageDigest.isEqual(value.toByteArray(Charsets.UTF_8), stored.toByteArray(Charsets.UTF_8))) {
            return true
        }
        val legacyDigest = VoiceAndShareHelper.hashSha256(value)
        return MessageDigest.isEqual(
            legacyDigest.toByteArray(Charsets.US_ASCII),
            stored.toByteArray(Charsets.US_ASCII)
        )
    }

    private fun preferredAlgorithm(): Pair<String, String> =
        try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            "sha256" to "PBKDF2WithHmacSHA256"
        } catch (_: Exception) {
            "sha1" to "PBKDF2WithHmacSHA1"
        }

    private fun derive(value: String, salt: ByteArray, iterations: Int, factoryName: String): ByteArray {
        val spec = PBEKeySpec(value.toCharArray(), salt, iterations, KEY_BITS)
        return try {
            SecretKeyFactory.getInstance(factoryName).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
