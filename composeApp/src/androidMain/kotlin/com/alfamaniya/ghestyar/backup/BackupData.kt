package com.alfamaniya.ghestyar.backup

import com.alfamaniya.ghestyar.database.BackupRestoreGuard
import com.alfamaniya.ghestyar.database.GhestYarDatabase
import org.json.JSONArray
import org.json.JSONObject

/** Converts the local database to and from backup format version 5. */
class BackupData(private val database: GhestYarDatabase) {
    fun export(): String = database.transactionWithResult {
        val plans = JSONArray()
        database.planQueries.selectAllPlansForBackup().executeAsList().forEach {
            plans.put(
                JSONObject()
                    .put("id", it.id)
                    .put("title", it.title)
                    .put("bankName", it.bankName.jsonValue())
                    .put("accountIdentifier", it.accountIdentifier.jsonValue())
                    .put("firstDueDate", it.firstDueDate)
                    .put("createdDate", it.createdDate.jsonValue())
                    .put("currencyCode", it.currencyCode)
                    .put("installmentCount", it.installmentCount.jsonValue())
                    .put("defaultAmountMinor", it.defaultAmountMinor.jsonValue())
                    .put("isArchived", it.isArchived != 0L)
            )
        }

        val installments = JSONArray()
        database.planQueries.selectAllInstallmentsForBackup().executeAsList().forEach {
            installments.put(
                JSONObject()
                    .put("id", it.id)
                    .put("planId", it.planId)
                    .put("sequenceNumber", it.sequenceNumber)
                    .put("dueDate", it.dueDate)
                    .put("amountMinor", it.amountMinor)
                    .put("isPaid", it.isPaid != 0L)
                    .put("description", it.description.jsonValue())
            )
        }

        val payments = JSONArray()
        database.financialLedgerQueries.selectAllPaymentsForBackup().executeAsList().forEach {
            payments.put(
                JSONObject()
                    .put("id", it.id)
                    .put("amountMinor", it.amountMinor)
                    .put("currencyCode", it.currencyCode)
                    .put("paymentDate", it.paymentDate.jsonValue())
                    .put("recordedAt", it.recordedAt)
                    .put("methodCode", it.methodCode.jsonValue())
                    .put("methodLabel", it.methodLabel.jsonValue())
                    .put("transactionReference", it.transactionReference.jsonValue())
                    .put("status", it.status)
                    .put("source", it.source)
                    .put("voidReason", it.voidReason.jsonValue())
                    .put("idempotencyScope", it.idempotencyScope.jsonValue())
                    .put("idempotencyKey", it.idempotencyKey.jsonValue())
                    .put("createdAt", it.createdAt)
            )
        }

        val refunds = JSONArray()
        database.financialLedgerQueries.selectAllPaymentRefundsForBackup().executeAsList().forEach {
            refunds.put(
                JSONObject()
                    .put("id", it.id)
                    .put("paymentId", it.paymentId)
                    .put("amountMinor", it.amountMinor)
                    .put("currencyCode", it.currencyCode)
                    .put("refundDate", it.refundDate.jsonValue())
                    .put("recordedAt", it.recordedAt)
                    .put("referenceNumber", it.referenceNumber.jsonValue())
                    .put("status", it.status)
                    .put("reason", it.reason.jsonValue())
                    .put("createdAt", it.createdAt)
            )
        }

        val charges = JSONArray()
        database.financialLedgerQueries.selectAllInstallmentChargesForBackup().executeAsList().forEach {
            charges.put(
                JSONObject()
                    .put("id", it.id)
                    .put("planId", it.planId)
                    .put("installmentId", it.installmentId.jsonValue())
                    .put("type", it.type)
                    .put("effect", it.effect)
                    .put("title", it.title)
                    .put("amountMinor", it.amountMinor)
                    .put("effectiveDate", it.effectiveDate)
                    .put("status", it.status)
                    .put("description", it.description.jsonValue())
                    .put("createdAt", it.createdAt)
                    .put("modifiedAt", it.modifiedAt)
            )
        }

        val allocations = JSONArray()
        database.financialLedgerQueries.selectAllPaymentAllocationsForBackup().executeAsList().forEach {
            allocations.put(
                JSONObject()
                    .put("id", it.id)
                    .put("paymentId", it.paymentId)
                    .put("planId", it.planId)
                    .put("installmentId", it.installmentId.jsonValue())
                    .put("chargeId", it.chargeId.jsonValue())
                    .put("allocatedAmountMinor", it.allocatedAmountMinor)
                    .put("createdAt", it.createdAt)
            )
        }

        val reversals = JSONArray()
        database.financialLedgerQueries.selectAllPaymentAllocationReversalsForBackup().executeAsList().forEach {
            reversals.put(
                JSONObject()
                    .put("id", it.id)
                    .put("paymentId", it.paymentId)
                    .put("paymentAllocationId", it.paymentAllocationId)
                    .put("refundId", it.refundId.jsonValue())
                    .put("amountMinor", it.amountMinor)
                    .put("reasonCode", it.reasonCode)
                    .put("createdAt", it.createdAt)
                    .put("createdByDeviceId", it.createdByDeviceId)
            )
        }

        val legacyStates = JSONArray()
        database.financialLedgerQueries.selectAllLegacyInstallmentPaymentStatesForBackup()
            .executeAsList().forEach {
                legacyStates.put(
                    JSONObject()
                        .put("installmentId", it.installmentId)
                        .put("legacyIsPaid", it.legacyIsPaid)
                        .put("resolutionStatus", it.resolutionStatus)
                        .put("resolvedPaymentId", it.resolvedPaymentId.jsonValue())
                )
            }

        JSONObject()
            .put("format", FORMAT)
            .put("formatVersion", VERSION)
            .put("createdAt", System.currentTimeMillis())
            .put("plans", plans)
            .put("installments", installments)
            .put("payments", payments)
            .put("paymentRefunds", refunds)
            .put("installmentCharges", charges)
            .put("paymentAllocations", allocations)
            .put("paymentAllocationReversals", reversals)
            .put("legacyInstallmentPaymentStates", legacyStates)
            .toString()
    }

