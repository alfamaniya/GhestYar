package com.alfamaniya.ghestyar.backup

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.security.SecureRandom

@RunWith(AndroidJUnit4::class)
class BackupCryptoInstrumentedTest {
    private lateinit var recoveryManager: BackupRecoveryManager

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        context.getSharedPreferences("backup_recovery_v1", android.content.Context.MODE_PRIVATE).edit().clear().commit()
        recoveryManager = BackupRecoveryManager(context)
    }

    @Test
    fun encryptedBackupRoundTripsWithRecoveryCode() {
        val code = recoveryManager.getOrCreateRecoveryCode()
        val secret = recoveryManager.decodeRecoveryCode(code)
        val plaintext = "{\"plans\":[{\"title\":\"سرمایه‌آزمایشی\"}]}"

        val payload = try {
            BackupCrypto.encrypt(plaintext, secret)
        } finally {
            secret.fill(0)
        }

        val reopenedSecret = recoveryManager.getOrCreateRecoverySecret()
        val decrypted = try {
            BackupCrypto.decrypt(payload, reopenedSecret)
        } finally {
            reopenedSecret.fill(0)
        }

        assertEquals(plaintext, decrypted)
        assertTrue(payload.contains("ghestyar-encrypted-backup"))
        assertFalse(payload.contains("سرمایه‌آزمایشی"))
    }

    @Test
    fun wrongRecoveryCodeAndTamperedPayloadAreRejected() {
        val secret = ByteArray(32).also(SecureRandom()::nextBytes)
        val payload = try {
            BackupCrypto.encrypt("sensitive data", secret)
        } finally {
            secret.fill(0)
        }

        val wrongSecret = ByteArray(32).also(SecureRandom()::nextBytes)
        assertThrows(javax.crypto.AEADBadTagException::class.java) {
            try {
                BackupCrypto.decrypt(payload, wrongSecret)
            } finally {
                wrongSecret.fill(0)
            }
        }

        val tampered = payload.replaceFirst("\"ciphertext\":\"", "\"ciphertext\":\"A")
        assertThrows(Exception::class.java) {
            val validSecret = recoveryManager.getOrCreateRecoverySecret()
            try {
                BackupCrypto.decrypt(tampered, validSecret)
            } finally {
                validSecret.fill(0)
            }
        }
    }

    @Test
    fun recoveryCodeRoundTripsAndUses32Bytes() {
        val code = recoveryManager.getOrCreateRecoveryCode()
        val secret = try {
            recoveryManager.decodeRecoveryCode(code)
        } catch (failure: Exception) {
            throw AssertionError(failure)
        }
        try {
            assertEquals(32, secret.size)
            assertEquals(code, recoveryManager.getExistingRecoveryCode())
        } finally {
            secret.fill(0)
        }
    }
}
