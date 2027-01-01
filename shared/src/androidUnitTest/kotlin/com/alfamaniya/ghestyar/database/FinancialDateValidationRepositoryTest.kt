package com.alfamaniya.ghestyar.database

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.alfamaniya.ghestyar.data.repository.ConfirmedPaymentRefund
import com.alfamaniya.ghestyar.data.repository.RefundAllocationReversal
import com.alfamaniya.ghestyar.data.repository.SqlDelightFinancialLedgerRepository
import com.alfamaniya.ghestyar.data.repository.SqlDelightFinancialRefundRepository
import com.alfamaniya.ghestyar.domain.repository.NewPayment
import com.alfamaniya.ghestyar.domain.repository.NewPaymentAllocation
import com.alfamaniya.ghestyar.domain.repository.NewRefundReversal
import com.alfamaniya.ghestyar.domain.repository.NewUnallocatedRefund
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertNull

class FinancialDateValidationRepositoryTest {
    @Test
    fun generalPaymentRejectsInvalidDateAndNormalizesPersianDigits() {
        withDatabase { database ->
            val repository = SqlDelightFinancialLedgerRepository(database)

            assertFails {
                repository.recordPayment(payment("invalid-payment", "1405/12/30"))
            }
            assertEquals(0L, database.financialLedgerQueries.selectPaymentCount().executeAsOne())

            repository.recordPayment(payment("valid-payment", " ۱۴۰۵-۰۱-۱۰ "))
            assertEquals("1405/01/10", repository.getPayments().single().paymentDate)

            repository.recordPayment(payment("empty-date-payment", "   "))
            assertNull(repository.getPayments().first { it.id == "empty-date-payment" }.paymentDate)
        }
    }

    @Test
    fun installmentPaymentNormalizesArabicDigitsBeforePersistence() {
        withDatabase { database ->
            seedPlanAndInstallment(database)
            val repository = SqlDelightFinancialLedgerRepository(database)

            repository.recordPaymentForInstallment(
                payment("installment-payment", "١٤٠٥-٠١-١١"),
                NewPaymentAllocation(
                    id = "installment-allocation",
                    paymentId = "installment-payment",
                    planId = "plan",
                    installmentId = "installment",
                    chargeId = null,
                    amountMinor = 250L,
                    createdAt = 2_001L
                )
            )

            assertEquals("1405/01/11", repository.getPayments().single().paymentDate)
        }
    }

    @Test
    fun unallocatedRefundRejectsInvalidDateAndNormalizesPersianDigits() {
        withDatabase { database ->
            val repository = SqlDelightFinancialLedgerRepository(database)
            repository.recordPayment(payment("refund-source", null, amount = 1_000L))

            assertFails {
                repository.recordUnallocatedRefund(
                    refund("invalid-unallocated-refund", "refund-source", "1405/13/01", 300L)
                )
            }
            assertEquals(0, repository.getRefunds().size)
            assertEquals(1_000L, repository.getPayments().single().unallocatedAmountMinor)

            repository.recordUnallocatedRefund(
                refund("valid-unallocated-refund", "refund-source", "۱۴۰۵-۰۱-۱۲", 300L)
            )
            assertEquals("1405/01/12", repository.getRefunds().single().refundDate)
        }
    }

    @Test
    fun allocatedRefundRejectsInvalidDateWithoutMutationAndNormalizesArabicDigits() {
        withDatabase { database ->
            seedPlanAndInstallment(database)
            val repository = SqlDelightFinancialLedgerRepository(database)
            repository.recordPayment(payment("allocated-refund-source", null, amount = 1_000L))
            repository.allocatePayment(
                NewPaymentAllocation(
                    id = "allocated-refund-allocation",
                    paymentId = "allocated-refund-source",
                    planId = "plan",
                    installmentId = "installment",
                    chargeId = null,
                    amountMinor = 800L,
                    createdAt = 2_001L
                )
            )
            val reversal = NewRefundReversal(
                id = "allocated-refund-reversal",
                allocationId = "allocated-refund-allocation",
                amountMinor = 400L,
                createdAt = 3_001L,
                createdByDeviceId = "test-device"
            )

            assertFails {
                repository.recordRefund(
                    refund("invalid-allocated-refund", "allocated-refund-source", "1405/02/31", 500L),
                    listOf(reversal)
                )
            }
            assertEquals(0, repository.getRefunds().size)
            assertEquals(0L, database.financialLedgerQueries
                .selectPaymentAllocationReversalCount("allocated-refund-source").executeAsOne())
            assertEquals(200L, repository.getPayments().single().unallocatedAmountMinor)

            repository.recordRefund(
                refund("valid-allocated-refund", "allocated-refund-source", "١٤٠٥-٠١-١٣", 500L),
                listOf(reversal.copy(id = "valid-allocated-refund-reversal", createdAt = 3_002L))
            )
            assertEquals("1405/01/13", repository.getRefunds().single().refundDate)
        }
    }

    @Test
    fun standaloneRefundRepositoryValidatesAndNormalizesRefundDate() {
        withDatabase { database ->
            val ledgerRepository = SqlDelightFinancialLedgerRepository(database)
            ledgerRepository.recordPayment(payment("standalone-refund-source", null, amount = 1_000L))
            val repository = SqlDelightFinancialRefundRepository(database)

            assertFails {
                repository.recordConfirmedRefund(
                    ConfirmedPaymentRefund(
                        id = "invalid-standalone-refund",
                        paymentId = "standalone-refund-source",
                        amountMinor = 100L,
                        currencyCode = "IRR",
                        refundDate = "1405/00/10",
                        recordedAt = 3_000L,
                        referenceNumber = null,
                        reason = null,
                        createdAt = 3_000L
                    ),
                    emptyList()
                )
            }
            assertEquals(0, ledgerRepository.getRefunds().size)

            repository.recordConfirmedRefund(
                ConfirmedPaymentRefund(
                    id = "valid-standalone-refund",
                    paymentId = "standalone-refund-source",
                    amountMinor = 100L,
                    currencyCode = "IRR",
                    refundDate = " ۱۴۰۵-۰۱-۱۴ ",
                    recordedAt = 3_001L,
                    referenceNumber = null,
                    reason = null,
                    createdAt = 3_001L
                ),
                listOf(
                    RefundAllocationReversal(
                        id = "standalone-reversal",
                        paymentAllocationId = "not-used-for-unallocated-refund",
                        amountMinor = 100L,
                        createdAt = 3_001L,
                        createdByDeviceId = "test-device"
                    )
                )
            )
            assertEquals("1405/01/14", ledgerRepository.getRefunds().single().refundDate)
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
            "plan", "Test plan", null, null, "1405/01/01", null,
            "IRR", 1L, null, 0L
        )
        database.planQueries.insertInstallment(
            "installment", "plan", 1L, "1405/01/10", 1_000L, 0L, null
        )
    }

    private fun payment(id: String, date: String?, amount: Long = 250L) = NewPayment(
        id = id,
        amountMinor = amount,
        currencyCode = "IRR",
        paymentDate = date,
        recordedAt = 2_000L,
        methodCode = null,
        methodLabel = null,
        transactionReference = null,
        createdAt = 2_000L
    )

    private fun refund(id: String, paymentId: String, date: String?, amount: Long) = NewUnallocatedRefund(
        id = id,
        paymentId = paymentId,
        amountMinor = amount,
        currencyCode = "IRR",
        refundDate = date,
        recordedAt = 3_000L,
        referenceNumber = null,
        reason = "test refund",
        createdAt = 3_000L
    )
}
