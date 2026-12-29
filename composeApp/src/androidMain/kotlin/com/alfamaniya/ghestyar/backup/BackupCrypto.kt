package com.alfamaniya.ghestyar.backup

import android.util.Base64
import org.json.JSONObject
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Encrypts a plaintext backup JSON with a recovery-secret-provided key.
 * The recovery secret and all derived keys remain outside this payload.
 */
object BackupCrypto {
    fun encrypt(plaintext: String, recoverySecret: ByteArray): String {
        require(recoverySecret.size == RECOVERY_SECRET_SIZE) { "Invalid recovery secret." }

        val dataKey = ByteArray(DATA_KEY_SIZE).also(SecureRandom()::nextBytes)
        val salt = ByteArray(PBKDF2_SALT_SIZE).also(SecureRandom()::nextBytes)
        val wrappedKeyIv = ByteArray(GCM_IV_SIZE).also(SecureRandom()::nextBytes)
        val plaintextIv = ByteArray(GCM_IV_SIZE).also(SecureRandom()::nextBytes)

        return try {
            val wrappingKey = deriveWrappingKey(recoverySecret, salt)
            try {
                val wrappedKey = aesGcmEncrypt(wrappingKey, wrappedKeyIv, dataKey, WRAPPED_KEY_AAD)
                // The data key, not the recovery-derived key, encrypts backup data.
                val dataCiphertext = aesGcmEncrypt(dataKey, plaintextIv, plaintext.toByteArray(Charsets.UTF_8), PLAINTEXT_AAD)

                JSONObject()
                    .put("format", "ghestyar-encrypted-backup")
                    .put("formatVersion", 1)
                    .put("cipher", "AES-256-GCM")
                    .put("kdf", "PBKDF2WithHmacSHA256")
                    .put("kdfIterations", PBKDF2_ITERATIONS)
                    .put("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
                    .put("wrappedKey", Base64.encodeToString(wrappedKey, Base64.NO_WRAP))
                    .put("wrappedKeyIv", Base64.encodeToString(wrappedKeyIv, Base64.NO_WRAP))
                    .put("dataIv", Base64.encodeToString(plaintextIv, Base64.NO_WRAP))
                    .put("ciphertext", Base64.encodeToString(dataCiphertext, Base64.NO_WRAP))
                    .toString()
            } finally {
                wrappingKey.fill(0)
            }
        } finally {
            dataKey.fill(0)
            salt.fill(0)
            wrappedKeyIv.fill(0)
            plaintextIv.fill(0)
        }
    }

    fun decrypt(payload: String, recoverySecret: ByteArray): String {
        require(recoverySecret.size == RECOVERY_SECRET_SIZE) { "Invalid recovery secret." }
        val root = JSONObject(payload)
        require(root.optString("format") == "ghestyar-encrypted-backup") { "قالب پشتیبان رمزنگاری‌شده معتبر نیست." }
        require(root.optInt("formatVersion", -1) == 1) { "نسخه پشتیبان رمزنگاری‌شده پشتیبانی نمی‌شود." }
        require(root.optString("cipher") == "AES-256-GCM") { "الگوریتم پشتیبان پشتیبانی نمی‌شود." }

        val salt = decodeRequired(root, "salt")
        val wrappedKey = decodeRequired(root, "wrappedKey")
        val wrappedKeyIv = decodeRequired(root, "wrappedKeyIv")
        val dataIv = decodeRequired(root, "dataIv")
        val ciphertext = decodeRequired(root, "ciphertext")
        val iterations = root.optInt("kdfIterations", -1)
        require(salt.size == PBKDF2_SALT_SIZE && wrappedKeyIv.size == GCM_IV_SIZE &&
            dataIv.size == GCM_IV_SIZE && iterations == PBKDF2_ITERATIONS) {
            "فراداده پشتیبان رمزنگاری‌شده معتبر نیست."
        }

        val wrappingKey = deriveWrappingKey(recoverySecret, salt)
        val dataKey = try {
            aesGcmDecrypt(wrappingKey, wrappedKeyIv, wrappedKey, WRAPPED_KEY_AAD)
        } finally {
            wrappingKey.fill(0)
        }

        return try {
            require(dataKey.size == DATA_KEY_SIZE) { "کلید پشتیبان معتبر نیست." }
            val plaintext = aesGcmDecrypt(dataKey, dataIv, ciphertext, PLAINTEXT_AAD)
            plaintext.toString(Charsets.UTF_8)
        } finally {
            dataKey.fill(0)
        }
    }

    private fun deriveWrappingKey(secret: ByteArray, salt: ByteArray): ByteArray {
        val password = Base64.encodeToString(secret, Base64.NO_WRAP)
        val passwordChars = password.toCharArray()
        val spec = PBEKeySpec(passwordChars, salt, PBKDF2_ITERATIONS, 256)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec)
                .encoded
        } finally {
            spec.clearPassword()
            passwordChars.fill(0)
        }
    }

    private fun aesGcmEncrypt(keyBytes: ByteArray, iv: ByteArray, plaintext: ByteArray, aad: ByteArray): ByteArray {
        val key = SecretKeySpec(keyBytes, "AES")
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        cipher.updateAAD(aad)
        return cipher.doFinal(plaintext)
    }

    private fun aesGcmDecrypt(keyBytes: ByteArray, iv: ByteArray, ciphertext: ByteArray, aad: ByteArray): ByteArray {
        val key = SecretKeySpec(keyBytes, "AES")
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        cipher.updateAAD(aad)
        return cipher.doFinal(ciphertext)
    }

    private fun decodeRequired(root: JSONObject, key: String): ByteArray {
        val value = root.optString(key, "")
        require(value.isNotBlank()) { "فراداده پشتیبان ناقص است." }
        return try {
            Base64.decode(value, Base64.NO_WRAP)
        } catch (_: IllegalArgumentException) {
            throw IllegalArgumentException("فراداده پشتیبان Base64 معتبر نیست.")
        }
    }

    private const val PBKDF2_ITERATIONS = 600_000
    private const val PBKDF2_SALT_SIZE = 16
    private const val GCM_IV_SIZE = 12
    private const val GCM_TAG_BITS = 128
    private const val DATA_KEY_SIZE = 32
    private const val RECOVERY_SECRET_SIZE = 32
    private val WRAPPED_KEY_AAD = "ghestyar-backup-wrapped-key-v1".toByteArray(Charsets.UTF_8)
    private val PLAINTEXT_AAD = "ghestyar-backup-data-v1".toByteArray(Charsets.UTF_8)
}
