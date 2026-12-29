package com.alfamaniya.ghestyar.platform.security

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
 * Creates and protects an independent database key with a non-exportable Android Keystore key.
 *
 * This class is deliberately not connected to the production database yet. Database migration
 * and SQLCipher activation must be completed and verified before AndroidDatabase uses this key.
 */
class DatabaseKeyManager(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE
    )

    fun getOrCreateDatabaseKey(): ByteArray = synchronized(KEY_LOCK) {
        getOrCreateDatabaseKeyLocked()
    }

    private fun getOrCreateDatabaseKeyLocked(): ByteArray {
        val encodedIv = preferences.getString(KEY_IV, null)
        val encodedCiphertext = preferences.getString(KEY_CIPHERTEXT, null)

        if (encodedIv != null || encodedCiphertext != null) {
            check(!encodedIv.isNullOrBlank() && !encodedCiphertext.isNullOrBlank()) {
                "Database encryption key metadata is incomplete."
            }

            val keystoreKey = getExistingKeystoreKey()
                ?: error("Database encryption key is unavailable on this device.")

            return decryptDatabaseKey(
                keystoreKey = keystoreKey,
                iv = Base64.decode(encodedIv, Base64.NO_WRAP),
                ciphertext = Base64.decode(encodedCiphertext, Base64.NO_WRAP)
            )
        }

        // An orphaned alias can remain if the process stopped before preferences were committed.
        // No encrypted database is active at this stage, so it is safe to replace that alias.
        deleteKeystoreKey()

        val databaseKey = ByteArray(DATABASE_KEY_SIZE_BYTES).also(SecureRandom()::nextBytes)
        try {
            val keystoreKey = createKeystoreKey()
            val cipher = Cipher.getInstance(TRANSFORMATION).apply {
                init(Cipher.ENCRYPT_MODE, keystoreKey)
            }
            val encryptedKey = cipher.doFinal(databaseKey)

            val saved = preferences.edit()
                .putString(KEY_IV, Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
                .putString(KEY_CIPHERTEXT, Base64.encodeToString(encryptedKey, Base64.NO_WRAP))
                .commit()

            check(saved) { "Could not persist the protected database key." }
            return databaseKey
        } catch (failure: Exception) {
            databaseKey.fill(0)
            throw failure
        }
    }

    private fun decryptDatabaseKey(
        keystoreKey: SecretKey,
        iv: ByteArray,
        ciphertext: ByteArray
    ): ByteArray {
        require(iv.size == GCM_IV_SIZE_BYTES) { "Invalid database key metadata." }
        return Cipher.getInstance(TRANSFORMATION).run {
            init(Cipher.DECRYPT_MODE, keystoreKey, GCMParameterSpec(GCM_TAG_SIZE_BITS, iv))
            doFinal(ciphertext).also {
                check(it.size == DATABASE_KEY_SIZE_BYTES) {
                    it.fill(0)
                    "Invalid database key size."
                }
            }
        }
    }

    private fun createKeystoreKey(): SecretKey {
        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE
        )
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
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
        return (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)
    }

    private fun deleteKeystoreKey() {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        if (keyStore.containsAlias(KEY_ALIAS)) {
            keyStore.deleteEntry(KEY_ALIAS)
        }
    }

    private companion object {
        val KEY_LOCK = Any()
        const val PREFERENCES_NAME = "database_key_v1"
        const val KEY_IV = "wrapped_key_iv"
        const val KEY_CIPHERTEXT = "wrapped_key_ciphertext"
        const val KEY_ALIAS = "ghestyar_database_wrapping_key_v1"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val DATABASE_KEY_SIZE_BYTES = 32
        const val GCM_IV_SIZE_BYTES = 12
        const val GCM_TAG_SIZE_BITS = 128
    }
}
