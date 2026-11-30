package com.polyznasilovante.core.unicode

import com.polyznasilovante.core.model.script.Script
import java.text.BreakIterator
import java.text.Normalizer

/**
 * Aplica diacríticos a texto. Todo es puro y sin estado: el motor del teclado decide
 * cuándo llamar y qué hacer con el resultado.
 */
object DiacriticComposer {

    /** Sustitución a aplicar antes del cursor. */
    data class Edit(val deleteChars: Int, val insert: String)

    fun isMark(codePoint: Int): Boolean = when (Character.getType(codePoint)) {
        Character.NON_SPACING_MARK.toInt(),
        Character.ENCLOSING_MARK.toInt(),
        Character.COMBINING_SPACING_MARK.toInt(),
        -> true
        else -> false
    }

    /** Todo el texto es una o más marcas combinantes. */
    fun isOnlyMarks(text: String): Boolean =
        text.isNotEmpty() && text.codePoints().allMatch { isMark(it) }

    fun nfc(text: String): String = Normalizer.normalize(text, Normalizer.Form.NFC)

    /** Último grafema (letra + marcas) antes del cursor. */
    fun lastCluster(before: String): String {
        if (before.isEmpty()) return ""
        val iterator = BreakIterator.getCharacterInstance()
        iterator.setText(before)
        val start = iterator.preceding(before.length).takeIf { it != BreakIterator.DONE } ?: 0
        return before.substring(start)
    }

    /**
     * Modo «después de la letra»: añade [marks] al último grafema.
     * Si no hay letra delante (inicio, espacio, salto de línea) la marca se escribe sola.
     */
    fun applyAfter(before: String, marks: String, normalize: Boolean): Edit {
        val cluster = lastCluster(before)
        val base = cluster.takeIf { it.isNotEmpty() && !it.first().isWhitespace() }
            ?: return Edit(0, marks)
        val combined = base + marks
        return Edit(base.length, if (normalize) nfc(combined) else combined)
    }

    /** Modo tecla muerta: la letra recibe las marcas pendientes. */
    fun applyDead(letter: String, pending: List<String>, normalize: Boolean): String {
        val combined = letter + pending.joinToString("")
        return if (normalize) nfc(combined) else combined
    }

    /**
     * Quita la última marca del último grafema (para deshacer un diacrítico recién puesto,
     * incluso si NFC lo convirtió en una letra precompuesta: «é» → «e»).
     * Devuelve `null` si el grafema no tiene marcas.
     */
    fun removeLastMark(before: String, normalize: Boolean): Edit? {
        val cluster = lastCluster(before)
        if (cluster.isEmpty()) return null
        val decomposed = Normalizer.normalize(cluster, Normalizer.Form.NFD)
        val cps = decomposed.codePoints().toArray()
        if (cps.size < 2 || !isMark(cps.last())) return null
        val rest = buildString { cps.dropLast(1).forEach { appendCodePoint(it) } }
        return Edit(cluster.length, if (normalize) nfc(rest) else rest)
    }

    /** Forma «espaciadora» de una marca para tecla muerta + espacio (´ ` ^ ~ ¨…). */
    fun spacingForm(mark: String): String = SPACING[mark] ?: (NO_BREAK_SPACE + mark)

    private const val NO_BREAK_SPACE = " "

    private val SPACING = mapOf(
        "̀" to "`", "́" to "´", "̂" to "^", "̃" to "~", "̄" to "¯",
        "̆" to "˘", "̇" to "˙", "̈" to "¨", "̊" to "˚", "̋" to "˝",
        "̌" to "ˇ", "̧" to "¸", "̨" to "˛", "͂" to "῀", "̓" to "᾿",
        "̔" to "῾", "ͅ" to "ͺ",
    )

    /** Marcas del árabe (bloques Arabic y Arabic Extended-A/B). */
    fun isArabicMark(codePoint: Int): Boolean =
        codePoint in 0x0610..0x061A || codePoint in 0x064B..0x065F || codePoint == 0x0670 ||
            codePoint in 0x06D6..0x06ED || codePoint in 0x0898..0x089F || codePoint in 0x08CA..0x08FF

    /** Cómo se muestra una marca suelta: sobre tatweel (ـ) si es árabe; si no, sobre un círculo punteado. */
    fun displayOf(mark: String): String {
        val first = mark.codePointAt(0)
        return if (isArabicMark(first)) "\u0640$mark" else "\u25CC$mark"
    }

    /** Marcas más usadas por alfabeto, para la barra rápida. */
    fun favoritesFor(script: Script?): List<String> = when (script) {
        Script.ARABIC -> ARABIC_FAVORITES
        Script.IPA -> IPA_FAVORITES
        Script.GREEK -> GREEK_FAVORITES
        Script.CYRILLIC -> CYRILLIC_FAVORITES
        Script.GEORGIAN -> GEORGIAN_FAVORITES
        else -> LATIN_FAVORITES
    }

    private fun marks(vararg cps: Int) = cps.map { String(Character.toChars(it)) }

    private val LATIN_FAVORITES = marks(
        0x0301, 0x0300, 0x0302, 0x0308, 0x0303, 0x0304, 0x0306, 0x030C, 0x0327, 0x0328,
        0x030A, 0x030B, 0x0307, 0x0323, 0x0331, 0x0326, 0x031B, 0x0309, 0x030F, 0x0311,
    )
    private val IPA_FAVORITES = marks(
        0x0303, 0x0325, 0x032C, 0x0329, 0x032F, 0x032A, 0x033A, 0x033B, 0x033C, 0x0324,
        0x0330, 0x0339, 0x031C, 0x031F, 0x0320, 0x0318, 0x0319, 0x031D, 0x031E, 0x031A,
        0x030A, 0x0308, 0x033D, 0x0361, 0x035C, 0x0334, 0x0306, 0x0318,
    ).distinct()
    private val GREEK_FAVORITES = marks(0x0301, 0x0300, 0x0342, 0x0313, 0x0314, 0x0345, 0x0308, 0x0304, 0x0306)
    private val CYRILLIC_FAVORITES = marks(
        0x0301, 0x0300, 0x0308, 0x0306, 0x0304, 0x0311, 0x0483, 0x0484, 0x0485, 0x0486, 0x0487,
        0x2DE0, 0x2DE1, 0x2DE2, 0x2DE3, 0xA66F, 0xA67C, 0xA67D,
    )
    /**
     * Harakat, shadda, sukun, alif volada, madda, hamzas, y las vocales «v» del kurdo y otras lenguas:
     * U+065A (carón árabe, v pequeña encima) y U+065B (circunflejo árabe, v invertida encima).
     */
    private val ARABIC_FAVORITES = marks(
        0x064E, 0x064B, 0x064F, 0x064C, 0x0650, 0x064D, 0x0651, 0x0652, 0x0670, 0x0653, 0x0654, 0x0655,
        0x065A, 0x065B, 0x065C, 0x0656, 0x0657, 0x0658, 0x0659, 0x065D, 0x065E, 0x065F,
    )
    private val GEORGIAN_FAVORITES = marks(0x0301, 0x0300, 0x0302, 0x0304, 0x0303, 0x0308, 0x0323)
}
