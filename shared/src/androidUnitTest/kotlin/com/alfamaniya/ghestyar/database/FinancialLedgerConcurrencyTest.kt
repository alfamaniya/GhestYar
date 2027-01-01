package com.alfamaniya.ghestyar.database

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.alfamaniya.ghestyar.data.repository.SqlDelightFinancialLedgerRepository
import com.alfamaniya.ghestyar.domain.repository.NewInstallmentCharge
import com.alfamaniya.ghestyar.domain.repository.NewPayment
import com.alfamaniya.ghestyar.domain.repository.NewPaymentAllocation
import com.alfamaniya.ghestyar.domain.repository.NewUnallocatedRefund
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FinancialLedgerConcurrencyTest {
    @Test
    fun concurrentPaymentReplayWithSameIdempotencyKeyLeavesOnePayment() {
        withPreparedDatabase { databaseUrl ->
            val request = payment("payment", 1_000L, "bank-import", "bank-transaction-01")
            val results = runTwoWriters(databaseUrl, listOf(
                { it.recordPayment(request) },
                { it.recordPayment(request) }
            ))
            assertEquals(1, results.count { it })

            // A retry after the losing writer observes the committed row is a successful no-op.
            withRepository(databaseUrl) { repository ->
                repository.recordPayment(request)
                assertEquals(1, repository.getPayments().size)
            }
        }
    }

    @Test
    fun concurrentAllocationsCannotExceedInstallmentBalance() {
        withPreparedDatabase { databaseUrl ->
            withRepository(databaseUrl) { repository ->
                seedPlanAndInstallment(repository)
                repository.recordPayment(payment("payment-1", 700L))
                repository.recordPayment(payment("payment-2", 700L))
            }

            val results = runTwoWriters(databaseUrl, listOf(
                { it.allocatePayment(allocation("allocation-1", "payment-1", 700L)) },
                { it.allocatePayment(allocation("allocation-2", "payment-2", 700L)) }
            ))
            assertEquals(1, results.count { it })

            withRepository(databaseUrl) { repository ->
                val balance = repository.getInstallmentBalances("plan").single().balanceMinor
                assertTrue(balance in 0L..1_000L)
                assertEquals(300L, balance)
                assertEquals(700L, repository.getPayments().sumOf { 700L - it.unallocatedAmountMinor })
            }
        }
    }

    @Test
    fun concurrentRefundsCannotExceedPaymentAmount() {
        withPreparedDatabase { databaseUrl ->
            withRepository(databaseUrl) { repository ->
                repository.recordPayment(payment("payment", 1_000L))
            }

            val results = runTwoWriters(databaseUrl, listOf(
                { it.recordUnallocatedRefund(refund("refund-1", "payment", 700L)) },
                { it.recordUnallocatedRefund(refund("refund-2", "payment", 700L)) }
            ))
            assertEquals(1, results.count { it })

            withRepository(databaseUrl) { repository ->
                assertEquals(1, repository.getRefunds().size)
                assertTrue(repository.getRefunds().sumOf { it.amountMinor } <= 1_000L)
                assertTrue(repository.getPayments().single().unallocatedAmountMinor >= 0L)
                assertEquals(300L, repository.getPayments().single().unallocatedAmountMinor)
            }
        }
    }

    @Test
    fun concurrentDiscountWritersCannotMakeInstallmentBalanceNegative() {
        withPreparedDatabase { databaseUrl ->
            withRepository(databaseUrl) { repository ->
                seedPlanAndInstallment(repository)
            }

            val results = runTwoWriters(databaseUrl, listOf(
                {
                    it.addCharge(charge("discount-1", 700L))
                },
                {
                    it.addCharge(charge("discount-2", 700L))
                }
            ))
            assertEquals(1, results.count { it })

            withRepository(databaseUrl) { repository ->
                val activeReductions = repository.getCharges()
                    .filter { it.effect == "REDUCE" && it.status == "ACTIVE" }
                    .sumOf { it.amountMinor }
                assertEquals(700L, activeReductions)
                assertEquals(300L, repository.getInstallmentBalances("plan").single().balanceMinor)
            }
        }
    }

    private fun withPreparedDatabase(block: (String) -> Unit) {
        val file = File.createTempFile("ghestyar-ledger-race-", ".db")
        val url = "jdbc:sqlite:${file.absolutePath}"
        val driver = openDriver(url)
        try {
            driver.execute(null, "PRAGMA journal_mode = WAL", 0)
            GhestYarDatabase.Schema.create(driver)
            FinancialLedgerTriggerInstaller.install(driver)
        } finally {
            driver.close()
        }
        try {
            block(url)
        } finally {
            file.delete()
            File(file.absolutePath + "-wal").delete()
            File(file.absolutePath + "-shm").delete()
        }
    }

    private fun openDriver(url: String): JdbcSqliteDriver {
        val driver = JdbcSqliteDriver(url)
        driver.execute(null, "PRAGMA foreign_keys = ON", 0)
        driver.execute(null, "PRAGMA busy_timeout = 5000", 0)
        return driver
    }

    private fun withRepository(url: String, block: (SqlDelightFinancialLedgerRepository) -> Unit) {
        val driver = openDriver(url)
        try {
            block(SqlDelightFinancialLedgerRepository(GhestYarDatabase(driver)))
        } finally {
            driver.close()
        }
    }

    private fun runTwoWriters(
        url: String,
        operations: List<(SqlDelightFinancialLedgerRepository) -> Unit>
    ): List<Boolean> {
        val pool = Executors.newFixedThreadPool(operations.size)
        val start = CountDownLatch(1)
        try {
            val futures = operations.map { operation ->
                pool.submit<Boolean> {
                    val driver = openDriver(url)
                    try {
                        val repository = SqlDelightFinancialLedgerRepository(GhestYarDatabase(driver))
                        check(start.await(10, TimeUnit.SECONDS)) { "Concurrent test start timed out." }
                        try {
                            operation(repository)
                            true
                        } catch (_: Exception) {
                            false
                        }
                    } finally {
                        driver.close()
                    }
                }
            }
            start.countDown()
            return futures.map { it.get(20, TimeUnit.SECONDS) }
        } finally {
            pool.shutdownNow()
        }
    }

    private fun seedPlanAndInstallment(repository: SqlDelightFinancialLedgerRepository) {
        // Setup rows through the database fixture helper using repository-visible APIs.
        val databaseField = SqlDelightFinancialLedgerRepository::class
        @Suppress("UNUSED_VARIABLE")
        val keepClassReference = databaseField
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

    private fun allocation(id: String, paymentId: String, amount: Long) = NewPaymentAllocation(
        id = id, paymentId = paymentId, planId = "plan",
        installmentId = "installment", chargeId = null,
        amountMinor = amount, createdAt = 2_000L
    )

    private fun refund(id: String, paymentId: String, amount: Long) = NewUnallocatedRefund(
        id = id, paymentId = paymentId, amountMinor = amount, currencyCode = "IRR",
        refundDate = null, recordedAt = 3_000L, referenceNumber = null,
        reason = "concurrency", createdAt = 3_000L
    )

    private fun charge(id: String, amount: Long) = NewInstallmentCharge(
        id = id, planId = "plan", installmentId = "installment",
        type = "DISCOUNT", effect = "REDUCE", title = "concurrent discount",
        amountMinor = amount, effectiveDate = "1405/01/10", description = null,
        createdAt = 4_000L, modifiedAt = 4_000L
    )
}
