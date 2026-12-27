package com.alfamaniya.ghestyar.backup

import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import java.io.IOException

class DriveHttpException(val statusCode: Int, body: String) :
    IOException("HTTP $statusCode\n${body.take(3000)}")

/** Text shown on the backup screen; always includes the technical cause. */
fun describeDriveError(title: String, error: Throwable): String {
    val detail = when (error) {
        is ApiException ->
            "کد: ${error.statusCode} ${CommonStatusCodes.getStatusCodeString(error.statusCode)}\n${error.message.orEmpty()}"
        else -> "${error.javaClass.simpleName}: ${error.message.orEmpty()}"
    }
    return "$title\n${detail.take(3200)}"
}
