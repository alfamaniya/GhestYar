package com.alfamaniya.ghestyar.domain.date

/**
 * Normalizes an optional Jalali date and rejects non-empty values that are not valid dates.
 * Empty input is treated the same as null to preserve the optional date contract.
 */
fun normalizeOptionalJalaliDate(value: String?, fieldLabel: String): String? {
    val normalized = value
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?.let(::normalizeJalaliDate)
    require(normalized == null || isValidJalaliDate(normalized)) {
        "تاریخ $fieldLabel شمسی معتبر نیست."
    }
    return normalized
}
