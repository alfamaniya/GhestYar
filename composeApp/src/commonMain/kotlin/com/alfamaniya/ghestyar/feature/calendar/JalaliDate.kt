package com.alfamaniya.ghestyar.feature.calendar

internal data class JalaliDate(val year: Int, val month: Int, val day: Int)

// Valid for 1343..1472.
private fun isLeap(year: Int): Boolean = year % 33 in listOf(1, 5, 9, 13, 17, 22, 26, 30)

private fun yearLength(year: Int): Int = if (isLeap(year)) 366 else 365

internal fun jalaliMonthLength(year: Int, month: Int): Int = when {
    month <= 6 -> 31
    month <= 11 -> 30
    isLeap(year) -> 30
    else -> 29
}

// 1 Farvardin 1400 = 2021-03-21
private const val EPOCH_DAY_1400 = 18707L

internal fun epochDayOfMonthStart(year: Int, month: Int): Long {
    var days = EPOCH_DAY_1400
    for (y in 1400 until year) days += yearLength(y)
    for (y in year until 1400) days -= yearLength(y)
    for (m in 1 until month) days += jalaliMonthLength(year, m)
    return days
}

internal fun jalaliFromEpochDay(epochDay: Long): JalaliDate {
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

// Saturday = 0; epoch day 0 (1970-01-01) was a Thursday.
internal fun saturdayBasedWeekday(epochDay: Long): Int = (epochDay + 5).mod(7L).toInt()
