package com.alfamaniya.ghestyar.platform.database

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.alfamaniya.ghestyar.database.GhestYarDatabase
import net.zetetic.database.sqlcipher.SQLiteDatabase as CipherSQLiteDatabase
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileInputStream
import java.security.SecureRandom

@RunWith(AndroidJUnit4::class)
class SqlCipherSchemaMigrationTest {
    private lateinit var context: Context
    private lateinit var databaseFile: File
    private lateinit var databaseKey: ByteArray

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        databaseFile = context.getDatabasePath(DATABASE_NAME)
        deleteDatabaseFiles(databaseFile)
        databaseKey = ByteArray(KEY_SIZE).also(SecureRandom()::nextBytes)
    }

    @After
    fun tearDown() {
        deleteDatabaseFiles(databaseFile)
        databaseKey.fill(0)
    }

    @Test
    fun encryptedVersionSixDatabaseMigratesToEightAndPreservesFinancialData() {
        createEncryptedCurrentVersionFixture()
        downgradeFixtureToVersionSix()

        assertFalse(
            "The fixture must be encrypted before migration.",
            readHeader(databaseFile).contentEquals(SQLITE_HEADER)
        )

        // Open through SQLDelight's Android driver without the trigger installer.
        // This isolates the real SQLDelight 6 -> 8 migration on SQLCipher storage.
        val migrationDriver = AndroidSqliteDriver(
            schema = GhestYarDatabase.Schema,
            context = context,
            name = DATABASE_NAME,
            factory = SupportOpenHelperFactory(databaseKey.copyOf()),
            callback = object : AndroidSqliteDriver.Callback(GhestYarDatabase.Schema) {
                override fun onConfigure(db: SupportSQLiteDatabase) {
                    db.setForeignKeyConstraintsEnabled(true)
                }
            }
        )
        try {
            // Force the helper to open and apply the pending schema migration.
            GhestYarDatabase(migrationDriver).planQueries.selectPlans().executeAsList()
        } finally {
            migrationDriver.close()
        }

        CipherSQLiteDatabase.openDatabase(
            databaseFile.absolutePath,
            databaseKey.copyOf(),
            null,
            CipherSQLiteDatabase.OPEN_READWRITE,
            null
        ).use { migrated ->
            assertEquals(8L, scalar(migrated, "PRAGMA user_version"))
            assertEquals(1L, scalar(migrated, "SELECT COUNT(*) FROM InstallmentPlan WHERE id = 'plan-1'"))
            assertEquals(1L, scalar(migrated, "SELECT COUNT(*) FROM Installment WHERE id = 'installment-1'"))
            assertEquals(4L, scalar(migrated, "SELECT COUNT(*) FROM Payment"))
            assertEquals(1L, scalar(migrated, "SELECT COUNT(*) FROM PaymentAllocation"))
            assertEquals(
                0L,
                scalar(
                    migrated,
                    "SELECT balanceMinor FROM InstallmentFinancialBalance WHERE installmentId = 'installment-1'"
                )
            )

            assertTriggerExists(migrated, "PaymentAllocation_validate_insert")
            assertTriggerExists(migrated, "InstallmentCharge_validate_insert")
            assertTriggerExists(migrated, "Installment_validate_financial_balance_update")
            assertTriggerExists(migrated, "Payment_prevent_reactivation")
            assertTriggerExists(migrated, "PaymentRefund_prevent_reactivation")
            assertTriggerExists(migrated, "InstallmentCharge_prevent_reactivation")

            assertRejected("Allocation beyond the migrated installment balance must fail.") {
                migrated.execSQL(
                    "INSERT INTO PaymentAllocation(id, paymentId, planId, installmentId, chargeId, allocatedAmountMinor, createdAt) " +
                        "VALUES ('over-allocation', 'payment-2', 'plan-1', 'installment-1', NULL, 1, 10)"
                )
            }
            assertRejected("A reduction that would make the migrated balance negative must fail.") {
                migrated.execSQL(
                    "INSERT INTO InstallmentCharge(id, planId, installmentId, type, effect, title, amountMinor, effectiveDate, status, createdAt, modifiedAt) " +
                        "VALUES ('over-reduction', 'plan-1', 'installment-1', 'DISCOUNT', 'REDUCE', 'Too much', 1, '1405/01/01', 'ACTIVE', 10, 10)"
                )
            }
            assertRejected("An installment amount below existing reductions and allocations must fail.") {
                migrated.execSQL(
                    "UPDATE Installment SET amountMinor = 999 WHERE id = 'installment-1'"
                )
            }
            assertRejected("A VOIDED payment must remain terminal.") {
                migrated.execSQL(
                    "UPDATE Payment SET status = 'CONFIRMED' WHERE id = 'voided-payment'"
                )
            }
            assertRejected("A VOIDED refund must remain terminal.") {
                migrated.execSQL(
                    "UPDATE PaymentRefund SET status = 'CONFIRMED' WHERE id = 'voided-refund'"
                )
            }
            assertRejected("A VOIDED charge must remain terminal.") {
                migrated.execSQL(
                    "UPDATE InstallmentCharge SET status = 'ACTIVE' WHERE id = 'voided-charge'"
                )
            }

            assertEquals(
                0L,
                scalar(
                    migrated,
                    "SELECT COUNT(*) FROM Installment WHERE id = 'installment-1' AND amountMinor <> 1000"
                )
            )
            migrated.rawQuery("PRAGMA foreign_key_check", null).use { cursor ->
                assertFalse("Foreign keys must remain valid after migration.", cursor.moveToFirst())
            }
            migrated.rawQuery("PRAGMA cipher_integrity_check", null).use { cursor ->
                assertFalse("SQLCipher page authentication must pass after migration.", cursor.moveToFirst())
            }
            assertEquals("ok", text(migrated, "PRAGMA integrity_check"))
            assertEquals(1L, scalar(migrated, "PRAGMA cipher_status"))
            assertTrue("The opened database must report a SQLCipher build.", text(migrated, "PRAGMA cipher_version").isNotBlank())
        }
    }

    private fun createEncryptedCurrentVersionFixture() {
        val driver = SqlCipherDriverFactory.create(context, DATABASE_NAME, databaseKey)
        try {
            val database = GhestYarDatabase(driver)
            database.planQueries.insertPlan(
                "plan-1", "Migration fixture", null, null,
                "1405/01/01", null, "IRR", 1L, null, 0L
            )
            database.planQueries.insertInstallment(
                "installment-1", "plan-1", 1L, "1405/01/10", 1_000L, 0L, null
            )
            database.financialLedgerQueries.insertPayment(
                "payment-1", 400L, "IRR", null, 1_000L, null, null, null,
                "CONFIRMED", "MANUAL", null, null, null, 1_000L
            )
            database.financialLedgerQueries.insertPayment(
                "payment-2", 700L, "IRR", null, 1_000L, null, null, null,
                "CONFIRMED", "MANUAL", null, null, null, 1_000L
            )
            database.financialLedgerQueries.insertPayment(
                "voided-payment", 100L, "IRR", null, 1_000L, null, null, null,
                "VOIDED", "MANUAL", "fixture", null, null, 1_000L
            )
            database.financialLedgerQueries.insertPayment(
                "refund-payment", 200L, "IRR", null, 1_000L, null, null, null,
                "CONFIRMED", "MANUAL", null, null, null, 1_000L
            )
            database.financialLedgerQueries.insertPaymentAllocation(
                "allocation-1", "payment-1", "plan-1", "installment-1", null, 400L, 1_000L
            )
            database.financialLedgerQueries.insertInstallmentCharge(
                "discount-1", "plan-1", "installment-1", "DISCOUNT", "REDUCE",
                "Existing discount", 600L, "1405/01/01", "ACTIVE", null, 1_000L, 1_000L
            )
            database.financialLedgerQueries.insertPaymentRefund(
                "voided-refund", "refund-payment", 50L, "IRR", null, 1_000L,
                null, "VOIDED", "fixture", 1_000L
            )
            database.financialLedgerQueries.insertInstallmentCharge(
                "voided-charge", "plan-1", null, "FEE", "ADD",
                "Voided fee", 25L, "1405/01/01", "VOIDED", null, 1_000L, 1_000L
            )
        } finally {
            driver.close()
        }
    }

    private fun downgradeFixtureToVersionSix() {
        CipherSQLiteDatabase.openDatabase(
            databaseFile.absolutePath,
            databaseKey.copyOf(),
            null,
            CipherSQLiteDatabase.OPEN_READWRITE,
            null
        ).use { database ->
            database.execSQL("DROP TRIGGER IF EXISTS PaymentAllocation_validate_insert")
            database.execSQL(
                """
                CREATE TRIGGER PaymentAllocation_validate_insert
                BEFORE INSERT ON PaymentAllocation
                BEGIN
                    SELECT CASE
                        WHEN NOT EXISTS (
                            SELECT 1
                            FROM Payment p
                            JOIN InstallmentPlan plan ON plan.id = NEW.planId
                            WHERE p.id = NEW.paymentId
                              AND p.status = 'CONFIRMED'
                              AND p.currencyCode = plan.currencyCode
                        )
                        THEN RAISE(ABORT, 'Payment must be confirmed and match plan currency')
                    END;

                    SELECT CASE
                        WHEN NEW.chargeId IS NOT NULL
                          AND NOT EXISTS (
                            SELECT 1
                            FROM InstallmentCharge c
                            WHERE c.id = NEW.chargeId
                              AND c.planId = NEW.planId
                              AND c.effect = 'ADD'
                              AND c.status = 'ACTIVE'
                        )
                        THEN RAISE(ABORT, 'Allocation target must be an active ADD charge')
                    END;

                    SELECT CASE
                        WHEN COALESCE((
                            SELECT SUM(a.netAllocationMinor)
                            FROM EffectivePaymentAllocation a
                            WHERE a.paymentId = NEW.paymentId
                        ), 0) + NEW.allocatedAmountMinor >
                        COALESCE((
                            SELECT p.amountMinor - COALESCE((
                                SELECT SUM(r.amountMinor)
                                FROM PaymentRefund r
                                WHERE r.paymentId = p.id AND r.status = 'CONFIRMED'
                            ), 0)
                            FROM Payment p
                            WHERE p.id = NEW.paymentId AND p.status = 'CONFIRMED'
                        ), 0)
                        THEN RAISE(ABORT, 'Allocation exceeds net confirmed payment')
                    END;
                END
                """.trimIndent()
            )

            database.execSQL("DROP TRIGGER IF EXISTS InstallmentCharge_validate_insert")
            database.execSQL(
                """
                CREATE TRIGGER InstallmentCharge_validate_insert
                BEFORE INSERT ON InstallmentCharge
                WHEN NEW.effect = 'REDUCE' AND NEW.status = 'ACTIVE'
                BEGIN
                    SELECT CASE
                        WHEN COALESCE((
                            SELECT SUM(c.amountMinor)
                            FROM InstallmentCharge c
                            WHERE c.installmentId = NEW.installmentId
                              AND c.effect = 'REDUCE'
                              AND c.status = 'ACTIVE'
                        ), 0) + NEW.amountMinor >
                        (SELECT i.amountMinor FROM Installment i WHERE i.id = NEW.installmentId)
                        THEN RAISE(ABORT, 'Active reductions exceed installment base amount')
                    END;
                END
                """.trimIndent()
            )

            listOf(
                "Installment_validate_financial_balance_update",
                "Payment_prevent_reactivation",
                "PaymentRefund_prevent_reactivation",
                "InstallmentCharge_prevent_reactivation"
            ).forEach { database.execSQL("DROP TRIGGER IF EXISTS $it") }

            database.execSQL("PRAGMA user_version = 6")
            assertEquals(6L, scalar(database, "PRAGMA user_version"))
        }
    }

    private fun assertTriggerExists(database: CipherSQLiteDatabase, name: String) {
        assertEquals(
            "Expected migration trigger $name to be installed.",
            1L,
            scalar(
                database,
                "SELECT COUNT(*) FROM sqlite_master WHERE type = 'trigger' AND name = '$name'"
            )
        )
    }

    private fun assertRejected(message: String, operation: () -> Unit) {
        try {
            operation()
            fail(message)
        } catch (_: Exception) {
            // Expected: the migrated SQLCipher trigger rejected the invalid write.
        }
    }

    private fun scalar(database: CipherSQLiteDatabase, query: String): Long =
        database.rawQuery(query, null).use { cursor ->
            check(cursor.moveToFirst())
            cursor.getLong(0)
        }

    private fun text(database: CipherSQLiteDatabase, query: String): String =
        database.rawQuery(query, null).use { cursor ->
            check(cursor.moveToFirst())
            cursor.getString(0)
        }

    private fun readHeader(file: File): ByteArray {
        val bytes = ByteArray(SQLITE_HEADER.size)
        FileInputStream(file).use { input ->
            var offset = 0
            while (offset < bytes.size) {
                val count = input.read(bytes, offset, bytes.size - offset)
                check(count > 0)
                offset += count
            }
        }
        return bytes
    }

    private fun deleteDatabaseFiles(file: File) {
        file.delete()
        File(file.parentFile, file.name + "-wal").delete()
        File(file.parentFile, file.name + "-shm").delete()
        File(file.parentFile, file.name + "-journal").delete()
    }

    private companion object {
        const val DATABASE_NAME = "sqlcipher-v6-to-v8-instrumentation.db"
        const val KEY_SIZE = 32
        val SQLITE_HEADER = "SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)
    }
}
