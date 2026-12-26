package com.alfamaniya.ghestyar.domain.date

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class JalaliDateTest {
    @Test
    fun normalizesPersianAndArabicDigits() {
        assertEquals("1405/01/05", normalizeJalaliDate("۱۴۰۵/٠١/۰۵"))
    }

    @Test
    fun validatesLeapAndNonLeapEsfand() {
        assertTrue(isValidJalaliDate("۱۴۰۳/۱۲/۳۰"))
        assertFalse(isValidJalaliDate("۱۴۰۴/۱۲/۳۰"))
    }

    @Test
    fun rejectsInvalidMonthAndDay() {
        assertFalse(isValidJalaliDate("۱۴۰۵/۱۳/۰۱"))
        assertFalse(isValidJalaliDate("۱۴۰۵/۰۶/۳۲"))
    }

    @Test
    fun addingMonthsClampsDayToTargetMonthLength() {
        assertEquals("1403/07/30", addJalaliMonths("1403/06/31", 1))
        assertEquals("1404/01/30", addJalaliMonths("1403/12/30", 1))
    }

    @Test
    fun epochDayRoundTripsFirstDayOf1400() {
        val epochDay = epochDayOfMonthStart(1400, 1)
        assertEquals(18707L, epochDay)
        assertEquals(JalaliDate(1400, 1, 1), jalaliFromEpochDay(epochDay))
    }

    @Test
    fun matchesKnownGregorianEpochDaysForRecentNowruzDates() {
        assertEquals(18707L, epochDayOfMonthStart(1400, 1)) // 2021-03-21
        assertEquals(19072L, epochDayOfMonthStart(1401, 1)) // 2022-03-21
        assertEquals(19437L, epochDayOfMonthStart(1402, 1)) // 2023-03-21
        assertEquals(19802L, epochDayOfMonthStart(1403, 1)) // 2024-03-20
        assertEquals(20168L, epochDayOfMonthStart(1404, 1)) // 2025-03-21
        assertEquals(20533L, epochDayOfMonthStart(1405, 1)) // 2026-03-21
    }

    @Test
    fun convertsEpochDaysAcrossLeapAndNonLeapEsfandBoundaries() {
        val leapYearLastDay = epochDayOfMonthStart(1404, 1) - 1
        val nonLeapYearLastDay = epochDayOfMonthStart(1405, 1) - 1

        assertEquals(JalaliDate(1403, 12, 30), jalaliFromEpochDay(leapYearLastDay))
        assertEquals(JalaliDate(1404, 12, 29), jalaliFromEpochDay(nonLeapYearLastDay))
        assertEquals(30, jalaliMonthLength(1403, 12))
        assertEquals(29, jalaliMonthLength(1404, 12))
    }

    @Test
    fun epochDayAndJalaliDateRoundTripAcrossRecentYears() {
        for (year in 1400..1405) {
            for (month in 1..12) {
                val firstDay = epochDayOfMonthStart(year, month)
                assertEquals(JalaliDate(year, month, 1), jalaliFromEpochDay(firstDay))
                val lastDay = firstDay + jalaliMonthLength(year, month) - 1
                assertEquals(
                    JalaliDate(year, month, jalaliMonthLength(year, month)),
                    jalaliFromEpochDay(lastDay)
                )
            }
        }
    }
}
