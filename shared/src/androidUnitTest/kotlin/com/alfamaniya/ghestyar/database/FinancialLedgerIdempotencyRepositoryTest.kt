package com.alfamaniya.ghestyar.database

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.alfamaniya.ghestyar.data.repository.ConfirmedPaymentRefund
import com.alfamaniya.ghestyar.data.repository.RefundAllocationReversal
import com.alfamaniya.ghestyar.data.repository.SqlDelightFinancialRefundRepository
import com.alfamaniya.ghestyar.data.repository.SqlDelightFinancialLedgerRepository
import com.alfamaniya.ghestyar.domain.repository.NewInstallmentAllocationCorrection
import com.alfamaniya.ghestyar.domain.repository.NewInstallmentCharge
import com.alfamaniya.ghestyar.domain.repository.NewPayment
import com.alfamaniya.ghestyar.domain.repository.NewPaymentAllocation
import com.alfamaniya.ghestyar.domain.repository.NewRefundReversal
import com.alfamaniya.ghestyar.domain.repository.NewUnallocatedRefund
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails

class FinancialLedgerIdempotencyRepositoryTest {
    @Test
    fun paymentReplayWithSameKeyAndPayloadDoesNotCreateSecondPayment() {
        withDatabase { database ->
            val repository = SqlDelightFinancialLedgerRepository(database)
            val request = payment("payment", 1_000L, "import:bank-x", "external-42")

            repository.recordPayment(request)
            repository.recordPayment(request)

            assertEquals(1, repository.getPayments().size)
            assertEquals("payment", repository.getPayments().single().id)
            assertEquals(1_000L, repository.getPayments().single().amountMinor)
        }
    }

    @Test
    fun paymentIdempotencyKeyRejectsDifferentPayloadOrDifferentPaymentId() {
        withDatabase { database ->
            val repository = SqlDelightFinancialLedgerRepository(database)
            repository.recordPayment(payment("payment", 1_000L, "import:bank-x", "external-42"))

            assertFails {
                repository.recordPayment(payment("payment", 1_001L, "import:bank-x", "external-42"))
            }
            assertFails {
                repository.recordPayment(payment("another-payment", 1_000L, "import:bank-x", "external-42"))
            }
            assertEquals(1, repository.getPayments().size)
        }
    }

    @Test
    fun paymentRequiresIdempotencyScopeAndKeyTogether() {
        withDatabase { database ->
            val repository = SqlDelightFinancialLedgerRepository(database)
            assertFails {
                repository.recordPayment(payment("payment", 1_000L, "import:bank-x", null))
            }
            assertFails {
                repository.recordPayment(payment("payment", 1_000L, null, "external-42"))
            }
            assertEquals(0, repository.getPayments().size)
        }
    }

    @Test
    fun installmentLinkedPaymentReplayDoesNotDuplicatePaymentOrAllocation() {
        withDatabase { database ->
            seedPlanAndInstallments(database)
            val repository = SqlDelightFinancialLedgerRepository(database)
            val payment = payment("linked-payment", 800L, "installment-ui", "request-01")
            val allocation = NewPaymentAllocation(
                id = "linked-allocation",
                paymentId = "linked-payment",
                planId = "plan",
                installmentId = "installment-1",
                chargeId = null,
                amountMinor = 800L,
                createdAt = 2_001L
            )

            repository.recordPaymentForInstallment(payment, allocation)
            repository.recordPaymentForInstallment(payment, allocation)

            assertEquals(1, repository.getPayments().size)
            assertEquals(
                1,
                repository.getInstallmentHistory("installment-1").count { it.eventType == "ALLOCATION" }
            )
            assertEquals(200L, repository.getInstallmentBalances("plan")
                .first { it.installmentId == "installment-1" }.balanceMinor)
        }
    }

