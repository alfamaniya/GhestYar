package com.alfamaniya.ghestyar.backup

import com.alfamaniya.ghestyar.database.BackupRestoreGuard
import com.alfamaniya.ghestyar.database.GhestYarDatabase
import org.json.JSONArray
import org.json.JSONObject

/** Converts the local database to and from the backup file (format version 4). */
class BackupData(private val database: GhestYarDatabase) {
    fun export(): String = database.transactionWithResult {
        val plans = JSONArray()
        database.planQueries.selectAllPlansForBackup().executeAsList().forEach {
            plans.put(
                JSONObject()
                    .put("id", it.id)
                    .put("title", it.title)
                    .put("bankName", it.bankName ?: JSONObject.NULL)
                    .put("accountIdentifier", it.accountIdentifier ?: JSONObject.NULL)
                    .put("firstDueDate", it.firstDueDate)
                    .put("createdDate", it.createdDate ?: JSONObject.NULL)
                    .put("currencyCode", it.currencyCode)
                    .put("installmentCount", it.installmentCount ?: JSONObject.NULL)
                    .put("defaultAmountMinor", it.defaultAmountMinor ?: JSONObject.NULL)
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
                    .put("description", it.description ?: JSONObject.NULL)
            )
        }
        JSONObject()
            .put("format", FORMAT)
            .put("formatVersion", VERSION)
            .put("createdAt", System.currentTimeMillis())
            .put("plans", plans)
            .put("installments", installments)
            .toString()
    }

    /** Replaces local data only when no financial rows depend on the current plans/installments. */
    fun import(content: String) {
        val root = JSONObject(content)
        require(root.optString("format") == FORMAT) { "قالب فایل پشتیبان معتبر نیست." }
        require(root.optInt("formatVersion", -1) in 1..VERSION) { "نسخه فایل پشتیبان پشتیبانی نمی‌شود." }
        val plans = root.getJSONArray("plans").objects()
        val installments = root.getJSONArray("installments").objects()
        val planIds = plans.map { it.getString("id") }.toSet()
        require(installments.all { it.getString("planId") in planIds }) { "ارتباط اقساط با مجموعه‌ها معتبر نیست." }

        database.transaction {
            // Keep this check inside the same transaction and before the first write:
            // a concurrent financial insert must not slip between preflight and deletion.
            BackupRestoreGuard.requireSafe(database)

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
        }
    }

    private fun JSONArray.objects(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }
    private fun JSONObject.stringOrNull(key: String): String? = if (isNull(key)) null else getString(key)
    private fun JSONObject.longOrNull(key: String): Long? = if (isNull(key)) null else getLong(key)

    private companion object {
        const val FORMAT = "ghestyar-backup"
        const val VERSION = 4
    }
}