    /**
     * Versions 1–4 remain readable. Their limited payload cannot replace an existing
     * financial ledger, so the legacy restore guard remains in force for those files.
     */
    fun import(content: String) {
        val root = JSONObject(content)
        require(root.optString("format") == FORMAT) { "قالب فایل پشتیبان معتبر نیست." }
        val version = root.optInt("formatVersion", -1)
        require(version in 1..VERSION) { "نسخه فایل پشتیبان پشتیبانی نمی‌شود." }

        val plans = root.getJSONArray("plans").objects()
        val installments = root.getJSONArray("installments").objects()
        val planIds = plans.map { it.getString("id") }.toSet()
        require(installments.all { it.getString("planId") in planIds }) {
            "ارتباط اقساط با مجموعه‌ها معتبر نیست."
        }

        val payments = if (version >= 5) root.getJSONArray("payments").objects() else emptyList()
        val refunds = if (version >= 5) root.getJSONArray("paymentRefunds").objects() else emptyList()
        val charges = if (version >= 5) root.getJSONArray("installmentCharges").objects() else emptyList()
        val allocations = if (version >= 5) root.getJSONArray("paymentAllocations").objects() else emptyList()
        val reversals = if (version >= 5) root.getJSONArray("paymentAllocationReversals").objects() else emptyList()
        val legacyStates = if (version >= 5) {
            root.getJSONArray("legacyInstallmentPaymentStates").objects()
        } else emptyList()

        database.transaction {
            if (version < 5) {
                BackupRestoreGuard.requireSafe(database)
            } else {
                // Historical allocations can reference voided records and can have later reversals.
                // This marker bypasses only the allocation trigger; FK/CHECK constraints remain on.
                database.backupRestoreQueries.beginBackupRestore()
                database.financialLedgerQueries.deleteAllPaymentAllocationReversalsForBackup()
                database.financialLedgerQueries.deleteAllPaymentAllocationsForBackup()
                database.financialLedgerQueries.deleteAllPaymentRefundsForBackup()
                database.financialLedgerQueries.deleteAllLegacyInstallmentPaymentStatesForBackup()
                database.financialLedgerQueries.deleteAllInstallmentChargesForBackup()
                database.financialLedgerQueries.deleteAllPaymentsForBackup()
            }

            database.planQueries.deleteAllInstallments()
            database.planQueries.deleteAllPlans()

            plans.forEach {
                database.planQueries.insertPlan(
                    it.getString("id"),
                    it.getString("title"),
                    it.stringOrNull("bankName"),
                    it.stringOrNull("accountIdentifier"),
                    it.getString("firstDueDate"),
                    it.stringOrNull("createdDate"),
                    it.getString("currencyCode"),
                    it.longOrNull("installmentCount"),
                    it.longOrNull("defaultAmountMinor"),
                    if (it.optBoolean("isArchived", false)) 1L else 0L
                )
            }
            installments.forEach {
                database.planQueries.insertInstallment(
                    it.getString("id"),
                    it.getString("planId"),
                    it.getLong("sequenceNumber"),
                    it.getString("dueDate"),
                    it.getLong("amountMinor"),
                    if (it.getBoolean("isPaid")) 1L else 0L,
                    it.stringOrNull("description")
                )
            }

            if (version >= 5) {
                payments.forEach {
                    database.financialLedgerQueries.insertPayment(
                        it.getString("id"),
                        it.getLong("amountMinor"),
                        it.getString("currencyCode"),
                        it.stringOrNull("paymentDate"),
                        it.getLong("recordedAt"),
                        it.stringOrNull("methodCode"),
                        it.stringOrNull("methodLabel"),
                        it.stringOrNull("transactionReference"),
                        it.getString("status"),
                        it.getString("source"),
                        it.stringOrNull("voidReason"),
                        it.stringOrNull("idempotencyScope"),
                        it.stringOrNull("idempotencyKey"),
                        it.getLong("createdAt")
                    )
                }
                charges.forEach {
                    database.financialLedgerQueries.insertInstallmentCharge(
                        it.getString("id"),
                        it.getString("planId"),
                        it.stringOrNull("installmentId"),
                        it.getString("type"),
                        it.getString("effect"),
                        it.getString("title"),
                        it.getLong("amountMinor"),
                        it.getString("effectiveDate"),
                        it.getString("status"),
                        it.stringOrNull("description"),
                        it.getLong("createdAt"),
                        it.getLong("modifiedAt")
                    )
                }
                allocations.forEach {
                    database.financialLedgerQueries.insertPaymentAllocation(
                        it.getString("id"),
                        it.getString("paymentId"),
                        it.getString("planId"),
                        it.stringOrNull("installmentId"),
                        it.stringOrNull("chargeId"),
                        it.getLong("allocatedAmountMinor"),
                        it.getLong("createdAt")
                    )
                }
                refunds.forEach {
                    database.financialLedgerQueries.insertPaymentRefund(
                        it.getString("id"),
                        it.getString("paymentId"),
                        it.getLong("amountMinor"),
                        it.getString("currencyCode"),
                        it.stringOrNull("refundDate"),
                        it.getLong("recordedAt"),
                        it.stringOrNull("referenceNumber"),
                        it.getString("status"),
                        it.stringOrNull("reason"),
                        it.getLong("createdAt")
                    )
                }
                reversals.forEach {
                    database.financialLedgerQueries.insertPaymentAllocationReversal(
                        it.getString("id"),
                        it.getString("paymentId"),
                        it.getString("paymentAllocationId"),
                        it.stringOrNull("refundId"),
                        it.getLong("amountMinor"),
                        it.getString("reasonCode"),
                        it.getLong("createdAt"),
                        it.getString("createdByDeviceId")
                    )
                }
                legacyStates.forEach {
                    database.financialLedgerQueries.insertLegacyInstallmentPaymentState(
                        it.getString("installmentId"),
                        it.getLong("legacyIsPaid"),
                        it.getString("resolutionStatus"),
                        it.stringOrNull("resolvedPaymentId")
                    )
                }

                val validation = database.backupValidationQueries
                    .selectBackupFinancialValidation()
                    .executeAsOne()
                require(
                    validation.negativePaymentBalanceCount == 0L &&
                        validation.negativeInstallmentBalanceCount == 0L &&
                        validation.negativeChargeBalanceCount == 0L &&
                        validation.invalidPaymentAllocationCount == 0L &&
                        validation.invalidChargeAllocationCount == 0L &&
                        validation.invalidInstallmentAllocationCount == 0L &&
                        validation.invalidRefundCurrencyCount == 0L &&
                        validation.invalidRefundReversalCount == 0L
                ) {
                    "اعتبارسنجی اطلاعات مالی فایل پشتیبان ناموفق بود؛ بازیابی لغو شد."
                }
                database.backupRestoreQueries.endBackupRestore()
            }
        }
    }

    private fun JSONArray.objects(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }
    private fun JSONObject.stringOrNull(key: String): String? = if (isNull(key)) null else getString(key)
    private fun JSONObject.longOrNull(key: String): Long? = if (isNull(key)) null else getLong(key)
    private fun Any?.jsonValue(): Any = this ?: JSONObject.NULL

    private companion object {
        const val FORMAT = "ghestyar-backup"
        const val VERSION = 5
    }
}