    @Test
    fun paymentLinkedRetryRejectsChangedAllocationPayload() {
        withDatabase { database ->
            seedPlanAndInstallments(database)
            val repository = SqlDelightFinancialLedgerRepository(database)
            val payment = payment("linked-payment", 800L, "installment-ui", "request-02")
            val allocation = NewPaymentAllocation(
                "linked-allocation", "linked-payment", "plan", "installment-1",
                null, 800L, 2_001L
            )
            repository.recordPaymentForInstallment(payment, allocation)

            assertFails {
                repository.recordPaymentForInstallment(
                    payment,
                    allocation.copy(amountMinor = 700L)
                )
            }
            assertEquals(1, repository.getPayments().size)
            assertEquals(1, repository.getInstallmentHistory("installment-1")
                .count { it.eventType == "ALLOCATION" })
        }
    }

    @Test
    fun allocationReplayIsSuccessfulOnlyForIdenticalPayload() {
        withDatabase { database ->
            seedPlanAndInstallments(database)
            val repository = SqlDelightFinancialLedgerRepository(database)
            repository.recordPayment(payment("payment", 500L))
            val allocation = NewPaymentAllocation(
                "allocation", "payment", "plan", "installment-1", null, 300L, 2_001L
            )

            repository.allocatePayment(allocation)
            repository.allocatePayment(allocation)

            assertFails { repository.allocatePayment(allocation.copy(amountMinor = 301L)) }
            assertEquals(1, repository.getInstallmentHistory("installment-1")
                .count { it.eventType == "ALLOCATION" })
            assertEquals(200L, repository.getPayments().single().unallocatedAmountMinor)
        }
    }

    @Test
    fun unallocatedRefundReplayDoesNotReducePaymentTwice() {
        withDatabase { database ->
            val repository = SqlDelightFinancialLedgerRepository(database)
            repository.recordPayment(payment("payment", 1_000L))
            val refund = refund("refund", "payment", 200L)

            repository.recordUnallocatedRefund(refund)
            repository.recordUnallocatedRefund(refund)

            assertEquals(1, repository.getRefunds().size)
            assertEquals(800L, repository.getPayments().single().unallocatedAmountMinor)
            assertFails { repository.recordUnallocatedRefund(refund.copy(amountMinor = 201L)) }
        }
    }

    @Test
    fun mixedRefundReplayRequiresTheSameReversalSetAndDoesNotDuplicateRows() {
        withDatabase { database ->
            seedPlanAndInstallments(database)
            val repository = SqlDelightFinancialLedgerRepository(database)
            repository.recordPayment(payment("payment", 1_000L))
            repository.allocatePayment(
                NewPaymentAllocation("allocation", "payment", "plan", "installment-1", null, 700L, 2_001L)
            )
            val refund = refund("refund", "payment", 500L)
            val reversal = NewRefundReversal(
                "reversal", "allocation", 200L, 3_001L, "test-device"
            )

            repository.recordRefund(refund, listOf(reversal))
            repository.recordRefund(refund, listOf(reversal))

            assertEquals(1, repository.getRefunds().size)
            assertEquals(1L, database.financialLedgerQueries
                .selectPaymentAllocationReversalCount("payment").executeAsOne())
            assertEquals(300L, repository.getPayments().single().unallocatedAmountMinor)
            assertFails {
                repository.recordRefund(refund, listOf(reversal.copy(amountMinor = 199L)))
            }
        }
    }

    @Test
    fun chargeReplayDoesNotCreateSecondChargeAndConflictingPayloadIsRejected() {
        withDatabase { database ->
            seedPlanAndInstallments(database)
            val repository = SqlDelightFinancialLedgerRepository(database)
            val charge = NewInstallmentCharge(
                id = "charge", planId = "plan", installmentId = "installment-1",
                type = "FEE", effect = "ADD", title = "هزینه خدمات",
                amountMinor = 250L, effectiveDate = "1405/01/10",
                description = "one time", createdAt = 1_000L, modifiedAt = 1_000L
            )

            repository.addCharge(charge)
            repository.addCharge(charge)

            assertEquals(1, repository.getCharges().size)
            assertEquals(250L, repository.getCharges().single().balanceMinor)
            assertFails { repository.addCharge(charge.copy(amountMinor = 251L)) }
        }
    }

