package com.alfamaniya.ghestyar.backup

import android.content.Context
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.alfamaniya.ghestyar.database.GhestYarDatabase
import com.alfamaniya.ghestyar.data.InstallmentItem
import com.alfamaniya.ghestyar.data.PlanItem
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

class DriveBackupHttpException(
    val statusCode: Int,
    message: String,
    responseBody: String? = null
) : IOException(message) {
    private val apiError: JSONObject? = runCatching {
        JSONObject(responseBody.orEmpty()).optJSONObject("error")
    }.getOrNull()

    val apiMessage: String? = apiError
        ?.optString("message")
        ?.takeIf { !it.isNullOrBlank() && it != "null" }
        ?.take(240)

    val apiStatus: String? = apiError
        ?.optString("status")
        ?.takeIf { !it.isNullOrBlank() && it != "null" }
        ?.take(80)

    val apiReason: String? = runCatching {
        apiError?.optJSONArray("errors")
            ?.optJSONObject(0)
            ?.optString("reason")
            ?.takeIf { !it.isNullOrBlank() && it != "null" }
            ?.take(100)
    }.getOrNull()

    val apiDomain: String? = runCatching {
        apiError?.optJSONArray("errors")
            ?.optJSONObject(0)
            ?.optString("domain")
            ?.takeIf { !it.isNullOrBlank() && it != "null" }
            ?.take(80)
    }.getOrNull()

    val diagnosticMessage: String
        get() = buildList {
            add("HTTP $statusCode")
            apiStatus?.let { add("status=$it") }
            apiReason?.let { add("reason=$it") }
            apiDomain?.let { add("domain=$it") }
            apiMessage?.let { add(it) }
        }.joinToString(" | ").take(600)
}

class DriveBackupStore(context: Context) {
    private val appContext = context.applicationContext
    private val client = OkHttpClient.Builder()
        .callTimeout(60, TimeUnit.SECONDS)
        .build()

    fun createBackup(accessToken: String) {
        val database = openDatabase()
        val snapshot = database.transactionWithResult {
            val plans = database.planQueries.selectAllPlansForBackup().executeAsList()
            val installments = database.planQueries.selectAllInstallmentsForBackup().executeAsList()
            JSONObject().apply {
                put("format", "ghestyar-backup")
                put("formatVersion", BACKUP_FORMAT_VERSION)
                put("createdAt", System.currentTimeMillis())
                put("plans", JSONArray().apply {
                    plans.forEach { plan ->
                        put(JSONObject().apply {
                            put("id", plan.id)
                            put("title", plan.title)
                            put("bankName", plan.bankName ?: JSONObject.NULL)
                            put("accountIdentifier", plan.accountIdentifier ?: JSONObject.NULL)
                            put("firstDueDate", plan.firstDueDate)
                            put("currencyCode", plan.currencyCode)
                            put("installmentCount", plan.installmentCount ?: JSONObject.NULL)
                            put("isArchived", plan.isArchived != 0L)
                        })
                    }
                })
                put("installments", JSONArray().apply {
                    installments.forEach { installment ->
                        put(JSONObject().apply {
                            put("id", installment.id)
                            put("planId", installment.planId)
                            put("sequenceNumber", installment.sequenceNumber)
                            put("dueDate", installment.dueDate)
                            put("amountMinor", installment.amountMinor)
                            put("isPaid", installment.isPaid != 0L)
                        })
                    }
                })
            }
        }

        val preferences = DriveBackupPreferences(appContext)
        var fileId = preferences.backupFileId
        if (fileId == null || !updateFile(accessToken, fileId, snapshot.toString())) {
            fileId = findLatestBackup(accessToken)
            if (fileId != null && updateFile(accessToken, fileId, snapshot.toString())) {
                preferences.setBackupFileId(fileId)
            } else {
                val createdId = createFileMetadata(accessToken)
                uploadFileContent(accessToken, createdId, snapshot.toString())
                preferences.setBackupFileId(createdId)
            }
        }
        preferences.setLastBackupAt(System.currentTimeMillis())
    }

    fun restoreLatestBackup(accessToken: String) {
        val preferences = DriveBackupPreferences(appContext)
        val savedFileId = preferences.backupFileId
        val fileId = if (savedFileId != null) {
            try {
                downloadFile(accessToken, savedFileId)
                savedFileId
            } catch (error: DriveBackupHttpException) {
                if (error.statusCode != 404) throw error
                findLatestBackup(accessToken) ?: throw IOException("هیچ نسخه پشتیبانی در Google Drive پیدا نشد.")
            }
        } else {
            findLatestBackup(accessToken) ?: throw IOException("هیچ نسخه پشتیبانی در Google Drive پیدا نشد.")
        }
        val payload = downloadFile(accessToken, fileId)
        restoreSnapshot(payload)
        preferences.setBackupFileId(fileId)
    }

    private fun openDatabase(): GhestYarDatabase {
        val driver = AndroidSqliteDriver(GhestYarDatabase.Schema, appContext, DATABASE_NAME)
        return GhestYarDatabase(driver)
    }

