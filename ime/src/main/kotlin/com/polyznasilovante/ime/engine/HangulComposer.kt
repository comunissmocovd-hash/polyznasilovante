package com.polyznasilovante.ime.engine

import java.text.Normalizer

/**
 * Autómata dubeolsik sobre jamo conjuntivos (bloque Hangul Jamo).
 *
 * Las teclas escriben iniciales (choseong, L) y vocales (jungseong, V). Según lo que hay
 * antes del cursor, una consonante pasa a final (jongseong, T), se combinan finales dobles
 * (ㄱ+ㅅ → ㄳ) y vocales dobles (ㅗ+ㅏ → ㅘ), y una final «salta» a la sílaba siguiente
 * cuando llega una vocal (각 + ㅏ → 가가). Con [compose] activo el resultado se normaliza
 * a NFC, que une L+V(+T) en sílabas precompuestas (U+AC00…).
 */
object HangulComposer {

    /** Cambio a aplicar: borrar [deleteChars] unidades UTF-16 antes del cursor y escribir [insert]. */
    data class Edit(val deleteChars: Int, val insert: String)

    private const val SYLLABLE_FIRST = 0xAC00
    private const val SYLLABLE_LAST = 0xD7A3

    private val choseongToJongseong = mapOf(
        0x1100 to 0x11A8, 0x1101 to 0x11A9, 0x1102 to 0x11AB, 0x1103 to 0x11AE, 0x1105 to 0x11AF,
        0x1106 to 0x11B7, 0x1107 to 0x11B8, 0x1109 to 0x11BA, 0x110A to 0x11BB, 0x110B to 0x11BC,
        0x110C to 0x11BD, 0x110E to 0x11BE, 0x110F to 0x11BF, 0x1110 to 0x11C0, 0x1111 to 0x11C1,
        0x1112 to 0x11C2,
    )
    private val jongseongToChoseong = choseongToJongseong.entries.associate { (l, t) -> t to l }

    /** Finales dobles: (primera, segunda) → doble. */
    private val compoundFinals = mapOf(
        (0x11A8 to 0x11BA) to 0x11AA, (0x11AB to 0x11BD) to 0x11AC, (0x11AB to 0x11C2) to 0x11AD,
        (0x11AF to 0x11A8) to 0x11B0, (0x11AF to 0x11B7) to 0x11B1, (0x11AF to 0x11B8) to 0x11B2,
        (0x11AF to 0x11BA) to 0x11B3, (0x11AF to 0x11C0) to 0x11B4, (0x11AF to 0x11C1) to 0x11B5,
        (0x11AF to 0x11C2) to 0x11B6, (0x11B8 to 0x11BA) to 0x11B9,
    )
    private val splitFinals = compoundFinals.entries.associate { (pair, compound) -> compound to pair }

    private val compoundVowels = mapOf(
        (0x1169 to 0x1161) to 0x116A, (0x1169 to 0x1162) to 0x116B, (0x1169 to 0x1175) to 0x116C,
        (0x116E to 0x1165) to 0x116F, (0x116E to 0x1166) to 0x1170, (0x116E to 0x1175) to 0x1171,
        (0x1173 to 0x1175) to 0x1174,
    )

    fun isChoseong(cp: Int) = cp in 0x1100..0x115F || cp in 0xA960..0xA97F
    fun isJungseong(cp: Int) = cp in 0x1160..0x11A7 || cp in 0xD7B0..0xD7C6
    fun isJongseong(cp: Int) = cp in 0x11A8..0x11FF || cp in 0xD7CB..0xD7FB
    fun isSyllable(cp: Int) = cp in SYLLABLE_FIRST..SYLLABLE_LAST

    /** Solo se procesan entradas de un único jamo inicial o vocal. */
    fun handles(text: String): Boolean {
        if (text.codePointCount(0, text.length) != 1) return false
        val cp = text.codePointAt(0)
        return isChoseong(cp) || isJungseong(cp)
    }

    /** Sílaba en curso al final del texto, en jamo sueltos. */
    private data class Tail(val original: String, val l: Int?, val v: Int?, val t: Int?)

