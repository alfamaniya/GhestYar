package com.alfamaniya.ghestyar.database

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertNotNull

class FinancialLedgerDatabaseTest {
    @Test
    fun activeDiscountAndAddChargeAreCalculatedSeparately() {
        withDatabase { database ->
            seedPlan(database, "plan")
            seedInstallment(database, "installment", "plan", 1_000L)

            insertCharge(database, "discount", "plan", "installment", "DISCOUNT", "REDUCE", 100L)
            insertCharge(database, "fee", "plan", "installment", "FEE", "ADD", 50L)

            insertPayment(database, "payment", 900L)
            allocate(database, "allocation", "payment", "plan", "installment", null, 900L)

            assertEquals(0L, database.financialLedgerQueries
                .selectInstallmentFinancialBalance("installment").executeAsOne())
            assertEquals(50L, database.financialLedgerQueries
                .selectChargeFinancialBalance("fee").executeAsOne())
            assertEquals(50L, database.financialLedgerQueries
                .selectPlanFinancialBalance("plan").executeAsOne())
        }
    }

    @Test
    fun twoPaymentsCanCompleteOneInstallment() {
        withDatabase { database ->
            seedPlan(database, "plan")
            seedInstallment(database, "installment", "plan", 1_000L)

            insertPayment(database, "first", 400L)
            insertPayment(database, "second", 600L)
            allocate(database, "a1", "first", "plan", "installment", null, 400L)
            allocate(database, "a2", "second", "plan", "installment", null, 600L)

            assertEquals(0L, database.financialLedgerQueries
                .selectInstallmentFinancialBalance("installment").executeAsOne())
        }
    }

    @Test
    fun partialRefundAndItsReversalRestoreInstallmentBalance() {
        withDatabase { database ->
            seedPlan(database, "plan")
            seedInstallment(database, "installment", "plan", 1_000L)
            insertPayment(database, "payment", 1_000L)
            allocate(database, "allocation", "payment", "plan", "installment", null, 1_000L)

            insertRefund(database, "refund", "payment", 400L, "CONFIRMED")
            insertReversal(database, "reversal", "payment", "allocation", "refund", 400L, "REFUND")

            assertEquals(400L, database.financialLedgerQueries
                .selectInstallmentFinancialBalance("installment").executeAsOne())
            assertEquals(0L, database.financialLedgerQueries
                .selectPaymentUnallocatedBalance("payment").executeAsOne())
        }
    }

    @Test
    fun reversalLinkedToVoidedRefundIsIgnored() {
        withDatabase { database ->
            seedPlan(database, "plan")
            seedInstallment(database, "installment", "plan", 1_000L)
            insertPayment(database, "payment", 1_000L)
            allocate(database, "allocation", "payment", "plan", "installment", null, 1_000L)

            insertRefund(database, "refund", "payment", 500L, "VOIDED")
            insertReversal(database, "reversal", "payment", "allocation", "refund", 500L, "REFUND")

            assertEquals(0L, database.financialLedgerQueries
                .selectInstallmentFinancialBalance("installment").executeAsOne())
        }
    }

    @Test
    fun voidedPaymentAllocationIsExcludedFromBalances() {
        withDatabase { database ->
            seedPlan(database, "plan")
            seedInstallment(database, "installment", "plan", 1_000L)
            insertPayment(database, "payment", 1_000L)
            allocate(database, "allocation", "payment", "plan", "installment", null, 1_000L)

            database.financialLedgerQueries.updatePaymentStatus("VOIDED", "entered by mistake", "payment")

            assertEquals(1_000L, database.financialLedgerQueries
                .selectInstallmentFinancialBalance("installment").executeAsOne())
        }
    }

    @Test
    fun unallocatedPaymentBalanceStaysOnPaymentAndDoesNotReducePlanDebt() {
        withDatabase { database ->
            seedPlan(database, "plan")
            seedInstallment(database, "installment", "plan", 1_000L)
            insertPayment(database, "payment", 1_200L)
            allocate(database, "allocation", "payment", "plan", "installment", null, 1_000L)

            assertEquals(200L, database.financialLedgerQueries
                .selectPaymentUnallocatedBalance("payment").executeAsOne())
            assertEquals(0L, database.financialLedgerQueries
                .selectPlanFinancialBalance("plan").executeAsOne())
        }
    }

    @Test
    fun onePaymentCanBeAllocatedAcrossPlansWithSameCurrency() {
        withDatabase { database ->
            seedPlan(database, "plan-1")
            seedPlan(database, "plan-2")
            seedInstallment(database, "installment-1", "plan-1", 400L)
            seedInstallment(database, "installment-2", "plan-2", 600L)
            insertPayment(database, "payment", 1_000L)
            allocate(database, "a1", "payment", "plan-1", "installment-1", null, 400L)
            allocate(database, "a2", "payment", "plan-2", "installment-2", null, 600L)

            assertEquals(0L, database.financialLedgerQueries
                .selectPlanFinancialBalance("plan-1").executeAsOne())
            assertEquals(0L, database.financialLedgerQueries
                .selectPlanFinancialBalance("plan-2").executeAsOne())
        }
    }

