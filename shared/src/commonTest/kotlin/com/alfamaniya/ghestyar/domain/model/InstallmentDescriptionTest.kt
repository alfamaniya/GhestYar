package com.alfamaniya.ghestyar.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals

class InstallmentDescriptionTest {
    @Test
    fun countsPersianCharactersAndSkipsCombiningMarksAndJoiners() {
        assertEquals(4, visibleCharacterCount("سَلام"))
        assertEquals(6, visibleCharacterCount("می‌رویم"))
    }

    @Test
    fun countsSupplementaryUnicodeCharactersAsOneVisibleCharacter() {
        assertEquals(1, visibleCharacterCount("😀"))
        assertEquals("😀سلام", takeVisibleCharacters("😀سلامدنیا", 5))
    }

    @Test
    fun truncatesAtVisibleCharacterLimit() {
        assertEquals("سلامدنیا", takeVisibleCharacters("سلامدنیاامروز", 8))
        assertEquals(8, visibleCharacterCount(takeVisibleCharacters("سلامدنیاامروز", 8)))
    }
}
