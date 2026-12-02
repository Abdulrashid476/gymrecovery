package com.example.data.security

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PasswordHasher {
  private const val ALGORITHM = "PBKDF2WithHmacSHA256"
  private const val ITERATIONS = 65_536
  private const val KEY_LENGTH_BITS = 256
  private const val SALT_BYTES = 16

  fun hashPassword(password: String): String {
    val salt = ByteArray(SALT_BYTES)
    SecureRandom().nextBytes(salt)
    val hash = deriveKey(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
    return "$ITERATIONS:${salt.toHex()}:${hash.toHex()}"
  }

  fun verifyPassword(password: String, storedHash: String): Boolean {
    val parts = storedHash.split(":")
    if (parts.size != 3) return false
    val iterations = parts[0].toIntOrNull() ?: return false
    val salt = hexToBytes(parts[1]) ?: return false
    val expectedHash = hexToBytes(parts[2]) ?: return false
    val actualHash = deriveKey(password.toCharArray(), salt, iterations, expectedHash.size * 8)
    return MessageDigest.isEqual(actualHash, expectedHash)
  }

  fun normalizeEmail(email: String): String = email.trim().lowercase()

  fun isValidEmail(email: String): Boolean {
    val trimmed = email.trim()
    return Regex("""^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$""").matches(trimmed)
  }

  private fun deriveKey(
    password: CharArray,
    salt: ByteArray,
    iterations: Int,
    keyLengthBits: Int,
  ): ByteArray {
    val spec = PBEKeySpec(password, salt, iterations, keyLengthBits)
    return try {
      SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
    } finally {
      spec.clearPassword()
    }
  }

  private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

  private fun hexToBytes(hex: String): ByteArray? {
    if (hex.length % 2 != 0) return null
    return try {
      ByteArray(hex.length / 2) { idx ->
        hex.substring(idx * 2, idx * 2 + 2).toInt(16).toByte()
      }
    } catch (_: NumberFormatException) {
      null
    }
  }
}
