package com.alfamaniya.ghestyar.database

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.alfamaniya.ghestyar.data.repository.SqlDelightFinancialLedgerRepository
import com.alfamaniya.ghestyar.domain.repository.NewInstallmentCharge
import com.alfamaniya.ghestyar.domain.repository.NewPayment
import com.alfamaniya.ghestyar.domain.repository.NewPaymentAllocation
import com.alfamaniya.ghestyar.domain.repository.NewUnallocatedRefund
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails

class FinancialRefundRepositoryTest {
    @Test
    fun recordsRefundFromUnallocatedBalanceAndExposesHistory() {
        withDatabase { database ->
            val repository = SqlDelightFinancialLedgerRepository(database)
            repository.recordPayment(
                NewPayment(
                    id = "payment",
                    amountMinor = 1_000L,
                    currencyCode = "IRR",
                    paymentDate = "1405/01/10",
                    recordedAt = 1_000L,
                    methodCode = null,
                    methodLabel = null,
                    transactionReference = null,
                    createdAt = 1_000L
                )
            )

            // Refunds without allocation reversals are valid only against unallocated money.
            repository.recordUnallocatedRefund(
                NewUnallocatedRefund(
                    id = "refund",
                    paymentId = "payment",
                    amountMinor = 300L,
                    currencyCode = "IRR",
                    refundDate = "1405/01/11",
                    recordedAt = 2_000L,
                    referenceNumber = "RF-01",
                    reason = "بازگشت وجه دریافت‌شده",
                    createdAt = 2_000L
                )
            )

            val payment = repository.getPayments().single()
            assertEquals(700L, payment.unallocatedAmountMinor)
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
            repository.recordPayment(
                NewPayment("payment", 500L, "IRR", null, 1_000L, null, null, null, 1_000L)
            )

            assertFails {
                repository.recordUnallocatedRefund(
                    NewUnallocatedRefund(
                        "too-large", "payment", 501L, "IRR", null,
                        2_000L, null, null, 2_000L
                    )
                )
            }

            assertEquals(500L, repository.getPayments().single().unallocatedAmountMinor)
            assertEquals(0, repository.getRefunds().size)
        }
    }

    @Test
    fun chargeHistoryAndAllocationUsePersistedOutstandingBalance() {
        withDatabase { database ->
            database.planQueries.insertPlan(
                "plan", "Test plan", null, null, "1405/01/01", null, "IRR", 1L, null, 0L
            )
            val repository = SqlDelightFinancialLedgerRepository(database)
            repository.addCharge(
                NewInstallmentCharge(
                    id = "charge", planId = "plan", installmentId = null,
                    type = "FEE", effect = "ADD", title = "هزینه خدمات",
                    amountMinor = 800L, effectiveDate = "1405/01/10",
                    description = null, createdAt = 1_000L, modifiedAt = 1_000L
                )
            )
            repository.recordPayment(
                NewPayment("payment", 500L, "IRR", null, 1_001L, null, null, null, 1_001L)
            )
            val charge = repository.getCharges().single()
            assertEquals("charge", charge.id)
            assertEquals(800L, charge.balanceMinor)
            repository.allocatePayment(
                NewPaymentAllocation("allocation", "payment", "plan", null, "charge", 500L, 1_002L)
            )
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
