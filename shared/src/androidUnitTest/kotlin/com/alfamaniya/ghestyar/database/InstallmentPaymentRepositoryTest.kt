package com.alfamaniya.ghestyar.database

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.alfamaniya.ghestyar.data.repository.SqlDelightFinancialLedgerRepository
import com.alfamaniya.ghestyar.domain.repository.NewPayment
import com.alfamaniya.ghestyar.domain.repository.NewPaymentAllocation
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertNull

class InstallmentPaymentRepositoryTest {
    @Test
    fun recordsPaymentAndFullAllocationTogetherForSelectedInstallment() {
        withDatabase { database ->
            seedPlanAndInstallment(database)
            val repository = SqlDelightFinancialLedgerRepository(database)

            repository.recordPaymentForInstallment(
                payment = payment("payment-1", amount = 400L),
                allocation = allocation("allocation-1", "payment-1", amount = 400L)
            )

            assertEquals(1L, database.financialLedgerQueries.selectPaymentCount().executeAsOne())
            assertEquals(0L, database.financialLedgerQueries
                .selectPaymentUnallocatedBalance("payment-1").executeAsOne())
            assertEquals(600L, database.financialLedgerQueries
                .selectInstallmentFinancialBalance("installment-1").executeAsOne())
            assertEquals(0L, repository.getPayments().single().unallocatedAmountMinor)
            assertEquals("CARD", repository.getPayments().single().methodCode)
        }
    }

    @Test
    fun rejectsInstallmentPaymentAboveOutstandingBalanceBeforeWritingPayment() {
        withDatabase { database ->
            seedPlanAndInstallment(database)
            val repository = SqlDelightFinancialLedgerRepository(database)

            assertFails {
                repository.recordPaymentForInstallment(
                    payment = payment("too-large", amount = 1_001L),
                    allocation = allocation("too-large-allocation", "too-large", amount = 1_001L)
                )
            }

            assertEquals(0L, database.financialLedgerQueries.selectPaymentCount().executeAsOne())
            assertEquals(1_000L, database.financialLedgerQueries
                .selectInstallmentFinancialBalance("installment-1").executeAsOne())
        }
    }

    @Test
    fun rollsBackNewPaymentWhenAllocationInsertFails() {
        withDatabase { database ->
            seedPlanAndInstallment(database)
            val repository = SqlDelightFinancialLedgerRepository(database)
            repository.recordPayment(
                NewPayment(
                    id = "existing-payment",
                    amountMinor = 100L,
                    currencyCode = "IRR",
                    paymentDate = null,
                    recordedAt = 1_000L,
                    methodCode = null,
                    methodLabel = null,
                    transactionReference = null,
                    createdAt = 1_000L
                )
            )
            repository.allocatePayment(
                allocation("duplicate-allocation", "existing-payment", amount = 100L)
            )

            assertFails {
                repository.recordPaymentForInstallment(
                    payment = payment("must-rollback", amount = 200L),
                    allocation = allocation("duplicate-allocation", "must-rollback", amount = 200L)
                )
            }

            assertEquals(1L, database.financialLedgerQueries.selectPaymentCount().executeAsOne())
            assertNull(database.financialLedgerQueries
                .selectPaymentStatusForUpdate("must-rollback").executeAsOneOrNull())
            assertEquals(900L, database.financialLedgerQueries
                .selectInstallmentFinancialBalance("installment-1").executeAsOne())
        }
    }

    @Test
    fun rejectsMismatchedAllocationAmountCurrencyAndInvalidPaymentDate() {
        withDatabase { database ->
            seedPlanAndInstallment(database)
            val repository = SqlDelightFinancialLedgerRepository(database)

            assertFails {
                repository.recordPaymentForInstallment(
                    payment = payment("mismatch", amount = 200L),
                    allocation = allocation("mismatch-allocation", "mismatch", amount = 150L)
                )
            }
            assertFails {
                repository.recordPaymentForInstallment(
                    payment = payment("wrong-currency", amount = 200L).copy(currencyCode = "EUR"),
                    allocation = allocation("wrong-currency-allocation", "wrong-currency", amount = 200L)
                )
            }
            assertFails {
                repository.recordPaymentForInstallment(
                    payment = payment("invalid-date", amount = 200L).copy(paymentDate = "1405/13/40"),
                    allocation = allocation("invalid-date-allocation", "invalid-date", amount = 200L)
                )
            }

            assertEquals(0L, database.financialLedgerQueries.selectPaymentCount().executeAsOne())
            assertEquals(1_000L, database.financialLedgerQueries
                .selectInstallmentFinancialBalance("installment-1").executeAsOne())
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

    private fun seedPlanAndInstallment(database: GhestYarDatabase) {
        database.planQueries.insertPlan(
            "plan-1", "Test plan", null, null, "1405/01/01", null,
            "IRR", 1L, null, 0L
        )
        database.planQueries.insertInstallment(
            "installment-1", "plan-1", 1L, "1405/01/10", 1_000L, 0L, null
        )
    }

    private fun payment(id: String, amount: Long): NewPayment = NewPayment(
        id = id,
        amountMinor = amount,
        currencyCode = "IRR",
        paymentDate = "1405/01/10",
        recordedAt = 2_000L,
        methodCode = "CARD",
        methodLabel = "کارت‌به‌کارت",
        transactionReference = "REF-$id",
        createdAt = 2_000L
    )

    private fun allocation(id: String, paymentId: String, amount: Long) = NewPaymentAllocation(
        id = id,
        paymentId = paymentId,
        planId = "plan-1",
        installmentId = "installment-1",
        chargeId = null,
        amountMinor = amount,
        createdAt = 2_001L
    )
}
