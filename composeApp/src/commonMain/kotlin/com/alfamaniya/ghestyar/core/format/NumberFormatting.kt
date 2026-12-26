package com.alfamaniya.ghestyar.core.format

/** Formats grouped numbers using Persian digits and a comma thousands separator. */
fun formatGroupedNumber(value: Long): String {
    val digits = value.toString()
    val sign = if (digits.startsWith("-")) "-" else ""
    val unsignedDigits = digits.removePrefix("-")
    val grouped = unsignedDigits.reversed().chunked(3).joinToString(",").reversed()
    return toPersianDigits(sign + grouped)
}

/** Converts ASCII and Arabic-Indic digits to Persian digits for user-facing text. */
fun toPersianDigits(value: String): String {
    val ascii = "0123456789"
    val arabic = "٠١٢٣٤٥٦٧٨٩"
    val persian = "۰۱۲۳۴۵۶۷۸۹"
    return value.map { character ->
        val asciiIndex = ascii.indexOf(character)
        val arabicIndex = arabic.indexOf(character)
        when {
            asciiIndex >= 0 -> persian[asciiIndex]
            arabicIndex >= 0 -> persian[arabicIndex]
            else -> character
        }
    }.joinToString("")
}

/** Normalizes a Jalali date for display without changing its stored representation. */
fun formatPersianDate(value: String): String = toPersianDigits(value.replace('-', '/'))
