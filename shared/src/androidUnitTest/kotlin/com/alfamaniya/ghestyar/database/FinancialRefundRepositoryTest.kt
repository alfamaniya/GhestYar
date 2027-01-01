// Allocated and unallocated refund scenarios are verified together in this suite.
// The mixed refund test confirms that allocation reversals and the refund row commit atomically.
// Reversal count assertions are scoped to the originating payment.
package com.alfamaniya.ghestyar.database

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.alfamaniya.ghestyar.data.repository.ConfirmedPaymentRefund
import com.alfamaniya.ghestyar.data.repository.SqlDelightFinancialLedgerRepository
import com.alfamaniya.ghestyar.data.repository.SqlDelightFinancialRefundRepository
import com.alfamaniya.ghestyar.domain.repository.NewInstallmentCharge
import com.alfamaniya.ghestyar.domain.repository.NewPayment
import com.alfamaniya.ghestyar.domain.repository.NewPaymentAllocation
import com.alfamaniya.ghestyar.domain.repository.NewRefundReversal
import com.alfamaniya.ghestyar.domain.repository.NewUnallocatedRefund
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails

class FinancialRefundRepositoryTest {
    @Test
    fun recordsRefundFromUnallocatedBalanceAndExposesHistory() {
        withDatabase { database ->
            val repository = SqlDelightFinancialLedgerRepository(database)
            repository.recordPayment(NewPayment("payment", 1_000L, "IRR", "1405/01/10", 1_000L, null, null, null, 1_000L))
            repository.recordUnallocatedRefund(
                NewUnallocatedRefund("refund", "payment", 300L, "IRR", "1405/01/11", 2_000L, "RF-01", "بازگشت وجه دریافت‌شده", 2_000L)
            )
            assertEquals(700L, repository.getPayments().single().unallocatedAmountMinor)
            val refund = repository.getRefunds().single()
            assertEquals("refund", refund.id)
            assertEquals("payment", refund.paymentId)
            assertEquals(300L, refund.amountMinor)
            assertEquals("CONFIRMED", refund.status)
            assertEquals("RF-01", refund.referenceNumber)
        }
    }

    @Test
    fun rejectsRefundAboveUnallocatedBalanceWithoutChangingLedger() {
        withDatabase { database ->
            val repository = SqlDelightFinancialLedgerRepository(database)
            repository.recordPayment(NewPayment("payment", 500L, "IRR", null, 1_000L, null, null, null, 1_000L))
            assertFails {
                repository.recordUnallocatedRefund(NewUnallocatedRefund("too-large", "payment", 501L, "IRR", null, 2_000L, null, null, 2_000L))
            }
            assertEquals(500L, repository.getPayments().single().unallocatedAmountMinor)
            assertEquals(0, repository.getRefunds().size)
        }
    }

    @Test
    fun recordsAllocatedAndUnallocatedRefundPartsAtomically() {
        withDatabase { database ->
            database.planQueries.insertPlan("plan", "Test plan", null, null, "1405/01/01", null, "IRR", 1L, null, 0L)
            database.planQueries.insertInstallment("installment", "plan", 1L, "1405/01/10", 800L, 0L, null)
            val repository = SqlDelightFinancialLedgerRepository(database)
            repository.recordPayment(NewPayment("payment", 1_000L, "IRR", null, 1_000L, null, null, null, 1_000L))
            repository.allocatePayment(NewPaymentAllocation("allocation", "payment", "plan", "installment", null, 800L, 1_100L))
            assertEquals(200L, repository.getPayments().single().unallocatedAmountMinor)
            assertEquals(800L, repository.getRefundableAllocations("payment").single().remainingAmountMinor)
            repository.recordRefund(
                NewUnallocatedRefund("refund", "payment", 500L, "IRR", null, 2_000L, null, "partial return", 2_000L),
                listOf(NewRefundReversal("reversal", "allocation", 400L, 2_000L, "device-local"))
            )
            assertEquals(100L, repository.getPayments().single().unallocatedAmountMinor)
            assertEquals(400L, repository.getRefundableAllocations("payment").single().remainingAmountMinor)
            assertEquals(500L, repository.getRefunds().single().amountMinor)
            assertEquals(1L, database.financialLedgerQueries.selectPaymentAllocationReversalCount("payment").executeAsOne())
        }
    }

