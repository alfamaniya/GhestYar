package com.alfamaniya.ghestyar.database

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.alfamaniya.ghestyar.data.repository.SqlDelightFinancialLedgerRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertNull

class LegacyInstallmentPaymentReconciliationRepositoryTest {
    @Test
    fun confirmsLegacyMarkerOnlyAgainstExistingFullyAllocatedPayment() {
        withDatabase { database ->
            seedLegacyPaidInstallment(database)
            insertPayment(database, "real-payment", 1_000L)
            allocate(database, "real-allocation", "real-payment", 1_000L)

            val repository = SqlDelightFinancialLedgerRepository(database)
            val countBefore = database.financialLedgerQueries.selectPaymentCount().executeAsOne()
            assertEquals(0L, repository.getInstallmentBalances("plan").single().balanceMinor)

            repository.confirmLegacyInstallmentPaymentState("installment", "real-payment")

            val state = repository.getLegacyInstallmentPaymentStates("plan").single()
            assertEquals("CONFIRMED", state.resolutionStatus)
            assertEquals("real-payment", state.resolvedPaymentId)
            assertEquals(countBefore, database.financialLedgerQueries.selectPaymentCount().executeAsOne())
            assertEquals(0L, repository.getInstallmentBalances("plan").single().balanceMinor)
        }
    }

    @Test
    fun rejectsLegacyMarkerWithoutChangingPaymentsOrFinancialBalance() {
        withDatabase { database ->
            seedLegacyPaidInstallment(database)
            insertPayment(database, "unrelated-payment", 250L)
            val repository = SqlDelightFinancialLedgerRepository(database)
            val countBefore = database.financialLedgerQueries.selectPaymentCount().executeAsOne()
            val balanceBefore = repository.getInstallmentBalances("plan").single().balanceMinor

            repository.rejectLegacyInstallmentPaymentState("installment")

            val state = repository.getLegacyInstallmentPaymentStates("plan").single()
            assertEquals("REJECTED", state.resolutionStatus)
            assertNull(state.resolvedPaymentId)
            assertEquals(countBefore, database.financialLedgerQueries.selectPaymentCount().executeAsOne())
            assertEquals(balanceBefore, repository.getInstallmentBalances("plan").single().balanceMinor)
        }
    }

    @Test
    fun cannotConfirmWhenLedgerBalanceIsStillPositive() {
        withDatabase { database ->
            seedLegacyPaidInstallment(database)
            insertPayment(database, "partial-payment", 400L)
            allocate(database, "partial-allocation", "partial-payment", 400L)
            val repository = SqlDelightFinancialLedgerRepository(database)

            assertFails {
                repository.confirmLegacyInstallmentPaymentState("installment", "partial-payment")
            }

            val state = repository.getLegacyInstallmentPaymentStates("plan").single()
            assertEquals("PENDING", state.resolutionStatus)
            assertNull(state.resolvedPaymentId)
            assertEquals(600L, repository.getInstallmentBalances("plan").single().balanceMinor)
        }
    }

    @Test
    fun cannotConfirmUsingPaymentThatIsNotAllocatedToThisInstallment() {
        withDatabase { database ->
            seedLegacyPaidInstallment(database)
            insertPayment(database, "linked-payment", 1_000L)
            allocate(database, "linked-allocation", "linked-payment", 1_000L)
            insertPayment(database, "other-payment", 1_000L)
            val repository = SqlDelightFinancialLedgerRepository(database)

            assertEquals(0L, repository.getInstallmentBalances("plan").single().balanceMinor)
            assertFails {
                repository.confirmLegacyInstallmentPaymentState("installment", "other-payment")
            }

            assertEquals(
                "PENDING",
                repository.getLegacyInstallmentPaymentStates("plan").single().resolutionStatus
            )
            assertEquals(0L, repository.getInstallmentBalances("plan").single().balanceMinor)
        }
    }

    @Test
    fun resolvedLegacyMarkerCannotBeChangedAgain() {
        withDatabase { database ->
            seedLegacyPaidInstallment(database)
            val repository = SqlDelightFinancialLedgerRepository(database)

            repository.rejectLegacyInstallmentPaymentState("installment")

            assertFails {
                repository.rejectLegacyInstallmentPaymentState("installment")
            }
            assertFails {
                repository.confirmLegacyInstallmentPaymentState("installment", "missing-payment")
            }
            assertEquals(
                "REJECTED",
                repository.getLegacyInstallmentPaymentStates("plan").single().resolutionStatus
            )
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

    private fun seedLegacyPaidInstallment(database: GhestYarDatabase) {
        database.planQueries.insertPlan(
            "plan", "Legacy plan", null, null, "1405/01/01", null,
            "IRR", 1L, null, 0L
        )
        database.planQueries.insertInstallment(
            "installment", "plan", 1L, "1405/01/10", 1_000L, 1L, null
        )
        database.financialLedgerQueries.insertLegacyInstallmentPaymentState(
            "installment", 1L, "PENDING", null
        )
    }

    private fun insertPayment(database: GhestYarDatabase, id: String, amount: Long) {
        database.financialLedgerQueries.insertPayment(
            id, amount, "IRR", null, 1_000L, null, null, null,
            "CONFIRMED", "MANUAL", null, null, null, 1_000L
        )
    }

    private fun allocate(database: GhestYarDatabase, id: String, paymentId: String, amount: Long) {
        database.financialLedgerQueries.insertPaymentAllocation(
            id, paymentId, "plan", "installment", null, amount, 1_001L
        )
    }
}