    @Test
    fun rejectsAllocationToInstallmentOwnedByAnotherPlan() {
        withDatabase { database ->
            seedPlan(database, "plan-1")
            seedPlan(database, "plan-2")
            seedInstallment(database, "installment", "plan-2", 1_000L)
            insertPayment(database, "payment", 1_000L)

            assertFails {
                allocate(database, "allocation", "payment", "plan-1", "installment", null, 1_000L)
            }
        }
    }

    @Test
    fun rejectsCurrencyMismatchAndOverAllocation() {
        withDatabase { database ->
            seedPlan(database, "rial-plan")
            seedPlan(database, "euro-plan", "EUR")
            seedInstallment(database, "rial-installment", "rial-plan", 1_000L)
            seedInstallment(database, "euro-installment", "euro-plan", 1_000L)
            insertPayment(database, "payment", 1_000L)

            assertFails {
                allocate(database, "wrong-currency", "payment", "euro-plan", "euro-installment", null, 1_000L)
            }
            allocate(database, "valid", "payment", "rial-plan", "rial-installment", null, 1_000L)
            assertFails {
                allocate(database, "too-much", "payment", "rial-plan", "rial-installment", null, 1L)
            }
        }
    }

    @Test
    fun rejectsDuplicateIdempotencyKeyAndOverDiscount() {
        withDatabase { database ->
            seedPlan(database, "plan")
            seedInstallment(database, "installment", "plan", 1_000L)
            insertPayment(database, "payment-1", 500L, "importer", "external-42")
            assertFails {
                insertPayment(database, "payment-2", 500L, "importer", "external-42")
            }

            insertCharge(database, "discount-1", "plan", "installment", "DISCOUNT", "REDUCE", 700L)
            assertFails {
                insertCharge(database, "discount-2", "plan", "installment", "WAIVER", "REDUCE", 400L)
            }
        }
    }

    @Test
    fun rejectsAllocationToReductionChargeAndRefundAbovePayment() {
        withDatabase { database ->
            seedPlan(database, "plan")
            seedInstallment(database, "installment", "plan", 1_000L)
            insertCharge(database, "discount", "plan", "installment", "DISCOUNT", "REDUCE", 100L)
            insertPayment(database, "payment", 1_000L)

            assertFails {
                allocate(database, "invalid-charge-allocation", "payment", "plan", null, "discount", 100L)
            }
            insertRefund(database, "refund-1", "payment", 700L, "CONFIRMED")
            assertFails {
                insertRefund(database, "refund-2", "payment", 400L, "CONFIRMED")
            }
        }
    }

    @Test
    fun financialHistoryPreventsPlanDeletion() {
        withDatabase { database ->
            seedPlan(database, "plan")
            seedInstallment(database, "installment", "plan", 1_000L)
            insertPayment(database, "payment", 1_000L)
            allocate(database, "allocation", "payment", "plan", "installment", null, 1_000L)

            assertFails { database.planQueries.deletePlan("plan") }
            assertNotNull(database.financialLedgerQueries
                .selectPlanFinancialBalance("plan").executeAsOne())
        }
    }

    @Test
    fun rejectsVoidingPaymentWhileConfirmedRefundExists() {
        withDatabase { database ->
            seedPlan(database, "plan")
            seedInstallment(database, "installment", "plan", 1_000L)
            insertPayment(database, "payment", 1_000L)
            insertRefund(database, "refund", "payment", 400L, "CONFIRMED")

            assertFails {
                database.financialLedgerQueries.updatePaymentStatus(
                    "VOIDED",
                    "cannot void while refund is confirmed",
                    "payment"
                )
            }
        }
    }