    @Test
    fun failedAllocatedRefundDoesNotPersistRefundOrReversal() {
        withDatabase { database ->
            database.planQueries.insertPlan("plan", "Test plan", null, null, "1405/01/01", null, "IRR", 1L, null, 0L)
            database.planQueries.insertInstallment("installment", "plan", 1L, "1405/01/10", 800L, 0L, null)
            val repository = SqlDelightFinancialLedgerRepository(database)
            repository.recordPayment(NewPayment("payment", 1_000L, "IRR", null, 1_000L, null, null, null, 1_000L))
            repository.allocatePayment(NewPaymentAllocation("allocation", "payment", "plan", "installment", null, 800L, 1_100L))
            assertFails {
                repository.recordRefund(
                    NewUnallocatedRefund("bad-refund", "payment", 1_001L, "IRR", null, 2_000L, null, null, 2_000L),
                    listOf(NewRefundReversal("bad-reversal", "allocation", 800L, 2_000L, "device-local"))
                )
            }
            assertEquals(0, repository.getRefunds().size)
            assertEquals(0L, database.financialLedgerQueries.selectPaymentAllocationReversalCount("payment").executeAsOne())
            assertEquals(200L, repository.getPayments().single().unallocatedAmountMinor)
        }
    }

    @Test
    fun validRefundDatesAreNormalizedForAllocatedAndUnallocatedRefunds() {
        withDatabase { database ->
            database.planQueries.insertPlan("plan", "Test plan", null, null, "1405/01/01", null, "IRR", 1L, null, 0L)
            database.planQueries.insertInstallment("installment", "plan", 1L, "1405/01/10", 800L, 0L, null)
            val repository = SqlDelightFinancialLedgerRepository(database)

            repository.recordPayment(NewPayment("allocated-payment", 1_000L, "IRR", null, 1_000L, null, null, null, 1_000L))
            repository.allocatePayment(NewPaymentAllocation("allocated-payment-allocation", "allocated-payment", "plan", "installment", null, 500L, 1_100L))
            repository.recordRefund(
                NewUnallocatedRefund("allocated-refund", "allocated-payment", 100L, "IRR", "۱۴۰۵-۰۱-۱۲", 2_000L, null, null, 2_000L),
                listOf(NewRefundReversal("allocated-refund-reversal", "allocated-payment-allocation", 100L, 2_000L, "device-local"))
            )

            repository.recordPayment(NewPayment("free-payment", 1_000L, "IRR", null, 3_000L, null, null, null, 3_000L))
            repository.recordUnallocatedRefund(
                NewUnallocatedRefund("free-refund", "free-payment", 200L, "IRR", "١٤٠٥-٠١-١٣", 4_000L, null, null, 4_000L)
            )

            assertEquals("1405/01/12", repository.getRefunds().first { it.id == "allocated-refund" }.refundDate)
            assertEquals("1405/01/13", repository.getRefunds().first { it.id == "free-refund" }.refundDate)
        }
    }

