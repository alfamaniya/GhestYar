package com.alfamaniya.ghestyar.domain.date

data class JalaliDate(val year: Int, val month: Int, val day: Int)

// This 33-year cycle is the application's current Jalali leap-year rule.
private fun isJalaliLeapYear(year: Int): Boolean =
    year % 33 in listOf(1, 5, 9, 13, 17, 22, 26, 30)

fun jalaliMonthLength(year: Int, month: Int): Int = when (month) {
    in 1..6 -> 31
    in 7..11 -> 30
    12 -> if (isJalaliLeapYear(year)) 30 else 29
    else -> 0
}

fun normalizeJalaliDigits(value: String): String {
    val persian = "۰۱۲۳۴۵۶۷۸۹"
    val arabic = "٠١٢٣٤٥٦٧٨٩"
    return value.map { character ->
        val persianIndex = persian.indexOf(character)
        val arabicIndex = arabic.indexOf(character)
        when {
            persianIndex >= 0 -> ('0'.code + persianIndex).toChar()
            arabicIndex >= 0 -> ('0'.code + arabicIndex).toChar()
            else -> character
        }
    }.joinToString("")
}

fun normalizeJalaliDate(value: String): String =
    normalizeJalaliDigits(value).replace('-', '/')

fun isValidJalaliDate(value: String): Boolean {
    val parts = normalizeJalaliDate(value).split("/")
    if (parts.size != 3) return false

    val year = parts[0].toIntOrNull() ?: return false
    val month = parts[1].toIntOrNull() ?: return false
    val day = parts[2].toIntOrNull() ?: return false
    val maxDay = jalaliMonthLength(year, month)

    return year in 1300..1500 && month in 1..12 && day in 1..maxDay
}

fun formatJalaliDate(year: Int, month: Int, day: Int): String =
    "${year.toString().padStart(4, '0')}/${month.toString().padStart(2, '0')}/${day.toString().padStart(2, '0')}"

fun addJalaliMonths(value: String, offset: Int): String {
    val normalized = normalizeJalaliDate(value)
    require(isValidJalaliDate(normalized)) { "Invalid Jalali date: $value" }

    val parts = normalized.split("/")
    val year = parts[0].toInt()
    val month = parts[1].toInt()
    val day = parts[2].toInt()
    require(offset >= 0) { "Month offset cannot be negative" }
    val totalMonths = year * 12 + month - 1 + offset
    val newYear = totalMonths / 12
    val newMonth = totalMonths % 12 + 1
    val maxDay = jalaliMonthLength(newYear, newMonth)

    return formatJalaliDate(newYear, newMonth, minOf(day, maxDay))
}

// 1 Farvardin 1400 = 2021-03-21 (Unix epoch day 18707).
private const val EPOCH_DAY_1400 = 18707L

private fun jalaliYearLength(year: Int): Int =
    if (isJalaliLeapYear(year)) 366 else 365

fun epochDayOfMonthStart(year: Int, month: Int): Long {
    require(month in 1..12) { "Jalali month must be between 1 and 12" }
    var days = EPOCH_DAY_1400
    for (currentYear in 1400 until year) days += jalaliYearLength(currentYear)
    for (currentYear in year until 1400) days -= jalaliYearLength(currentYear)
    for (currentMonth in 1 until month) days += jalaliMonthLength(year, currentMonth)
    return days
}

fun jalaliFromEpochDay(epochDay: Long): JalaliDate {
    var year = 1400
    while (epochDay >= epochDayOfMonthStart(year + 1, 1)) year++
    while (epochDay < epochDayOfMonthStart(year, 1)) year--
    var day = (epochDay - epochDayOfMonthStart(year, 1)).toInt()
    var month = 1
    while (day >= jalaliMonthLength(year, month)) {
        day -= jalaliMonthLength(year, month)
        month++
    }
    return JalaliDate(year, month, day + 1)
}

// Saturday = 0; Unix epoch day 0 (1970-01-01) was a Thursday.
fun saturdayBasedWeekday(epochDay: Long): Int = (epochDay + 5).mod(7L).toInt()