    @Test
    fun migrationPreservesLegacyPaidStateWithoutCreatingPayment() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        try {
            driver.execute(null, "PRAGMA foreign_keys = ON", 0)
            createVersionFiveSchema(driver)
            driver.execute(
                null,
                "INSERT INTO InstallmentPlan(id, title, firstDueDate, currencyCode) VALUES ('plan', 'Test', '1405/01/01', 'IRR')",
                0
            )
            driver.execute(
                null,
                "INSERT INTO Installment(id, planId, sequenceNumber, dueDate, amountMinor, isPaid) VALUES ('legacy-paid', 'plan', 1, '1405/01/10', 1000, 1)",
                0
            )
            driver.execute(
                null,
                "INSERT INTO Installment(id, planId, sequenceNumber, dueDate, amountMinor, isPaid) VALUES ('legacy-unpaid', 'plan', 2, '1405/02/10', 1000, 0)",
                0
            )

            GhestYarDatabase.Schema.migrate(driver, 5, GhestYarDatabase.Schema.version)

            val database = GhestYarDatabase(driver)
            val legacy = database.financialLedgerQueries
                .selectLegacyInstallmentPaymentState("legacy-paid").executeAsOne()
            assertEquals(1L, legacy.legacyIsPaid)
            assertEquals("PENDING", legacy.resolutionStatus)
            assertEquals(null, legacy.resolvedPaymentId)
            assertEquals(0L, database.financialLedgerQueries
                .selectPaymentCount().executeAsOne())
        } finally {
            driver.close()
        }
    }

    private fun withDatabase(block: (GhestYarDatabase) -> Unit) {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        try {
            driver.execute(null, "PRAGMA foreign_keys = ON", 0)
            GhestYarDatabase.Schema.create(driver)
            FinancialLedgerTriggerInstaller.install(driver)
            block(GhestYarDatabase(driver))
        } finally {
            driver.close()
        }
    }

    private fun seedPlan(
        database: GhestYarDatabase,
        id: String,
        currencyCode: String = "IRR"
    ) {
        database.planQueries.insertPlan(
            id, "Test plan", null, null, "1405/01/01", null,
            currencyCode, 1L, null, 0L
        )
    }

    private fun seedInstallment(
        database: GhestYarDatabase,
        id: String,
        planId: String,
        amount: Long
    ) {
        database.planQueries.insertInstallment(
            id, planId, 1L, "1405/01/10", amount, 0L, null
        )
    }

    private fun insertPayment(
        database: GhestYarDatabase,
        id: String,
        amount: Long,
        scope: String? = null,
        key: String? = null
    ) {
        database.financialLedgerQueries.insertPayment(
            id, amount, "IRR", null, 1_000L, null, null, null,
            "CONFIRMED", "MANUAL", null, scope, key, 1_000L
        )
    }

    private fun insertCharge(
        database: GhestYarDatabase,
        id: String,
        planId: String,
        installmentId: String?,
        type: String,
        effect: String,
        amount: Long
    ) {
        database.financialLedgerQueries.insertInstallmentCharge(
            id, planId, installmentId, type, effect, type, amount,
            "1405/01/10", "ACTIVE", null, 1_000L, 1_000L
        )
    }

    private fun allocate(
        database: GhestYarDatabase,
        id: String,
        paymentId: String,
        planId: String,
        installmentId: String?,
        chargeId: String?,
        amount: Long
    ) {
        database.financialLedgerQueries.insertPaymentAllocation(
            id, paymentId, planId, installmentId, chargeId, amount, 1_000L
        )
    }

    private fun insertRefund(
        database: GhestYarDatabase,
        id: String,
        paymentId: String,
        amount: Long,
        status: String
    ) {
        database.financialLedgerQueries.insertPaymentRefund(
            id, paymentId, amount, "IRR", null, 1_000L, null, status, null, 1_000L
        )
    }

    private fun insertReversal(
        database: GhestYarDatabase,
        id: String,
        paymentId: String,
        allocationId: String,
        refundId: String?,
        amount: Long,
        reason: String
    ) {
        database.financialLedgerQueries.insertPaymentAllocationReversal(
            id, paymentId, allocationId, refundId, amount, reason, 1_000L, "test-device"
        )
    }

    private fun createVersionFiveSchema(driver: JdbcSqliteDriver) {
        driver.execute(null, """
            CREATE TABLE InstallmentPlan (
                id TEXT NOT NULL PRIMARY KEY,
                title TEXT NOT NULL,
                bankName TEXT,
                accountIdentifier TEXT,
                firstDueDate TEXT NOT NULL,
                currencyCode TEXT NOT NULL,
                installmentCount INTEGER,
                defaultAmountMinor INTEGER,
                isArchived INTEGER NOT NULL DEFAULT 0,
                modifiedAt INTEGER NOT NULL DEFAULT 0,
                modifiedByDeviceId TEXT NOT NULL DEFAULT '',
                createdDate TEXT
            )
        """.trimIndent(), 0)
        driver.execute(null, """
            CREATE TABLE Installment (
                id TEXT NOT NULL PRIMARY KEY,
                planId TEXT NOT NULL REFERENCES InstallmentPlan(id) ON DELETE CASCADE,
                sequenceNumber INTEGER NOT NULL,
                dueDate TEXT NOT NULL,
                amountMinor INTEGER NOT NULL,
                isPaid INTEGER NOT NULL DEFAULT 0,
                modifiedAt INTEGER NOT NULL DEFAULT 0,
                modifiedByDeviceId TEXT NOT NULL DEFAULT '',
                description TEXT
            )
        """.trimIndent(), 0)
        driver.execute(null, """
            CREATE TABLE SyncOutbox (
                id TEXT NOT NULL PRIMARY KEY,
                entityType TEXT NOT NULL,
                entityId TEXT NOT NULL,
                parentId TEXT,
                operation TEXT NOT NULL,
                modifiedAt INTEGER NOT NULL,
                modifiedByDeviceId TEXT NOT NULL,
                createdAt INTEGER NOT NULL,
                attemptCount INTEGER NOT NULL DEFAULT 0,
                nextAttemptAt INTEGER,
                lastError TEXT
            )
        """.trimIndent(), 0)
        driver.execute(null, """
            CREATE TABLE SyncTombstone (
                entityType TEXT NOT NULL,
                entityId TEXT NOT NULL,
                parentId TEXT,
                deletedAt INTEGER NOT NULL,
                deletedByDeviceId TEXT NOT NULL,
                acknowledgedAt INTEGER,
                PRIMARY KEY(entityType, entityId)
            )
        """.trimIndent(), 0)
    }
}
