package com.polyznasilovante.ime.engine

import java.text.BreakIterator

/**
 * Cuánto borrar con cada pulsación de ⌫.
 *
 * - Marcas combinantes (diacríticos, harakat, niqqud) y jamo de hangul: un punto de código cada vez,
 *   para poder corregir una tilde sin borrar la letra.
 * - Emoji con ZWJ, banderas, tonos de piel: el grupo entero, para no dejar trozos sueltos.
 * - Lo demás: un grafema.
 */
object Deletion {

    fun charsToDelete(before: String): Int {
        if (before.isEmpty()) return 0
        val end = before.length
        val lastCodePoint = before.codePointBefore(end)
        val lastLength = Character.charCount(lastCodePoint)
        if (isCombiningMark(lastCodePoint) || isHangulJamo(lastCodePoint)) return lastLength

        val iterator = BreakIterator.getCharacterInstance()
        iterator.setText(before)
        val start = iterator.preceding(end).takeIf { it != BreakIterator.DONE } ?: 0
        return (end - start).coerceAtLeast(lastLength)
    }

    /** Para el deslizamiento de ⌫: espacios finales y luego la palabra anterior. */
    fun charsToDeleteWord(before: String): Int {
        if (before.isEmpty()) return 0
        var index = before.length
        while (index > 0 && before[index - 1].isWhitespace()) index--
        while (index > 0 && !before[index - 1].isWhitespace()) index--
        return (before.length - index).coerceAtLeast(1)
    }

    fun isCombiningMark(codePoint: Int): Boolean = when (Character.getType(codePoint)) {
        Character.NON_SPACING_MARK.toInt(),
        Character.ENCLOSING_MARK.toInt(),
        Character.COMBINING_SPACING_MARK.toInt(),
        -> true
        else -> false
    }

    /** Jamo conjuntivos: Hangul Jamo y sus extensiones A y B. */
    fun isHangulJamo(codePoint: Int): Boolean =
        codePoint in 0x1100..0x11FF || codePoint in 0xA960..0xA97F || codePoint in 0xD7B0..0xD7FF
}
