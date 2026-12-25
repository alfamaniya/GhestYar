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
}
