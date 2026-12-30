package com.alfamaniya.ghestyar.backup

import com.alfamaniya.ghestyar.database.BackupRestoreBlockedException
import com.google.android.gms.common.api.ApiException
import java.io.IOException

/** Safe, user-facing Drive errors. Raw server responses and exception messages are never exposed. */
class DriveHttpException(val statusCode: Int) :
    IOException("Google Drive request failed (HTTP $statusCode)")

fun describeDriveError(title: String, error: Throwable): String {
    val detail = when (error) {
        is BackupRestoreBlockedException ->
            error.message ?: "این فایل پشتیبان با سوابق مالی فعلی سازگار نیست؛ هیچ داده‌ای تغییر نکرد."
        is DriveHttpException -> when (error.statusCode) {
            401 -> "مجوز دسترسی منقضی یا نامعتبر است. دوباره به حساب Google متصل شوید."
            403 -> "دسترسی لازم به Google Drive فراهم نیست."
            404 -> "فایل پشتیبان پیدا نشد."
            429 -> "تعداد درخواست‌ها بیش از حد مجاز است. کمی بعد دوباره تلاش کنید."
            in 500..599 -> "سرویس Google موقتاً در دسترس نیست. بعداً دوباره تلاش کنید."
            else -> "ارتباط با Google Drive با مشکل روبه‌رو شد."
        }
        is ApiException -> "ارتباط با سرویس Google برقرار نشد. اتصال اینترنت و دسترسی حساب را بررسی کنید. (کد خطا: ${error.statusCode})"
        is IOException -> "ارتباط شبکه برقرار نشد. اتصال اینترنت را بررسی و دوباره تلاش کنید."
        else -> "عملیات کامل نشد. لطفاً دوباره تلاش کنید."
    }
    return "$title\n$detail"
}