    private fun tailOf(before: String): Tail {
        if (before.isEmpty()) return Tail("", null, null, null)
        val last = before.codePointBefore(before.length)
        if (isSyllable(last)) {
            val decomposed = Normalizer.normalize(String(Character.toChars(last)), Normalizer.Form.NFD)
            val cps = decomposed.codePoints().toArray()
            return Tail(String(Character.toChars(last)), cps.getOrNull(0), cps.getOrNull(1), cps.getOrNull(2))
        }
        // Jamo sueltos: se lee hacia atrás un patrón L? V? T?
        var index = before.length
        fun peek(): Int? = if (index > 0) before.codePointBefore(index) else null
        fun take(): Int { val cp = before.codePointBefore(index); index -= Character.charCount(cp); return cp }
        val t = peek()?.takeIf(::isJongseong)?.let { take() }
        val v = peek()?.takeIf(::isJungseong)?.let { take() }
        val l = if (v != null) peek()?.takeIf(::isChoseong)?.let { take() } else if (t == null) peek()?.takeIf(::isChoseong)?.let { take() } else null
        // Una T sin V delante no forma sílaba: se trata como texto normal.
        if (t != null && v == null) return Tail("", null, null, null)
        return Tail(before.substring(index), l, v, t)
    }

    private fun build(vararg cps: Int?): String = buildString { cps.filterNotNull().forEach { appendCodePoint(it) } }

    fun input(before: String, jamo: String, compose: Boolean): Edit {
        val cp = jamo.codePointAt(0)
        val tail = tailOf(before)
        val replacement: String = if (isChoseong(cp)) consonant(tail, cp) else vowel(tail, cp)
        val output = if (compose) Normalizer.normalize(replacement, Normalizer.Form.NFC) else replacement
        return Edit(deleteChars = tail.original.length, insert = output)
    }

    private fun consonant(tail: Tail, l: Int): String {
        val (_, tl, tv, tt) = tail
        val asFinal = choseongToJongseong[l]
        return when {
            // L V + C → L V T
            tl != null && tv != null && tt == null && asFinal != null -> build(tl, tv, asFinal)
            // L V T + C → L V TT (final doble)
            tl != null && tv != null && tt != null && asFinal != null && compoundFinals[tt to asFinal] != null ->
                build(tl, tv, compoundFinals[tt to asFinal])
            else -> tail.original + build(l)
        }
    }

    private fun vowel(tail: Tail, v: Int): String {
        val (_, tl, tv, tt) = tail
        return when {
            // L + V → L V
            tl != null && tv == null && tt == null -> build(tl, v)
            // L V + V → L VV (vocal doble)
            tl != null && tv != null && tt == null && compoundVowels[tv to v] != null -> build(tl, compoundVowels[tv to v])
            // L V T + V → L V + L(T) V   (o L V T1 + L(T2) V con final doble)
            tl != null && tv != null && tt != null -> {
                val pair = splitFinals[tt]
                if (pair != null) {
                    val moved = jongseongToChoseong[pair.second]
                    build(tl, tv, pair.first) + build(moved, v)
                } else {
                    val moved = jongseongToChoseong[tt]
                    if (moved != null) build(tl, tv) + build(moved, v) else tail.original + build(v)
                }
            }
            else -> tail.original + build(v)
        }
    }

    /**
     * ⌫ sobre una sílaba precompuesta: quita solo el último jamo (한 → 하 → ᄒ).
     * Devuelve `null` si el último carácter no es una sílaba.
     */
    fun deleteLastJamo(before: String): Edit? {
        if (before.isEmpty()) return null
        val last = before.codePointBefore(before.length)
        if (!isSyllable(last)) return null
        val decomposed = Normalizer.normalize(String(Character.toChars(last)), Normalizer.Form.NFD)
        val cps = decomposed.codePoints().toArray()
        val remaining = cps.dropLast(1)
        // Un final doble pierde solo su segunda parte (닭 → 달).
        val lastCp = cps.last()
        val rebuilt = splitFinals[lastCp]?.let { (first, _) -> remaining + first } ?: remaining
        val text = buildString { rebuilt.forEach { appendCodePoint(it) } }
        return Edit(deleteChars = Character.charCount(last), insert = Normalizer.normalize(text, Normalizer.Form.NFC))
    }
}