    private fun restoreSnapshot(payload: String) {
        val root = JSONObject(payload)
        require(root.optString("format") == "ghestyar-backup") { "قالب فایل پشتیبان معتبر نیست." }
        val backupVersion = root.optInt("formatVersion", -1)
        require(backupVersion in 1..BACKUP_FORMAT_VERSION) {
            "نسخه این فایل پشتیبان با نسخه فعلی برنامه سازگار نیست."
        }

        val plansJson = root.getJSONArray("plans")
        val installmentsJson = root.getJSONArray("installments")
        val plans = (0 until plansJson.length()).map { index ->
            val item = plansJson.getJSONObject(index)
            PlanItem(
                id = item.getString("id"),
                title = item.getString("title"),
                bankName = if (item.isNull("bankName")) null else item.getString("bankName"),
                accountIdentifier = if (item.isNull("accountIdentifier")) null else item.getString("accountIdentifier"),
                firstDueDate = item.getString("firstDueDate"),
                currencyCode = item.getString("currencyCode"),
                installmentCount = if (item.isNull("installmentCount")) null else item.getLong("installmentCount"),
                isArchived = backupVersion >= 2 && item.optBoolean("isArchived", false)
            )
        }
        val installments = (0 until installmentsJson.length()).map { index ->
            val item = installmentsJson.getJSONObject(index)
            InstallmentItem(
                id = item.getString("id"),
                planId = item.getString("planId"),
                sequenceNumber = item.getLong("sequenceNumber"),
                dueDate = item.getString("dueDate"),
                amountMinor = item.getLong("amountMinor"),
                isPaid = item.getBoolean("isPaid")
            )
        }
        val planIds = plans.map { it.id }.toSet()
        require(installments.all { it.planId in planIds }) { "ارتباط بعضی اقساط با مجموعه‌ها معتبر نیست." }

        val database = openDatabase()
        database.transaction {
            database.planQueries.deleteAllInstallments()
            database.planQueries.deleteAllPlans()
            plans.forEach { plan ->
                database.planQueries.insertPlan(
                    plan.id, plan.title, plan.bankName, plan.accountIdentifier,
                    plan.firstDueDate, plan.currencyCode, plan.installmentCount, null,
                    if (plan.isArchived) 1L else 0L
                )
            }
            installments.forEach { item ->
                database.planQueries.insertInstallment(
                    item.id, item.planId, item.sequenceNumber, item.dueDate,
                    item.amountMinor, if (item.isPaid) 1L else 0L
                )
            }
        }
    }

    private fun findLatestBackup(accessToken: String): String? {
        val url = "$DRIVE_API/files".toHttpUrl().newBuilder()
            .addQueryParameter("spaces", "appDataFolder")
            .addQueryParameter("q", "name = '$BACKUP_FILE_NAME' and trashed = false")
            .addQueryParameter("orderBy", "modifiedTime desc")
            .addQueryParameter("pageSize", "1")
            .addQueryParameter("fields", "files(id,modifiedTime)")
            .build()
        val request = authorizedRequest(url.toString(), accessToken).get().build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw httpFailure(response, "خواندن فهرست پشتیبان‌ها ناموفق بود.")
            val files = JSONObject(response.body?.string().orEmpty()).optJSONArray("files") ?: JSONArray()
            return if (files.length() == 0) null else files.getJSONObject(0).getString("id")
        }
    }

    private fun createFileMetadata(accessToken: String): String {
        val body = JSONObject().apply {
            put("name", BACKUP_FILE_NAME)
            put("mimeType", "application/json")
            put("parents", JSONArray().put("appDataFolder"))
        }.toString().toRequestBody(JSON_MEDIA_TYPE)
        val createUrl = "$DRIVE_API/files".toHttpUrl().newBuilder()
            .addQueryParameter("fields", "id")
            .build()
        val request = authorizedRequest(createUrl.toString(), accessToken)
            .post(body)
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw httpFailure(response, "ساخت فایل پشتیبان ناموفق بود.")
            return JSONObject(response.body?.string().orEmpty()).getString("id")
        }
    }

    private fun updateFile(accessToken: String, fileId: String, content: String): Boolean {
        val url = "$DRIVE_UPLOAD/files/$fileId".toHttpUrl().newBuilder()
            .addQueryParameter("uploadType", "media")
            .build()
        val request = authorizedRequest(url.toString(), accessToken)
            .patch(content.toRequestBody(JSON_MEDIA_TYPE))
            .build()
        client.newCall(request).execute().use { response ->
            if (response.code == 404) return false
            if (!response.isSuccessful) throw httpFailure(response, "به‌روزرسانی نسخه پشتیبان ناموفق بود.")
            return true
        }
    }

    private fun uploadFileContent(accessToken: String, fileId: String, content: String) {
        if (!updateFile(accessToken, fileId, content)) {
            throw IOException("بارگذاری محتوای نسخه پشتیبان انجام نشد.")
        }
    }

    private fun downloadFile(accessToken: String, fileId: String): String {
        val url = "$DRIVE_API/files/$fileId".toHttpUrl().newBuilder()
            .addQueryParameter("alt", "media")
            .build()
        val request = authorizedRequest(url.toString(), accessToken).get().build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw httpFailure(response, "دریافت نسخه پشتیبان ناموفق بود.")
            return response.body?.string() ?: throw IOException("فایل پشتیبان خالی است.")
        }
    }

    private fun httpFailure(
        response: okhttp3.Response,
        message: String
    ): DriveBackupHttpException = DriveBackupHttpException(
        statusCode = response.code,
        message = message,
        responseBody = response.body?.string()?.take(1000)
    )

    private fun authorizedRequest(url: String, accessToken: String): Request.Builder =
        Request.Builder().url(url).header("Authorization", "Bearer $accessToken")

    companion object {
        const val DATABASE_NAME = "ghestyar.db"
        const val BACKUP_FORMAT_VERSION = 2
        const val BACKUP_FILE_NAME = "ghestyar-backup.json"
        const val DRIVE_SCOPE = "https://www.googleapis.com/auth/drive.appdata"
        private const val DRIVE_API = "https://www.googleapis.com/drive/v3"
        private const val DRIVE_UPLOAD = "https://www.googleapis.com/upload/drive/v3"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}
