package com.alfamaniya.ghestyar.domain.model

/**
 * Counts user-visible Unicode characters rather than UTF-16 code units.
 * Combining marks, joiners and variation selectors do not consume the limit.
 */
fun visibleCharacterCount(value: String): Int {
    var index = 0
    var count = 0
    while (index < value.length) {
        val codePointLength = codePointLengthAt(value, index)
        val codePoint = value.codePointAtCompat(index)
        if (!isTextExtender(codePoint)) count++
        index += codePointLength
    }
    return count
}

/** Returns a prefix that contains at most [maximum] visible characters. */
fun takeVisibleCharacters(value: String, maximum: Int): String {
    require(maximum >= 0)
    var index = 0
    var count = 0
    while (index < value.length) {
        val codePointLength = codePointLengthAt(value, index)
        val codePoint = value.codePointAtCompat(index)
        if (!isTextExtender(codePoint)) {
            if (count >= maximum) break
            count++
        }
        index += codePointLength
    }
    return value.substring(0, index)
}

private fun codePointLengthAt(value: String, index: Int): Int {
    val first = value[index].code
    return if (
        first in 0xD800..0xDBFF &&
        index + 1 < value.length &&
        value[index + 1].code in 0xDC00..0xDFFF
    ) 2 else 1
}

private fun String.codePointAtCompat(index: Int): Int {
    val first = this[index].code
    if (
        first in 0xD800..0xDBFF &&
        index + 1 < length &&
        this[index + 1].code in 0xDC00..0xDFFF
    ) {
        val second = this[index + 1].code
        return 0x10000 + ((first - 0xD800) shl 10) + (second - 0xDC00)
    }
    return first
}

private fun isTextExtender(codePoint: Int): Boolean =
    codePoint == 0x200C ||
        codePoint == 0x200D ||
        codePoint in 0x0300..0x036F ||
        codePoint in 0x0610..0x061A ||
        codePoint in 0x064B..0x065F ||
        codePoint == 0x0670 ||
        codePoint in 0x06D6..0x06ED ||
        codePoint in 0xFE00..0xFE0F ||
        codePoint in 0x1F3FB..0x1F3FF
