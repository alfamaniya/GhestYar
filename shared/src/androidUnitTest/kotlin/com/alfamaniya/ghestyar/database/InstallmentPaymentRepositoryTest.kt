package com.alfamaniya.ghestyar.database

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.alfamaniya.ghestyar.data.repository.SqlDelightFinancialLedgerRepository
import com.alfamaniya.ghestyar.domain.repository.NewPayment
import com.alfamaniya.ghestyar.domain.repository.NewPaymentAllocation
import com.alfamaniya.ghestyar.domain.repository.NewInstallmentAllocationCorrection
import com.alfamaniya.ghestyar.domain.repository.NewInstallmentCharge
import com.alfamaniya.ghestyar.domain.repository.NewRefundReversal
import com.alfamaniya.ghestyar.domain.repository.NewUnallocatedRefund
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertNull
import kotlin.test.assertTrue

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

    @Test
    fun publicPaymentNormalizesValidJalaliDateAndRejectsInvalidDateWithoutWriting() {
        withDatabase { database ->
            val repository = SqlDelightFinancialLedgerRepository(database)

            repository.recordPayment(
                payment("public-persian-date", amount = 300L).copy(paymentDate = "۱۴۰۵-۰۱-۱۰")
            )
            assertEquals("1405/01/10", repository.getPayments().single().paymentDate)

            assertFails {
                repository.recordPayment(
                    payment("public-invalid-date", amount = 200L).copy(paymentDate = "1405/13/40")
                )
            }
            assertEquals(1L, database.financialLedgerQueries.selectPaymentCount().executeAsOne())
            assertEquals("1405/01/10", repository.getPayments().single().paymentDate)
        }
    }

    @Test
    fun installmentHistoryShowsAllocationsRefundsChargesAndVoidedPayments() {
        withDatabase { database ->
            seedPlanAndInstallment(database)
            val repository = SqlDelightFinancialLedgerRepository(database)
            repository.recordPaymentForInstallment(
                payment("history-payment", amount = 300L),
                allocation("history-allocation", "history-payment", amount = 300L)
            )
            repository.recordRefund(
                refund = NewUnallocatedRefund(
                    id = "history-refund",
                    paymentId = "history-payment",
                    amountMinor = 100L,
                    currencyCode = "IRR",
                    refundDate = "1405/01/11",
                    recordedAt = 3_000L,
                    referenceNumber = "REFUND-1",
                    reason = "بازگشت بخشی از وجه",
                    createdAt = 3_000L
                ),
                reversals = listOf(
                    NewRefundReversal(
                        id = "history-refund-reversal",
                        allocationId = "history-allocation",
                        amountMinor = 100L,
                        createdAt = 3_001L,
                        createdByDeviceId = "test-device"
                    )
                )
            )
            repository.addCharge(
                NewInstallmentCharge(
                    id = "history-charge",
                    planId = "plan-1",
                    installmentId = "installment-1",
                    type = "FEE",
                    effect = "ADD",
                    title = "کارمزد",
                    amountMinor = 50L,
                    effectiveDate = "1405/01/12",
                    description = "کارمزد ثبت‌شده",
                    createdAt = 4_000L,
                    modifiedAt = 4_000L
                )
            )
            repository.recordPayment(payment("voided-history-payment", amount = 50L))
            repository.allocatePayment(
                allocation("voided-history-allocation", "voided-history-payment", amount = 50L)
            )
            repository.voidPayment("voided-history-payment", "ثبت تکراری")

            val history = repository.getInstallmentHistory("installment-1")

            assertTrue(history.any { it.eventType == "ALLOCATION" && it.eventId == "history-allocation" &&
                it.remainingAmountMinor == 200L })
            assertTrue(history.any { it.eventType == "REFUND" && it.amountMinor == 100L &&
                it.referenceNumber == "REFUND-1" })
            assertTrue(history.any { it.eventType == "CHARGE" && it.eventId == "history-charge" })
            assertTrue(history.any { it.eventType == "ALLOCATION" && it.status == "VOIDED" &&
                it.description == "ثبت تکراری" })
        }
    }

    @Test
    fun installmentAllocationCanBeCorrectedOrReallocatedAtomically() {
        withDatabase { database ->
            seedPlanAndInstallment(database)
            database.planQueries.insertInstallment(
                "installment-2", "plan-1", 2L, "1405/02/10", 1_000L, 0L, null
            )
            val repository = SqlDelightFinancialLedgerRepository(database)
            repository.recordPayment(payment("correction-payment", amount = 300L))
            repository.allocatePayment(
                allocation("correction-source", "correction-payment", amount = 300L)
            )

            repository.correctInstallmentAllocation(
                NewInstallmentAllocationCorrection(
                    reversalId = "reallocation-reversal",
                    allocationId = "correction-source",
                    amountMinor = 120L,
                    reasonCode = "REALLOCATION",
                    targetInstallmentId = "installment-2",
                    replacementAllocationId = "replacement-allocation",
                    createdAt = 5_000L,
                    createdByDeviceId = "test-device"
                )
            )

            assertEquals(820L, database.financialLedgerQueries
                .selectInstallmentFinancialBalance("installment-1").executeAsOne())
            assertEquals(880L, database.financialLedgerQueries
                .selectInstallmentFinancialBalance("installment-2").executeAsOne())
            assertEquals(0L, database.financialLedgerQueries
                .selectPaymentUnallocatedBalance("correction-payment").executeAsOne())
            assertTrue(repository.getInstallmentHistory("installment-1")
                .any { it.eventType == "REALLOCATION" && it.amountMinor == 120L })
            assertTrue(repository.getInstallmentHistory("installment-2")
                .any { it.eventType == "ALLOCATION" && it.eventId == "replacement-allocation" })

            repository.correctInstallmentAllocation(
                NewInstallmentAllocationCorrection(
                    reversalId = "simple-correction-reversal",
                    allocationId = "correction-source",
                    amountMinor = 80L,
                    reasonCode = "CORRECTION",
                    targetInstallmentId = null,
                    replacementAllocationId = null,
                    createdAt = 5_100L,
                    createdByDeviceId = "test-device"
                )
            )

            assertEquals(900L, database.financialLedgerQueries
                .selectInstallmentFinancialBalance("installment-1").executeAsOne())
            assertEquals(80L, database.financialLedgerQueries
                .selectPaymentUnallocatedBalance("correction-payment").executeAsOne())
            assertTrue(repository.getInstallmentHistory("installment-1")
                .any { it.eventType == "CORRECTION" && it.amountMinor == 80L })
        }
    }

    @Test
    fun allocationCorrectionRejectsOverReversalAndCrossPlanTransfer() {
        withDatabase { database ->
            seedPlanAndInstallment(database)
            database.planQueries.insertInstallment(
                "installment-2", "plan-1", 2L, "1405/02/10", 1_000L, 0L, null
            )
            database.planQueries.insertPlan(
                "plan-2", "Other plan", null, null, "1405/01/01", null,
                "IRR", 1L, null, 0L
            )
            database.planQueries.insertInstallment(
                "other-installment", "plan-2", 1L, "1405/01/10", 1_000L, 0L, null
            )
            val repository = SqlDelightFinancialLedgerRepository(database)
            repository.recordPayment(payment("guarded-payment", amount = 200L))
            repository.allocatePayment(
                allocation("guarded-allocation", "guarded-payment", amount = 200L)
            )

            assertFails {
                repository.correctInstallmentAllocation(
                    NewInstallmentAllocationCorrection(
                        reversalId = "over-reversal",
                        allocationId = "guarded-allocation",
                        amountMinor = 201L,
                        reasonCode = "CORRECTION",
                        targetInstallmentId = null,
                        replacementAllocationId = null,
                        createdAt = 6_000L,
                        createdByDeviceId = "test-device"
                    )
                )
            }
            assertFails {
                repository.correctInstallmentAllocation(
                    NewInstallmentAllocationCorrection(
                        reversalId = "cross-plan-reversal",
                        allocationId = "guarded-allocation",
                        amountMinor = 100L,
                        reasonCode = "REALLOCATION",
                        targetInstallmentId = "other-installment",
                        replacementAllocationId = "cross-plan-replacement",
                        createdAt = 6_001L,
                        createdByDeviceId = "test-device"
                    )
                )
            }

            assertEquals(0L, database.financialLedgerQueries
                .selectPaymentAllocationReversalCount("guarded-payment").executeAsOne())
            assertEquals(800L, database.financialLedgerQueries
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