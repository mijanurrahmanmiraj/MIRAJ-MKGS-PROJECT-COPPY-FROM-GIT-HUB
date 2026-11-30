package com.example.data

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

object PasswordHasher {
    private const val ITERATIONS = 10_000
    private const val KEY_LENGTH_BYTES = 32

    // Precomputed PBKDF2-HMAC-SHA256 (10,000 iterations) salted hash for the 10-digit App Master Password.
    private const val APP_MASTER_SALT_HEX = "6a0fdc986fa721e08cd7694e79e2bbff"
    private const val APP_MASTER_HASH_HEX = "52eb4f401db5b63e4959d901cd937aa3ca7f2a8ab6c9787674615a65eb7aa364"

    // Precomputed PBKDF2-HMAC-SHA256 (10,000 iterations) salted hash for Master Admin User ID.
    private const val MASTER_ID_SALT_HEX = "b79ae0460d8ae837b498c5ff3a26e7d6"
    private const val MASTER_ID_HASH_HEX = "86df8f9bc7ecba645f84668ef994ae985f238d02dfa0da208a3b807c4d3608f8"

    fun verifyAppMasterPassword(password: String): Boolean {
        val clean = password.trim()
        if (clean.length != 10) return false
        return verifyPassword(clean, APP_MASTER_SALT_HEX, APP_MASTER_HASH_HEX)
    }

    fun verifyMasterAdminId(userIdInput: String): Boolean {
        val clean = userIdInput.trim()
        if (clean.isEmpty()) return false
        return verifyPassword(clean, MASTER_ID_SALT_HEX, MASTER_ID_HASH_HEX)
    }

    fun generateSaltHex(lengthBytes: Int = 16): String {
        val bytes = ByteArray(lengthBytes)
        SecureRandom().nextBytes(bytes)
        return bytes.toHexString()
    }

    fun hashPassword(password: String, saltHex: String): String {
        val salt = saltHex.hexToByteArray()
        val derived = pbkdf2HmacSha256(password.toByteArray(Charsets.UTF_8), salt, ITERATIONS, KEY_LENGTH_BYTES)
        return derived.toHexString()
    }

    fun verifyPassword(password: String, saltHex: String, expectedHashHex: String): Boolean {
        if (saltHex.isBlank() || expectedHashHex.isBlank()) return false
        val actual = hashPassword(password, saltHex).hexToByteArray()
        val expected = expectedHashHex.hexToByteArray()
        return MessageDigest.isEqual(actual, expected)
    }

    private fun pbkdf2HmacSha256(
        password: ByteArray,
        salt: ByteArray,
        iterations: Int,
        keyLengthBytes: Int
    ): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(password, "HmacSHA256"))

        val hashLen = 32
        val blockCount = (keyLengthBytes + hashLen - 1) / hashLen
        val output = ByteArray(keyLengthBytes)
        var offset = 0

        for (blockIndex in 1..blockCount) {
            val blockInput = ByteArray(salt.size + 4)
            System.arraycopy(salt, 0, blockInput, 0, salt.size)
            blockInput[salt.size] = ((blockIndex ushr 24) and 0xFF).toByte()
            blockInput[salt.size + 1] = ((blockIndex ushr 16) and 0xFF).toByte()
            blockInput[salt.size + 2] = ((blockIndex ushr 8) and 0xFF).toByte()
            blockInput[salt.size + 3] = (blockIndex and 0xFF).toByte()

            var u = mac.doFinal(blockInput)
            val t = u.copyOf()

            for (i in 2..iterations) {
                u = mac.doFinal(u)
                for (j in t.indices) {
                    t[j] = (t[j].toInt() xor u[j].toInt()).toByte()
                }
            }

            val toCopy = minOf(hashLen, keyLengthBytes - offset)
            System.arraycopy(t, 0, output, offset, toCopy)
            offset += toCopy
        }

        return output
    }

    private fun ByteArray.toHexString(): String =
        joinToString(separator = "") { "%02x".format(it.toInt() and 0xFF) }

    private fun String.hexToByteArray(): ByteArray {
        val clean = trim()
        if (clean.length % 2 != 0) return ByteArray(0)
        return ByteArray(clean.length / 2) { i ->
            clean.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
    }
}
