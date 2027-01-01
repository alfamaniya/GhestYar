package com.alfamaniya.ghestyar.database

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class BackupRestoreGuardTest {
    @Test
    fun blocksRestoreWhenPaymentAllocationReferencesCurrentInstallment() {
        withDatabase { database ->
            seedPlanAndInstallment(database)
            insertConfirmedPayment(database)
            database.financialLedgerQueries.insertPaymentAllocation(
                "allocation", "payment", "plan", "installment", null, 100L, 1_000L
            )

            assertRestoreBlockedWithoutChangingExistingData(database)
        }
    }

    @Test
    fun blocksLegacyRestoreWhenOnlyUnallocatedPaymentExists() {
        withDatabase { database ->
            seedPlanAndInstallment(database)
            insertConfirmedPayment(database)

            assertRestoreBlockedWithoutChangingExistingData(database)
        }
    }

    @Test
    fun blocksRestoreWhenInstallmentChargeReferencesCurrentPlan() {
        withDatabase { database ->
            seedPlanAndInstallment(database)
            // Even a VOIDED charge retains its foreign-key dependency.
            database.financialLedgerQueries.insertInstallmentCharge(
                "charge", "plan", "installment", "FEE", "ADD", "Fee", 100L,
                "1405/01/10", "VOIDED", null, 1_000L, 1_000L
            )

            assertRestoreBlockedWithoutChangingExistingData(database)
        }
    }

    @Test
    fun blocksRestoreWhenLegacyPaymentStateReferencesCurrentInstallment() {
        withDatabase { database ->
            seedPlanAndInstallment(database)
            database.financialLedgerQueries.insertLegacyInstallmentPaymentState(
                "installment", 1L, "PENDING", null
            )

            assertRestoreBlockedWithoutChangingExistingData(database)
        }
    }

    @Test
    fun allowsRestoreWhenNoFinancialRowsExist() {
        withDatabase { database ->
            seedPlanAndInstallment(database)

            database.transaction {
                BackupRestoreGuard.requireSafe(database)
                database.planQueries.deleteAllInstallments()
                database.planQueries.deleteAllPlans()
                database.planQueries.insertPlan(
                    "imported-plan", "Imported plan", null, null,
                    "1405/02/01", null, "IRR", 1L, 100L, 0L
                )
            }

            assertEquals(
                "Imported plan",
                database.planQueries.selectPlans().executeAsList().single().title
            )
            assertTrue(
                database.planQueries.selectInstallmentsForPlan("imported-plan")
                    .executeAsList().isEmpty()
            )
        }
    }

    @Test
    fun restoreMarkerAllowsHistoricalAllocationThenReenablesNormalGuards() {
        withDatabase { database ->
            seedPlanAndInstallment(database)
            insertConfirmedPayment(database)

            database.transaction {
                database.backupRestoreQueries.beginBackupRestore()
                database.financialLedgerQueries.insertPaymentAllocation(
                    "allocation", "payment", "plan", "installment", null, 1_000L, 1_000L
                )
                database.financialLedgerQueries.insertPaymentAllocationReversal(
                    "reversal", "payment", "allocation", null, 400L,
                    "CORRECTION", 2_000L, "device"
                )
                database.backupRestoreQueries.endBackupRestore()
            }

            assertEquals(
                400L,
                database.financialLedgerQueries
                    .selectInstallmentFinancialBalance("installment").executeAsOne()
            )

            assertFailsWith<Exception> {
                database.financialLedgerQueries.insertPaymentAllocation(
                    "too-large", "payment", "plan", "installment", null, 500L, 3_000L
                )
            }
        }
    }

    private fun assertRestoreBlockedWithoutChangingExistingData(database: GhestYarDatabase) {
        val failure = assertFailsWith<BackupRestoreBlockedException> {
            database.transaction {
                // Inject a prior write to verify the exception aborts and rolls back
                // the whole transaction, not just the Plan/Installment delete.
                database.planQueries.updatePlanDetails(
                    "Temporary title",
                    null,
                    null,
                    "1405/01/01",
                    1L,
                    null,
                    null,
                    "plan"
                )
                BackupRestoreGuard.requireSafe(database)
                database.planQueries.deleteAllInstallments()
                database.planQueries.deleteAllPlans()
            }
        }

        assertTrue(failure.message.orEmpty().contains("هیچ داده‌ای تغییر نکرد"))
        assertEquals(
            "Existing plan",
            database.planQueries.selectPlans().executeAsList().single().title
        )
        assertEquals(
            1,
            database.planQueries.selectInstallmentsForPlan("plan").executeAsList().size
        )
    }

    private fun seedPlanAndInstallment(database: GhestYarDatabase) {
        database.planQueries.insertPlan(
            "plan", "Existing plan", null, null, "1405/01/01", null,
            "IRR", 1L, null, 0L
        )
        database.planQueries.insertInstallment(
            "installment", "plan", 1L, "1405/01/10", 1_000L, 0L, null
        )
    }

    private fun insertConfirmedPayment(database: GhestYarDatabase) {
        database.financialLedgerQueries.insertPayment(
            "payment", 1_000L, "IRR", null, 1_000L, null, null, null,
            "CONFIRMED", "MANUAL", null, null, null, 1_000L
        )
    }

    private fun withDatabase(block: (GhestYarDatabase) -> Unit) {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        try {
            driver.execute(null, "PRAGMA foreign_keys = ON", 0)
            GhestYarDatabase.Schema.create(driver)
            FinancialLedgerTriggerInstaller.install(driver)
            BackupRestoreTriggerInstaller.install(driver)
            block(GhestYarDatabase(driver))
        } finally {
            driver.close()
        }
    }
}
