package com.alfamaniya.ghestyar.backup

import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/** Minimal Drive v3 client for one file in the app data folder. Blocking calls. */
class DriveApi(private val accessToken: String) {
    fun findBackupId(): String? {
        val url = FILES.toHttpUrl().newBuilder()
            .addQueryParameter("spaces", "appDataFolder")
            .addQueryParameter("q", "name = '$FILE_NAME' and trashed = false")
            .addQueryParameter("orderBy", "modifiedTime desc")
            .addQueryParameter("pageSize", "1")
            .addQueryParameter("fields", "files(id)")
            .build()
        val files = JSONObject(execute(Request.Builder().url(url))).getJSONArray("files")
        return if (files.length() == 0) null else files.getJSONObject(0).getString("id")
    }

    fun create(content: String) {
        val metadata = JSONObject()
            .put("name", FILE_NAME)
            .put("parents", JSONArray().put("appDataFolder"))
        val body = MultipartBody.Builder()
            .setType("multipart/related".toMediaType())
            .addPart(metadata.toString().toRequestBody(JSON))
            .addPart(content.toRequestBody(JSON))
            .build()
        execute(Request.Builder().url("$UPLOAD?uploadType=multipart").post(body))
    }

    fun update(fileId: String, content: String) {
        execute(Request.Builder().url("$UPLOAD/$fileId?uploadType=media").patch(content.toRequestBody(JSON)))
    }

    fun download(fileId: String): String =
        execute(Request.Builder().url("$FILES/$fileId?alt=media"))

    private fun execute(request: Request.Builder): String {
        val authorized = request.header("Authorization", "Bearer $accessToken").build()
        client.newCall(authorized).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw DriveHttpException(response.code, body)
            return body
        }
    }

    private companion object {
        const val FILE_NAME = "ghestyar-backup.json"
        const val FILES = "https://www.googleapis.com/drive/v3/files"
        const val UPLOAD = "https://www.googleapis.com/upload/drive/v3/files"
        val JSON = "application/json; charset=utf-8".toMediaType()
        val client = OkHttpClient.Builder().callTimeout(60, TimeUnit.SECONDS).build()
    }
}
