package com.alfamaniya.ghestyar.backup

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.alfamaniya.ghestyar.database.BackupRestoreTriggerInstaller
import com.alfamaniya.ghestyar.database.FinancialLedgerTriggerInstaller
import com.alfamaniya.ghestyar.database.GhestYarDatabase
import org.json.JSONArray
import org.json.JSONObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class BackupDataTest {
    @Test
    fun version5RoundTripPreservesFinancialFixtureAndBalances() {
        withDatabase { database ->
            seedComprehensiveFixture(database)

            val beforeSnapshot = databaseSnapshot(database)
            val beforeBackup = BackupData(database).export()
            clearAllData(database)

            BackupData(database).import(beforeBackup)

            assertEquals(beforeSnapshot, databaseSnapshot(database))
            assertComprehensiveFixture(database)
        }
    }

    @Test
    fun malformedJsonRestoresNothingAndKeepsExistingData() {
        withDatabase { database ->
            seedExistingPlan(database)
            val before = databaseSnapshot(database)

            assertFailsWith<Exception> {
                BackupData(database).import("{not-json")
            }

            assertEquals(before, databaseSnapshot(database))
        }
    }

    @Test
    fun duplicateIdentifiersRollbackTheWholeRestore() {
        withDatabase { database ->
            seedExistingPlan(database)
            val before = databaseSnapshot(database)
            val duplicate = baseBackupJson(database)
            val plans = duplicate.getJSONArray("plans")
            plans.put(JSONObject(plans.getJSONObject(0).toString()))

            assertFailsWith<Exception> {
                BackupData(database).import(duplicate.toString())
            }

            assertEquals(before, databaseSnapshot(database))
        }
    }

    @Test
    fun invalidForeignKeyRollbackTheWholeRestore() {
        withDatabase { database ->
            seedExistingPlan(database)
            val before = databaseSnapshot(database)
            val invalid = baseBackupJson(database)
            invalid.put("payments", JSONArray().apply {
                put(JSONObject()
                    .put("id", "missing-payment-source")
                    .put("amountMinor", 500L)
                    .put("currencyCode", "IRR")
                    .put("paymentDate", JSONObject.NULL)
                    .put("recordedAt", 100L)
                    .put("methodCode", JSONObject.NULL)
                    .put("methodLabel", JSONObject.NULL)
                    .put("transactionReference", JSONObject.NULL)
                    .put("status", "CONFIRMED")
                    .put("source", "MANUAL")
                    .put("voidReason", JSONObject.NULL)
                    .put("idempotencyScope", JSONObject.NULL)
                    .put("idempotencyKey", JSONObject.NULL)
                    .put("createdAt", 100L))
            })
            invalid.put("paymentAllocations", JSONArray().apply {
                put(JSONObject()
                    .put("id", "invalid-allocation")
                    .put("paymentId", "missing-payment")
                    .put("planId", "existing-plan")
                    .put("installmentId", "existing-installment")
                    .put("chargeId", JSONObject.NULL)
                    .put("allocatedAmountMinor", 100L)
                    .put("createdAt", 100L))
            })

            assertFailsWith<Exception> {
                BackupData(database).import(invalid.toString())
            }

            assertEquals(before, databaseSnapshot(database))
        }
    }

    @Test
    fun negativeFinancialBalanceRollbackTheWholeRestore() {
        withDatabase { database ->
            seedExistingPlan(database)
            val before = databaseSnapshot(database)
            val negative = baseBackupJson(database)
            negative.put("payments", JSONArray().apply {
                put(JSONObject()
                    .put("id", "overpayment")
                    .put("amountMinor", 500L)
                    .put("currencyCode", "IRR")
                    .put("paymentDate", JSONObject.NULL)
                    .put("recordedAt", 100L)
                    .put("methodCode", JSONObject.NULL)
                    .put("methodLabel", JSONObject.NULL)
                    .put("transactionReference", JSONObject.NULL)
                    .put("status", "CONFIRMED")
                    .put("source", "MANUAL")
                    .put("voidReason", JSONObject.NULL)
                    .put("idempotencyScope", JSONObject.NULL)
                    .put("idempotencyKey", JSONObject.NULL)
                    .put("createdAt", 100L))
            })
            negative.put("paymentAllocations", JSONArray().apply {
                put(JSONObject()
                    .put("id", "negative-allocation")
                    .put("paymentId", "overpayment")
                    .put("planId", "existing-plan")
                    .put("installmentId", "existing-installment")
                    .put("chargeId", JSONObject.NULL)
                    .put("allocatedAmountMinor", 1_100L)
                    .put("createdAt", 100L))
            })

            val failure = assertFailsWith<Exception> {
                BackupData(database).import(negative.toString())
            }

            assertEquals(
                "اعتبارسنجی اطلاعات مالی فایل پشتیبان ناموفق بود؛ بازیابی لغو شد.",
                failure.message
            )
            assertEquals(before, databaseSnapshot(database))
        }
    }

    private fun seedComprehensiveFixture(database: GhestYarDatabase) {
        database.planQueries.insertPlan(
            "plan-backup", "Plan backup", "Bank backup", "ACC-1", "1405/01/01",
            "1405/01/01", "IRR", 2L, null, 0L
        )
        database.planQueries.insertInstallment(
            "i-one", "plan-backup", 1L, "1405/01/10", 600L, 0L, "First"
        )
        database.planQueries.insertInstallment(
            "i-two", "plan-backup", 2L, "1405/02/10", 400L, 1L, "Second"
        )

        database.financialLedgerQueries.insertPayment(
            "payment-backup", 1_000L, "IRR", "1405/01/05", 100L,
            "CARD", "Card", "TX-1", "CONFIRMED", "MANUAL", null,
            null, null, 100L
        )
        database.financialLedgerQueries.insertInstallmentCharge(
            "charge-add", "plan-backup", "i-two", "FEE", "ADD", "Fee",
            200L, "1405/01/10", "ACTIVE", null, 100L, 100L
        )
        database.financialLedgerQueries.insertInstallmentCharge(
            "charge-reduce", "plan-backup", "i-one", "DISCOUNT", "REDUCE", "Discount",
            100L, "1405/01/10", "ACTIVE", null, 100L, 100L
        )
        database.financialLedgerQueries.insertPaymentAllocation(
            "allocation-one", "payment-backup", "plan-backup", "i-one", null,
            500L, 200L
        )
        database.financialLedgerQueries.insertPaymentAllocation(
            "allocation-two", "payment-backup", "plan-backup", "i-two", null,
            200L, 300L
        )
        database.financialLedgerQueries.insertPaymentAllocation(
            "allocation-charge", "payment-backup", "plan-backup", null, "charge-add",
            150L, 400L
        )
        database.financialLedgerQueries.insertPaymentRefund(
            "refund-backup", "payment-backup", 300L, "IRR", "1405/01/20",
            500L, "RF-1", "CONFIRMED", "Correction", 500L
        )
        database.financialLedgerQueries.insertPaymentAllocationReversal(
            "reversal-backup", "payment-backup", "allocation-one", "refund-backup",
            200L, "REFUND", 500L, "device-1"
        )
        database.financialLedgerQueries.insertLegacyInstallmentPaymentState(
            "i-two", 1L, "PENDING", null
        )
    }

    private fun assertComprehensiveFixture(database: GhestYarDatabase) {
        assertEquals(1L, database.planQueries.selectAllPlansForBackup().executeAsList().size.toLong())
        assertEquals(2L, database.planQueries.selectAllInstallmentsForBackup().executeAsList().size.toLong())
        assertEquals(1L, database.financialLedgerQueries.selectAllPaymentsForBackup().executeAsList().size.toLong())
        assertEquals(2L, database.financialLedgerQueries.selectAllPaymentAllocationsForBackup().executeAsList().count {
            it.installmentId != null
        }.toLong())
        assertEquals(1L, database.financialLedgerQueries.selectAllPaymentAllocationsForBackup().executeAsList().count {
            it.chargeId != null
        }.toLong())
        assertEquals(1L, database.financialLedgerQueries.selectAllPaymentRefundsForBackup().executeAsList().size.toLong())
        assertEquals(1L, database.financialLedgerQueries.selectAllPaymentAllocationReversalsForBackup().executeAsList().size.toLong())
        assertEquals(2L, database.financialLedgerQueries.selectAllInstallmentChargesForBackup().executeAsList().size.toLong())
        assertEquals(1L, database.financialLedgerQueries.selectAllLegacyInstallmentPaymentStatesForBackup().executeAsList().size.toLong())

        assertEquals(200L, database.financialLedgerQueries.selectInstallmentFinancialBalance("i-one").executeAsOne())
        assertEquals(200L, database.financialLedgerQueries.selectInstallmentFinancialBalance("i-two").executeAsOne())
        assertEquals(50L, database.financialLedgerQueries.selectChargeFinancialBalance("charge-add").executeAsOne())
        assertEquals(50L, database.financialLedgerQueries.selectPaymentUnallocatedBalanceForUpdate("payment-backup").executeAsOne())
    }

    private fun seedExistingPlan(database: GhestYarDatabase) {
        database.planQueries.insertPlan(
            "existing-plan", "Existing plan", null, null, "1405/01/01",
            null, "IRR", 1L, null, 0L
        )
        database.planQueries.insertInstallment(
            "existing-installment", "existing-plan", 1L, "1405/01/10",
            1_000L, 0L, null
        )
    }

    private fun baseBackupJson(database: GhestYarDatabase): JSONObject =
        JSONObject(BackupData(database).export())

    private fun clearAllData(database: GhestYarDatabase) {
        database.transaction {
            database.financialLedgerQueries.deleteAllPaymentAllocationReversalsForBackup()
            database.financialLedgerQueries.deleteAllPaymentAllocationsForBackup()
            database.financialLedgerQueries.deleteAllPaymentRefundsForBackup()
            database.financialLedgerQueries.deleteAllLegacyInstallmentPaymentStatesForBackup()
            database.financialLedgerQueries.deleteAllInstallmentChargesForBackup()
            database.financialLedgerQueries.deleteAllPaymentsForBackup()
            database.planQueries.deleteAllInstallments()
            database.planQueries.deleteAllPlans()
        }
    }

    private fun databaseSnapshot(database: GhestYarDatabase): String {
        val snapshot = JSONObject(BackupData(database).export())
        snapshot.remove("createdAt")

        val paymentBalances = JSONArray()
        database.financialLedgerQueries.selectAllPaymentsForBackup().executeAsList().forEach { payment ->
            paymentBalances.put(JSONObject()
                .put("paymentId", payment.id)
                .put("unallocatedBalanceMinor", database.financialLedgerQueries
                    .selectPaymentUnallocatedBalance(payment.id).executeAsOne()))
        }

        val installmentBalances = JSONArray()
        database.planQueries.selectAllInstallmentsForBackup().executeAsList().forEach { installment ->
            installmentBalances.put(JSONObject()
                .put("installmentId", installment.id)
                .put("balanceMinor", database.financialLedgerQueries
                    .selectInstallmentFinancialBalance(installment.id).executeAsOne()))
        }

        val chargeBalances = JSONArray()
        database.financialLedgerQueries.selectAllInstallmentChargesForBackup().executeAsList().forEach { charge ->
            chargeBalances.put(JSONObject()
                .put("chargeId", charge.id)
                .put("balanceMinor", database.financialLedgerQueries
                    .selectChargeFinancialBalance(charge.id).executeAsOne()))
        }

        val planBalances = JSONArray()
        database.planQueries.selectAllPlansForBackup().executeAsList().forEach { plan ->
            planBalances.put(JSONObject()
                .put("planId", plan.id)
                .put("outstandingMinor", database.financialLedgerQueries
                    .selectPlanFinancialBalance(plan.id).executeAsOne()))
        }

        snapshot.put("paymentBalances", paymentBalances)
        snapshot.put("installmentBalances", installmentBalances)
        snapshot.put("chargeBalances", chargeBalances)
        snapshot.put("planBalances", planBalances)
        return canonicalJson(snapshot)
    }

    private fun canonicalJson(value: Any?): String = when (value) {
        is JSONObject -> value.keys().asSequence().toList().sorted().joinToString(
            prefix = "{",
            postfix = "}"
        ) { key -> "${JSONObject.quote(key)}:${canonicalJson(value.opt(key))}" }
        is JSONArray -> (0 until value.length()).joinToString(prefix = "[", postfix = "]") { index ->
            canonicalJson(value.opt(index))
        }
        JSONObject.NULL -> "null"
        is String -> JSONObject.quote(value)
        is Number, is Boolean -> value.toString()
        null -> "null"
        else -> JSONObject.quote(value.toString())
    }

    private fun withDatabase(block: (GhestYarDatabase) -> Unit) {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        try {
            driver.execute(null, "PRAGMA foreign_keys = ON", 0)
            GhestYarDatabase.Schema.create(driver)
            FinancialLedgerTriggerInstaller.install(driver)
            BackupRestoreTriggerInstaller.install(driver)
            block(GhestYarDatabase(driver))
        } finally {
            driver.close()
        }
    }
}
