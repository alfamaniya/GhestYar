package com.alfamaniya.ghestyar.backup

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Generates and protects the independent recovery secret used to encrypt backups.
 * The secret is wrapped by Android Keystore locally and is also represented as a
 * user-readable recovery code for restore on a new device.
 */
class BackupRecoveryManager(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun getOrCreateRecoveryCode(): String = synchronized(LOCK) {
        getOrCreateRecoveryCodeLocked()
    }

    fun getExistingRecoveryCode(): String? = synchronized(LOCK) {
        val secret = readProtectedSecret() ?: return null
        return try {
            encodeRecoveryCode(secret)
        } finally {
            secret.fill(0)
        }
    }

    fun getOrCreateRecoverySecret(): ByteArray = synchronized(LOCK) {
        val code = getOrCreateRecoveryCodeLocked()
        decodeRecoveryCode(code)
    }

    fun setRecoveryCode(code: String): ByteArray = synchronized(LOCK) {
        val secret = decodeRecoveryCode(code)
        try {
            persistProtectedSecret(secret)
            secret.copyOf()
        } finally {
            secret.fill(0)
        }
    }

    private fun getOrCreateRecoveryCodeLocked(): String {
        val existing = readProtectedSecret()
        if (existing != null) {
            try {
                return encodeRecoveryCode(existing)
            } finally {
                existing.fill(0)
            }
        }

        val secret = ByteArray(SECRET_SIZE).also(SecureRandom()::nextBytes)
        try {
            persistProtectedSecret(secret)
            return encodeRecoveryCode(secret)
        } finally {
            secret.fill(0)
        }
    }

    private fun persistProtectedSecret(secret: ByteArray) {
        val keystoreKey = getOrCreateKeystoreKey()
        val cipher = Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, keystoreKey) }
        val ciphertext = cipher.doFinal(secret)
        val saved = preferences.edit()
            .putString(KEY_IV, Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
            .putString(KEY_CIPHERTEXT, Base64.encodeToString(ciphertext, Base64.NO_WRAP))
            .commit()
        check(saved) { "Could not persist the protected backup recovery secret." }
    }

    private fun readProtectedSecret(): ByteArray? {
        val ivText = preferences.getString(KEY_IV, null)
        val ciphertextText = preferences.getString(KEY_CIPHERTEXT, null)
        if (ivText == null && ciphertextText == null) return null
        check(!ivText.isNullOrBlank() && !ciphertextText.isNullOrBlank()) {
            "Backup recovery secret metadata is incomplete."
        }

        val keystoreKey = getExistingKeystoreKey()
            ?: error("Backup recovery secret is unavailable on this device.")
        val iv = Base64.decode(ivText, Base64.NO_WRAP)
        val ciphertext = Base64.decode(ciphertextText, Base64.NO_WRAP)
        val secret = Cipher.getInstance(TRANSFORMATION).run {
            init(Cipher.DECRYPT_MODE, keystoreKey, GCMParameterSpec(GCM_TAG_BITS, iv))
            doFinal(ciphertext)
        }
        check(secret.size == SECRET_SIZE) {
            secret.fill(0)
            "Invalid backup recovery secret size."
        }
        return secret
    }

    private fun getOrCreateKeystoreKey(): SecretKey {
        getExistingKeystoreKey()?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }

    private fun getExistingKeystoreKey(): SecretKey? {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        return keyStore.getKey(KEY_ALIAS, null) as? SecretKey
    }

    fun decodeRecoveryCode(code: String): ByteArray {
        val compact = code.trim().uppercase().replace("-", "").replace(" ", "")
        require(compact.length == 52 && compact.all { it in 'A'..'Z' || it in '2'..'7' }) {
            "رمز بازیابی نامعتبر است."
        }

        val output = ByteArray(SECRET_SIZE)
        var buffer = 0
        var bits = 0
        var index = 0
        for (character in compact) {
            val value = when (character) {
                in 'A'..'Z' -> character - 'A'
                in '2'..'7' -> character - '2' + 26
                else -> error("رمز بازیابی نامعتبر است.")
            }
            buffer = (buffer shl 5) or value
            bits += 5
            if (bits >= 8) {
                bits -= 8
                if (index >= output.size) break
                output[index++] = ((buffer shr bits) and 0xff).toByte()
            }
        }
        require(index == SECRET_SIZE) {
            "رمز بازیابی نامعتبر است."
        }
        return output
    }

    private fun encodeRecoveryCode(secret: ByteArray): String {
        require(secret.size == SECRET_SIZE)
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"
        val encoded = buildString {
            var buffer = 0
            var bits = 0
            for (byte in secret) {
                buffer = (buffer shl 8) or (byte.toInt() and 0xff)
                bits += 8
                while (bits >= 5) {
                    bits -= 5
                    append(alphabet[(buffer shr bits) and 31])
                }
            }
            if (bits > 0) append(alphabet[(buffer shl (5 - bits)) and 31])
        }
        return encoded.chunked(4).joinToString("-")
    }

    private companion object {
        val LOCK = Any()
        const val PREFERENCES_NAME = "backup_recovery_v1"
        const val KEY_IV = "recovery_secret_iv"
        const val KEY_CIPHERTEXT = "recovery_secret_ciphertext"
        const val KEY_ALIAS = "ghestyar_backup_recovery_key_v1"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val SECRET_SIZE = 32
        const val GCM_TAG_BITS = 128
    }
}
