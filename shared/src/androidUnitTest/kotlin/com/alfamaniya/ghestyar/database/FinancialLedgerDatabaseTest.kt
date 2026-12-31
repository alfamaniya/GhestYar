package com.alfamaniya.ghestyar.database

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.alfamaniya.ghestyar.data.repository.ConfirmedPaymentRefund
import com.alfamaniya.ghestyar.data.repository.RefundAllocationReversal
import com.alfamaniya.ghestyar.data.repository.SqlDelightFinancialRefundRepository
import com.alfamaniya.ghestyar.data.repository.SqlDelightFinancialLedgerRepository
import com.alfamaniya.ghestyar.domain.repository.NewInstallmentCharge
import com.alfamaniya.ghestyar.domain.repository.NewPayment
import com.alfamaniya.ghestyar.domain.repository.NewPaymentAllocation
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
    fun completeSixteenInstallmentFixtureMatchesReferenceTotals() {
        withDatabase { database ->
            seedPlan(database, "PLAN01")
            val dueDates = listOf(
                "1405/01/10", "1405/02/10", "1405/03/10", "1405/04/10",
                "1405/05/10", "1405/06/10", "1405/07/10", "1405/08/10",
                "1405/09/10", "1405/10/10", "1405/11/10", "1405/12/10",
                "1406/01/10", "1406/02/10", "1406/03/10", "1406/04/10"
            )
            dueDates.forEachIndexed { index, dueDate ->
                val sequence = index + 1
                seedInstallment(
                    database = database,
                    id = "I%02d".format(sequence),
                    planId = "PLAN01",
                    amount = 10_000_000L,
                    sequence = sequence.toLong(),
                    dueDate = dueDate
                )
            }

            val payments = mapOf(
                "P01" to 10_000_000L, "P02" to 4_000_000L,
                "P03" to 6_000_000L, "P04" to 3_000_000L,
                "P05" to 15_000_000L, "P06" to 5_000_000L,
                "P07" to 8_000_000L, "P08" to 9_000_000L,
                "P09" to 12_000_000L, "P10" to 10_000_000L,
                "P11" to 10_000_000L, "P12" to 10_000_000L,
                "P13" to 10_000_000L, "P14" to 2_000_000L,
                "P15" to 4_000_000L
            )
            payments.forEach { (id, amount) -> insertPayment(database, id, amount) }

            insertCharge(database, "C06", "PLAN01", "I06", "LATE_FEE", "ADD", 1_000_000L)
            insertCharge(database, "C08", "PLAN01", "I08", "FEE", "ADD", 500_000L)
            insertCharge(database, "C09", "PLAN01", "I09", "DISCOUNT", "REDUCE", 1_000_000L)
            insertCharge(database, "C16", "PLAN01", "I16", "FEE", "ADD", 750_000L, "VOIDED")
            insertCharge(database, "C_PLAN", "PLAN01", null, "FEE", "ADD", 2_000_000L)

            allocate(database, "A01", "P01", "PLAN01", "I01", null, 10_000_000L)
            allocate(database, "A02", "P02", "PLAN01", "I02", null, 4_000_000L)
            allocate(database, "A03", "P03", "PLAN01", "I02", null, 6_000_000L)
            allocate(database, "A04", "P04", "PLAN01", "I03", null, 3_000_000L)
            allocate(database, "A05", "P05", "PLAN01", "I04", null, 10_000_000L)
            allocate(database, "A06", "P05", "PLAN01", "I05", null, 5_000_000L)
            allocate(database, "A07", "P06", "PLAN01", "I05", null, 5_000_000L)
            allocate(database, "A08", "P07", "PLAN01", "I08", null, 8_000_000L)
            allocate(database, "A09", "P08", "PLAN01", "I09", null, 9_000_000L)
            allocate(database, "A10", "P09", "PLAN01", "I10", null, 10_000_000L)
            allocate(database, "A11", "P10", "PLAN01", "I11", null, 10_000_000L)
            allocate(database, "A12", "P11", "PLAN01", "I12", null, 10_000_000L)
            allocate(database, "A13", "P12", "PLAN01", "I13", null, 10_000_000L)
            allocate(database, "A14", "P13", "PLAN01", "I14", null, 10_000_000L)
            allocate(database, "A15", "P14", "PLAN01", "I08", null, 2_000_000L)
            insertReversal(database, "RV04", "P14", "A15", null, 2_000_000L, "CORRECTION")
            allocate(database, "A16", "P14", "PLAN01", "I15", null, 2_000_000L)
            allocate(database, "A17", "P15", "PLAN01", null, "C_PLAN", 2_000_000L)
            allocate(database, "A18", "P15", "PLAN01", "I08", null, 2_000_000L)

            insertRefund(database, "R01", "P10", 4_000_000L, "CONFIRMED")
            insertRefund(database, "R02", "P11", 10_000_000L, "CONFIRMED")
            insertRefund(database, "R03", "P12", 5_000_000L, "VOIDED")
            insertRefund(database, "R04", "P09", 1_000_000L, "CONFIRMED")

            insertReversal(database, "RV01", "P10", "A11", "R01", 4_000_000L, "REFUND")
            insertReversal(database, "RV02", "P11", "A12", "R02", 10_000_000L, "REFUND")
            insertReversal(database, "RV03", "P12", "A13", "R03", 5_000_000L, "REFUND")

            database.financialLedgerQueries.updatePaymentStatus(
                "VOIDED", "fixture: deliberately voided payment", "P13"
            )

            assertEquals(
                70_500_000L,
                database.financialLedgerQueries.selectPlanFinancialBalance("PLAN01").executeAsOne()
            )
            assertEquals(
                1_000_000L,
                database.financialLedgerQueries.selectPaymentUnallocatedBalance("P09").executeAsOne()
            )
            assertEquals(
                "1405/10/10",
                database.financialLedgerQueries.selectInstallmentDueDate("I10").executeAsOne()
            )
            assertEquals(0L, database.financialLedgerQueries.selectInstallmentFinancialBalance("I01").executeAsOne())
            assertEquals(7_000_000L, database.financialLedgerQueries.selectInstallmentFinancialBalance("I03").executeAsOne())
            assertEquals(10_000_000L, database.financialLedgerQueries.selectInstallmentFinancialBalance("I06").executeAsOne())
            assertEquals(0L, database.financialLedgerQueries.selectInstallmentFinancialBalance("I08").executeAsOne())
            assertEquals(0L, database.financialLedgerQueries.selectInstallmentFinancialBalance("I09").executeAsOne())
            assertEquals(4_000_000L, database.financialLedgerQueries.selectInstallmentFinancialBalance("I11").executeAsOne())
            assertEquals(10_000_000L, database.financialLedgerQueries.selectInstallmentFinancialBalance("I12").executeAsOne())
            assertEquals(0L, database.financialLedgerQueries.selectInstallmentFinancialBalance("I13").executeAsOne())
            assertEquals(10_000_000L, database.financialLedgerQueries.selectInstallmentFinancialBalance("I14").executeAsOne())
            assertEquals(8_000_000L, database.financialLedgerQueries.selectInstallmentFinancialBalance("I15").executeAsOne())
            assertEquals(10_000_000L, database.financialLedgerQueries.selectInstallmentFinancialBalance("I16").executeAsOne())

            assertEquals(1_000_000L, database.financialLedgerQueries.selectChargeFinancialBalance("C06").executeAsOne())
            assertEquals(500_000L, database.financialLedgerQueries.selectChargeFinancialBalance("C08").executeAsOne())
            assertEquals(0L, database.financialLedgerQueries.selectChargeFinancialBalance("C_PLAN").executeAsOne())
            assertEquals(0L, database.financialLedgerQueries.selectChargeFinancialBalance("C16").executeAsOne())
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
    fun rejectsNonPositivePaymentAndAllocationAmounts() {
        withDatabase { database ->
            seedPlan(database, "plan")
            seedInstallment(database, "installment", "plan", 1_000L)
            assertFails { insertPayment(database, "zero-payment", 0L) }

            insertPayment(database, "payment", 1_000L)
            assertFails {
                allocate(database, "zero-allocation", "payment", "plan", "installment", null, 0L)
            }
            assertFails {
                allocate(database, "negative-allocation", "payment", "plan", "installment", null, -1L)
            }
        }
    }

    @Test
    fun rejectsNegativeInstallmentAmountAndDuplicateSequence() {
        withDatabase { database ->
            seedPlan(database, "plan")
            assertFails {
                seedInstallment(database, "negative", "plan", -1L, sequence = 1L)
            }
            seedInstallment(database, "first", "plan", 1_000L, sequence = 1L)
            assertFails {
                seedInstallment(database, "duplicate-sequence", "plan", 1_000L, sequence = 1L)
            }
        }
    }

    @Test
    fun rejectsAllocationWithBothOrNeitherDestination() {
        withDatabase { database ->
            seedPlan(database, "plan")
            seedInstallment(database, "installment", "plan", 1_000L)
            insertCharge(database, "charge", "plan", null, "FEE", "ADD", 100L)
            insertPayment(database, "payment", 1_000L)

            assertFails {
                allocate(database, "both-targets", "payment", "plan", "installment", "charge", 100L)
            }
            assertFails {
                allocate(database, "no-target", "payment", "plan", null, null, 100L)
            }
        }
    }

    @Test
    fun rejectsOverReversalRefundWithoutReferenceAndCrossPaymentRefundLink() {
        withDatabase { database ->
            seedPlan(database, "plan")
            seedInstallment(database, "installment", "plan", 1_000L)
            insertPayment(database, "payment-1", 1_000L)
            insertPayment(database, "payment-2", 1_000L)
            allocate(database, "allocation", "payment-1", "plan", "installment", null, 500L)
            insertRefund(database, "refund-of-payment-2", "payment-2", 300L, "CONFIRMED")

            assertFails {
                insertReversal(database, "too-large", "payment-1", "allocation", null, 501L, "CORRECTION")
            }
            assertFails {
                insertReversal(database, "refund-without-id", "payment-1", "allocation", null, 100L, "REFUND")
            }
            assertFails {
                insertReversal(
                    database, "cross-payment-refund", "payment-1",
                    "allocation", "refund-of-payment-2", 300L, "REFUND"
                )
            }
        }
    }

    @Test
    fun rejectsAllocationsBeyondInstallmentAndChargeOutstandingBalances() {
        withDatabase { database ->
            seedPlan(database, "plan")
            seedInstallment(database, "installment", "plan", 1_000L)
            insertCharge(database, "charge", "plan", "installment", "FEE", "ADD", 100L)
            insertPayment(database, "installment-payment", 2_000L)
            insertPayment(database, "charge-payment", 200L)

            allocate(database, "installment-allocation", "installment-payment", "plan", "installment", null, 1_000L)
            assertFails {
                allocate(database, "installment-over-allocation", "installment-payment", "plan", "installment", null, 1L)
            }

            allocate(database, "charge-allocation", "charge-payment", "plan", null, "charge", 100L)
            assertFails {
                allocate(database, "charge-over-allocation", "charge-payment", "plan", null, "charge", 1L)
            }

            assertEquals(0L, database.financialLedgerQueries
                .selectInstallmentFinancialBalance("installment").executeAsOne())
            assertEquals(0L, database.financialLedgerQueries
                .selectChargeFinancialBalance("charge").executeAsOne())
        }
    }

    @Test
    fun rejectsReductionAddedAfterPaymentWhenItWouldMakeBalanceNegative() {
        withDatabase { database ->
            seedPlan(database, "plan")
            seedInstallment(database, "installment", "plan", 1_000L)
            insertPayment(database, "payment", 500L)
            allocate(database, "allocation", "payment", "plan", "installment", null, 500L)

            assertFails {
                insertCharge(database, "over-discount", "plan", "installment", "DISCOUNT", "REDUCE", 501L)
            }

            insertCharge(database, "valid-discount", "plan", "installment", "DISCOUNT", "REDUCE", 500L)
            assertEquals(0L, database.financialLedgerQueries
                .selectInstallmentFinancialBalance("installment").executeAsOne())

            assertFails {
                database.planQueries.updateInstallmentAmount(499L, "installment")
            }
            database.planQueries.updateInstallmentAmount(1_000L, "installment")
        }
    }

    @Test
    fun voidedFinancialRecordsCannotBeReactivated() {
        withDatabase { database ->
            seedPlan(database, "plan")
            seedInstallment(database, "installment", "plan", 1_000L)

            insertPayment(database, "voided-payment", 1_000L)
            database.financialLedgerQueries.updatePaymentStatus(
                "VOIDED", "deliberately voided", "voided-payment"
            )
            assertFails {
                database.financialLedgerQueries.updatePaymentStatus(
                    "CONFIRMED", null, "voided-payment"
                )
            }

            insertPayment(database, "refund-payment", 1_000L)
            insertRefund(database, "voided-refund", "refund-payment", 300L, "VOIDED")
            assertFails {
                database.financialLedgerQueries.updatePaymentRefundStatus(
                    "CONFIRMED", "voided-refund"
                )
            }

            insertCharge(
                database, "voided-charge", "plan", "installment",
                "FEE", "ADD", 200L, "VOIDED"
            )
            assertFails {
                database.financialLedgerQueries.updateInstallmentChargeStatus(
                    "ACTIVE", 1_001L, "voided-charge"
                )
            }

            assertEquals(0L, database.financialLedgerQueries
                .selectChargeFinancialBalance("voided-charge").executeAsOne())
        }
    }

    @Test
    fun confirmedRefundAndAllocationReversalsCommitTogether() {
        withDatabase { database ->
            seedPlan(database, "plan")
            seedInstallment(database, "installment-1", "plan", 1_000L, sequence = 1L)
            seedInstallment(database, "installment-2", "plan", 1_000L, sequence = 2L)
            insertPayment(database, "payment", 1_000L)
            allocate(database, "allocation-1", "payment", "plan", "installment-1", null, 500L)
            allocate(database, "allocation-2", "payment", "plan", "installment-2", null, 500L)

            val repository = SqlDelightFinancialRefundRepository(database)
            repository.recordConfirmedRefund(
                refund = ConfirmedPaymentRefund(
                    id = "refund",
                    paymentId = "payment",
                    amountMinor = 600L,
                    currencyCode = "IRR",
                    refundDate = "1405/02/01",
                    recordedAt = 2_000L,
                    referenceNumber = null,
                    reason = "partial refund",
                    createdAt = 2_000L
                ),
                allocationReversals = listOf(
                    RefundAllocationReversal("reversal-1", "allocation-1", 400L, 2_001L, "test-device"),
                    RefundAllocationReversal("reversal-2", "allocation-2", 200L, 2_002L, "test-device")
                )
            )

            assertEquals(1L, database.financialLedgerQueries
                .selectPaymentRefundCount("payment").executeAsOne())
            assertEquals(2L, database.financialLedgerQueries
                .selectPaymentAllocationReversalCount("payment").executeAsOne())
            assertEquals(900L, database.financialLedgerQueries
                .selectInstallmentFinancialBalance("installment-1").executeAsOne())
            assertEquals(700L, database.financialLedgerQueries
                .selectInstallmentFinancialBalance("installment-2").executeAsOne())
        }
    }

    @Test
    fun failedRefundReversalRollsBackTheEntireTransaction() {
        withDatabase { database ->
            seedPlan(database, "plan")
            seedInstallment(database, "installment-1", "plan", 1_000L, sequence = 1L)
            seedInstallment(database, "installment-2", "plan", 1_000L, sequence = 2L)
            insertPayment(database, "payment", 1_000L)
            allocate(database, "allocation-1", "payment", "plan", "installment-1", null, 500L)
            allocate(database, "allocation-2", "payment", "plan", "installment-2", null, 500L)

            val repository = SqlDelightFinancialRefundRepository(database)
            assertFails {
                repository.recordConfirmedRefund(
                    refund = ConfirmedPaymentRefund(
                        id = "refund-that-must-rollback",
                        paymentId = "payment",
                        amountMinor = 600L,
                        currencyCode = "IRR",
                        refundDate = null,
                        recordedAt = 2_000L,
                        referenceNumber = null,
                        reason = "rollback test",
                        createdAt = 2_000L
                    ),
                    allocationReversals = listOf(
                        RefundAllocationReversal("valid-first", "allocation-1", 400L, 2_001L, "test-device"),
                        // Individually valid and within the refund amount, but together
                        // these reversals exceed the original 500-unit allocation.
                        RefundAllocationReversal("invalid-second", "allocation-1", 200L, 2_002L, "test-device")
                    )
                )
            }

            assertEquals(0L, database.financialLedgerQueries
                .selectPaymentRefundCount("payment").executeAsOne())
            assertEquals(0L, database.financialLedgerQueries
                .selectPaymentAllocationReversalCount("payment").executeAsOne())
            assertEquals(500L, database.financialLedgerQueries
                .selectInstallmentFinancialBalance("installment-1").executeAsOne())
            assertEquals(500L, database.financialLedgerQueries
                .selectInstallmentFinancialBalance("installment-2").executeAsOne())
            assertEquals(0L, database.financialLedgerQueries
                .selectPaymentUnallocatedBalance("payment").executeAsOne())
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

            // Migrations v6 -> v8 must install the tightened triggers too.
            insertPayment(database, "migration-payment", 1_001L)
            allocate(
                database, "migration-allocation", "migration-payment",
                "plan", "legacy-unpaid", null, 1_000L
            )
            assertFails {
                allocate(
                    database, "migration-over-allocation", "migration-payment",
                    "plan", "legacy-unpaid", null, 1L
                )
            }
        } finally {
            driver.close()
        }
    }


    @Test
    fun financialRepositoryRecordsPaymentAndAllocationAtomically() {
        withDatabase { database ->
            seedPlan(database, "plan")
            seedInstallment(database, "installment", "plan", 1_000L)
            val repository = SqlDelightFinancialLedgerRepository(database)

            repository.recordPayment(
                NewPayment("payment", 600L, "IRR", "1405/01/10", 1_000L, "CASH", "نقدی", null, 1_000L)
            )
            repository.allocatePayment(
                NewPaymentAllocation("allocation", "payment", "plan", "installment", null, 400L, 1_001L)
            )

            assertEquals(200L, database.financialLedgerQueries
                .selectPaymentUnallocatedBalance("payment").executeAsOne())
            assertEquals(600L, database.financialLedgerQueries
                .selectInstallmentFinancialBalance("installment").executeAsOne())
        }
    }

    @Test
    fun financialRepositoryRejectsOverAllocationAndNonConfirmedPayment() {
        withDatabase { database ->
            seedPlan(database, "plan")
            seedInstallment(database, "installment", "plan", 1_000L)
            val repository = SqlDelightFinancialLedgerRepository(database)
            repository.recordPayment(
                NewPayment("payment", 300L, "IRR", null, 1_000L, null, null, null, 1_000L)
            )

            assertFails {
                repository.allocatePayment(
                    NewPaymentAllocation("too-much", "payment", "plan", "installment", null, 301L, 1_001L)
                )
            }
            repository.voidPayment("payment", "ثبت اشتباه")
            assertFails {
                repository.allocatePayment(
                    NewPaymentAllocation("voided", "payment", "plan", "installment", null, 100L, 1_002L)
                )
            }
            assertEquals(1_000L, database.financialLedgerQueries
                .selectInstallmentFinancialBalance("installment").executeAsOne())
        }
    }

    @Test
    fun financialRepositoryAddsAndVoidsChargeWithoutDeletingHistory() {
        withDatabase { database ->
            seedPlan(database, "plan")
            seedInstallment(database, "installment", "plan", 1_000L)
            val repository = SqlDelightFinancialLedgerRepository(database)
            repository.addCharge(
                NewInstallmentCharge(
                    id = "fee",
                    planId = "plan",
                    installmentId = "installment",
                    type = "FEE",
                    effect = "ADD",
                    title = "هزینه",
                    amountMinor = 200L,
                    effectiveDate = "1405/01/10",
                    description = null,
                    createdAt = 1_000L,
                    modifiedAt = 1_000L
                )
            )
            assertEquals(200L, database.financialLedgerQueries
                .selectChargeFinancialBalance("fee").executeAsOne())
            assertEquals("هزینه", repository.getCharges().single().title)
            assertEquals("ACTIVE", repository.getCharges().single().status)

            repository.voidCharge("fee", 2_000L)
            assertEquals(0L, database.financialLedgerQueries
                .selectChargeFinancialBalance("fee").executeAsOne())
            assertEquals("VOIDED", repository.getCharges().single().status)
            assertFails { repository.voidCharge("fee", 3_000L) }
        }
    }


    @Test
    fun financialRepositoryReadModelsReflectPersistedBalances() {
        withDatabase { database ->
            seedPlan(database, "plan")
            seedInstallment(database, "installment", "plan", 1_000L)
            val repository = SqlDelightFinancialLedgerRepository(database)
            repository.recordPayment(
                NewPayment("payment", 700L, "IRR", "1405/01/10", 1_000L, null, null, null, 1_000L)
            )
            repository.allocatePayment(
                NewPaymentAllocation("allocation", "payment", "plan", "installment", null, 200L, 1_001L)
            )

            val payment = repository.getPayments().single()
            assertEquals("payment", payment.id)
            assertEquals(500L, payment.unallocatedAmountMinor)
            val balance = repository.getInstallmentBalances("plan").single()
            assertEquals("installment", balance.installmentId)
            assertEquals(800L, balance.balanceMinor)
            assertEquals(0, repository.getChargeBalances("plan").size)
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
        amount: Long,
        sequence: Long = 1L,
        dueDate: String = "1405/01/10"
    ) {
        database.planQueries.insertInstallment(
            id, planId, sequence, dueDate, amount, 0L, null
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
        amount: Long,
        status: String = "ACTIVE"
    ) {
        database.financialLedgerQueries.insertInstallmentCharge(
            id, planId, installmentId, type, effect, type, amount,
            "1405/01/10", status, null, 1_000L, 1_000L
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