    @Test
    fun invalidRefundDatesAreRejectedBeforeAnyRefundOrReversalIsWritten() {
        withDatabase { database ->
            database.planQueries.insertPlan("plan", "Test plan", null, null, "1405/01/01", null, "IRR", 1L, null, 0L)
            database.planQueries.insertInstallment("installment", "plan", 1L, "1405/01/10", 800L, 0L, null)
            val repository = SqlDelightFinancialLedgerRepository(database)
            repository.recordPayment(NewPayment("free-payment", 1_000L, "IRR", null, 1_000L, null, null, null, 1_000L))
            repository.recordPayment(NewPayment("allocated-payment", 1_000L, "IRR", null, 1_100L, null, null, null, 1_100L))
            repository.allocatePayment(NewPaymentAllocation("allocation", "allocated-payment", "plan", "installment", null, 500L, 1_200L))

            assertFails {
                repository.recordUnallocatedRefund(
                    NewUnallocatedRefund("invalid-free-refund", "free-payment", 200L, "IRR", "1405/13/40", 2_000L, null, null, 2_000L)
                )
            }
            assertFails {
                repository.recordRefund(
                    NewUnallocatedRefund("invalid-allocated-refund", "allocated-payment", 100L, "IRR", "1405/00/10", 2_100L, null, null, 2_100L),
                    listOf(NewRefundReversal("invalid-reversal", "allocation", 100L, 2_100L, "device-local"))
                )
            }

            assertEquals(0, repository.getRefunds().size)
            assertEquals(0L, database.financialLedgerQueries.selectPaymentAllocationReversalCount("allocated-payment").executeAsOne())
            assertEquals(1_000L, repository.getPayments().first { it.id == "free-payment" }.unallocatedAmountMinor)
            assertEquals(500L, repository.getRefundableAllocations("allocated-payment").single().remainingAmountMinor)
            assertEquals(500L, repository.getPayments().first { it.id == "allocated-payment" }.unallocatedAmountMinor)
        }
    }

    @Test
    fun standaloneRefundRepositoryNormalizesValidJalaliDate() {
        withDatabase { database ->
            val ledgerRepository = SqlDelightFinancialLedgerRepository(database)
            ledgerRepository.recordPayment(NewPayment("payment", 500L, "IRR", null, 1_000L, null, null, null, 1_000L))
            val refundRepository = SqlDelightFinancialRefundRepository(database)

            refundRepository.recordConfirmedRefund(
                ConfirmedPaymentRefund(
                    id = "standalone-refund",
                    paymentId = "payment",
                    amountMinor = 200L,
                    currencyCode = "IRR",
                    refundDate = "۱۴۰۵-۰۱-۱۴",
                    recordedAt = 2_000L,
                    referenceNumber = null,
                    reason = null,
                    createdAt = 2_000L
                ),
                emptyList()
            )

            assertEquals("1405/01/14", ledgerRepository.getRefunds().single().refundDate)
        }
    }

    @Test
    fun standaloneRefundRepositoryRejectsInvalidDateBeforeWriting() {
        withDatabase { database ->
            val ledgerRepository = SqlDelightFinancialLedgerRepository(database)
            ledgerRepository.recordPayment(NewPayment("payment", 500L, "IRR", null, 1_000L, null, null, null, 1_000L))
            val refundRepository = SqlDelightFinancialRefundRepository(database)

            assertFails {
                refundRepository.recordConfirmedRefund(
                    ConfirmedPaymentRefund(
                        id = "invalid-standalone-refund",
                        paymentId = "payment",
                        amountMinor = 200L,
                        currencyCode = "IRR",
                        refundDate = "1405/13/01",
                        recordedAt = 2_000L,
                        referenceNumber = null,
                        reason = null,
                        createdAt = 2_000L
                    ),
                    emptyList()
                )
            }

            assertEquals(0, ledgerRepository.getRefunds().size)
            assertEquals(500L, ledgerRepository.getPayments().single().unallocatedAmountMinor)
        }
    }

    @Test
    fun chargeHistoryAndAllocationUsePersistedOutstandingBalance() {
        withDatabase { database ->
            database.planQueries.insertPlan("plan", "Test plan", null, null, "1405/01/01", null, "IRR", 1L, null, 0L)
            val repository = SqlDelightFinancialLedgerRepository(database)
            repository.addCharge(NewInstallmentCharge("charge", "plan", null, "FEE", "ADD", "هزینه خدمات", 800L, "1405/01/10", null, 1_000L, 1_000L))
            repository.recordPayment(NewPayment("payment", 500L, "IRR", null, 1_001L, null, null, null, 1_001L))
            assertEquals(800L, repository.getCharges().single().balanceMinor)
            repository.allocatePayment(NewPaymentAllocation("allocation", "payment", "plan", null, "charge", 500L, 1_002L))
            assertEquals(300L, repository.getCharges().single().balanceMinor)
            assertEquals(0L, repository.getPayments().single().unallocatedAmountMinor)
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
}