    @Test
    fun allocationCorrectionReplayDoesNotAppendSecondReversalOrReplacement() {
        withDatabase { database ->
            seedPlanAndInstallments(database)
            val repository = SqlDelightFinancialLedgerRepository(database)
            repository.recordPayment(payment("payment", 800L))
            repository.allocatePayment(
                NewPaymentAllocation("source-allocation", "payment", "plan", "installment-1", null, 500L, 2_001L)
            )
            repository.allocatePayment(
                NewPaymentAllocation("second-allocation", "payment", "plan", "installment-2", null, 300L, 2_002L)
            )
            val correction = NewInstallmentAllocationCorrection(
                reversalId = "reversal",
                allocationId = "source-allocation",
                amountMinor = 300L,
                reasonCode = "REALLOCATION",
                targetInstallmentId = "installment-2",
                replacementAllocationId = "replacement-allocation",
                createdAt = 3_001L,
                createdByDeviceId = "test-device"
            )

            repository.correctInstallmentAllocation(correction)
            repository.correctInstallmentAllocation(correction)

            assertEquals(1, repository.getInstallmentHistory("installment-1")
                .count { it.eventType == "REALLOCATION" })
            assertEquals(2, repository.getInstallmentHistory("installment-2")
                .count { it.eventType == "ALLOCATION" })
            assertEquals(200L, repository.getInstallmentBalances("plan")
                .first { it.installmentId == "installment-1" }.balanceMinor)
            assertEquals(700L, repository.getInstallmentBalances("plan")
                .first { it.installmentId == "installment-2" }.balanceMinor)
        }
    }

    @Test
    fun standaloneRefundRepositoryAcceptsIdenticalReplayOnly() {
        withDatabase { database ->
            val ledgerRepository = SqlDelightFinancialLedgerRepository(database)
            ledgerRepository.recordPayment(payment("payment", 1_000L))
            val repository = SqlDelightFinancialRefundRepository(database)
            val refund = ConfirmedPaymentRefund(
                id = "standalone-refund", paymentId = "payment", amountMinor = 200L,
                currencyCode = "IRR", refundDate = "1405/01/12", recordedAt = 3_000L,
                referenceNumber = "RF-1", reason = "test", createdAt = 3_000L
            )

            repository.recordConfirmedRefund(refund, emptyList())
            repository.recordConfirmedRefund(refund, emptyList())

            assertEquals(1, ledgerRepository.getRefunds().size)
            assertFails {
                repository.recordConfirmedRefund(refund.copy(amountMinor = 201L), emptyList())
            }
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

    private fun seedPlanAndInstallments(database: GhestYarDatabase) {
        database.planQueries.insertPlan(
            "plan", "Test plan", null, null, "1405/01/01", null,
            "IRR", 2L, null, 0L
        )
        database.planQueries.insertInstallment(
            "installment-1", "plan", 1L, "1405/01/10", 1_000L, 0L, null
        )
        database.planQueries.insertInstallment(
            "installment-2", "plan", 2L, "1405/02/10", 1_000L, 0L, null
        )
    }

    private fun payment(
        id: String,
        amount: Long,
        scope: String? = null,
        key: String? = null
    ) = NewPayment(
        id = id, amountMinor = amount, currencyCode = "IRR", paymentDate = null,
        recordedAt = 1_000L, methodCode = null, methodLabel = null,
        transactionReference = null, createdAt = 1_000L,
        idempotencyScope = scope, idempotencyKey = key
    )

    private fun refund(id: String, paymentId: String, amount: Long) = NewUnallocatedRefund(
        id = id, paymentId = paymentId, amountMinor = amount, currencyCode = "IRR",
        refundDate = null, recordedAt = 3_000L, referenceNumber = null,
        reason = "test", createdAt = 3_000L
    )
}
