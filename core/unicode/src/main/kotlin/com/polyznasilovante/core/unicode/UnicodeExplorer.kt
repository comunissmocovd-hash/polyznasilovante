package com.polyznasilovante.core.unicode

import java.text.Normalizer

/** Bloque Unicode que el explorador puede recorrer. */
data class UnicodeBlockInfo(val id: String, val labelEs: String, val range: IntRange)

/** Bloques del teclado (los pedidos y los de símbolos que usan sus pestañas). */
object UnicodeBlocks {
    val all: List<UnicodeBlockInfo> = listOf(
        UnicodeBlockInfo("basic_latin", "Latín básico", 0x0020..0x007E),
        UnicodeBlockInfo("latin1", "Latín-1 suplemento", 0x00A0..0x00FF),
        UnicodeBlockInfo("latin_a", "Latín extendido-A", 0x0100..0x017F),
        UnicodeBlockInfo("latin_b", "Latín extendido-B", 0x0180..0x024F),
        UnicodeBlockInfo("ipa", "Extensiones AFI", 0x0250..0x02AF),
        UnicodeBlockInfo("modifiers", "Letras modificadoras", 0x02B0..0x02FF),
        UnicodeBlockInfo("cdm", "Diacríticos combinantes", 0x0300..0x036F),
        UnicodeBlockInfo("greek", "Griego y copto", 0x0370..0x03FF),
        UnicodeBlockInfo("cyrillic", "Cirílico", 0x0400..0x04FF),
        UnicodeBlockInfo("cyrillic_sup", "Cirílico suplemento", 0x0500..0x052F),
        UnicodeBlockInfo("hebrew", "Hebreo", 0x0590..0x05FF),
        UnicodeBlockInfo("arabic", "Árabe", 0x0600..0x06FF),
        UnicodeBlockInfo("arabic_sup", "Árabe suplemento", 0x0750..0x077F),
        UnicodeBlockInfo("georgian", "Georgiano", 0x10A0..0x10FF),
        UnicodeBlockInfo("hangul_jamo", "Hangul jamo", 0x1100..0x11FF),
        UnicodeBlockInfo("cdm_ext", "Diacríticos combinantes extendidos", 0x1AB0..0x1AFF),
        UnicodeBlockInfo("cyrillic_c", "Cirílico extendido-C", 0x1C80..0x1C8F),
        UnicodeBlockInfo("georgian_ext", "Georgiano extendido (mtavruli)", 0x1C90..0x1CBF),
        UnicodeBlockInfo("phonetic", "Extensiones fonéticas", 0x1D00..0x1D7F),
        UnicodeBlockInfo("phonetic_sup", "Extensiones fonéticas suplemento", 0x1D80..0x1DBF),
        UnicodeBlockInfo("cdm_sup", "Diacríticos combinantes suplemento", 0x1DC0..0x1DFF),
        UnicodeBlockInfo("latin_additional", "Latín extendido adicional", 0x1E00..0x1EFF),
        UnicodeBlockInfo("greek_ext", "Griego extendido", 0x1F00..0x1FFF),
        UnicodeBlockInfo("punctuation", "Puntuación general", 0x2000..0x206F),
        UnicodeBlockInfo("super_sub", "Superíndices y subíndices", 0x2070..0x209F),
        UnicodeBlockInfo("currency", "Símbolos de moneda", 0x20A0..0x20CF),
        UnicodeBlockInfo("letterlike", "Símbolos tipo letra", 0x2100..0x214F),
        UnicodeBlockInfo("number_forms", "Formas numéricas", 0x2150..0x218F),
        UnicodeBlockInfo("arrows", "Flechas", 0x2190..0x21FF),
        UnicodeBlockInfo("math", "Operadores matemáticos", 0x2200..0x22FF),
        UnicodeBlockInfo("enclosed", "Alfanuméricos encerrados", 0x2460..0x24FF),
        UnicodeBlockInfo("latin_c", "Latín extendido-C", 0x2C60..0x2C7F),
        UnicodeBlockInfo("georgian_sup", "Georgiano suplemento (nuskhuri)", 0x2D00..0x2D2F),
        UnicodeBlockInfo("cyrillic_a", "Cirílico extendido-A", 0x2DE0..0x2DFF),
        UnicodeBlockInfo("cyrillic_b", "Cirílico extendido-B", 0xA640..0xA69F),
        UnicodeBlockInfo("latin_d", "Latín extendido-D", 0xA720..0xA7FF),
        UnicodeBlockInfo("latin_e", "Latín extendido-E", 0xAB30..0xAB6F),
        UnicodeBlockInfo("latin_f", "Latín extendido-F", 0x10780..0x107BF),
        UnicodeBlockInfo("latin_g", "Latín extendido-G", 0x1DF00..0x1DFFF),
        UnicodeBlockInfo("cyrillic_d", "Cirílico extendido-D", 0x1E030..0x1E08F),
    )

    fun blockOf(codePoint: Int): UnicodeBlockInfo? = all.firstOrNull { codePoint in it.range }
}

/** Un carácter con todo lo que muestra la ficha del explorador. */
data class CharInfo(
    val codePoint: Int,
    val name: String,
    val block: UnicodeBlockInfo?,
) {
    val text: String get() = String(Character.toChars(codePoint))
    val codeLabel: String get() = "U+" + Integer.toHexString(codePoint).uppercase().padStart(4, '0')
    val isMark: Boolean get() = DiacriticComposer.isMark(codePoint)

    /** Para mostrar las marcas combinantes sobre un círculo punteado. */
    val display: String get() = if (isMark) "◌$text" else text

    /** Descomposición canónica (NFD) si es distinta del carácter: «é» → «e + ◌́». */
    val decomposition: List<String>
        get() {
            val nfd = Normalizer.normalize(text, Normalizer.Form.NFD)
            if (nfd == text) return emptyList()
            return nfd.codePoints().toArray().map { String(Character.toChars(it)) }
        }
}

/**
 * Índice de nombres de los bloques del teclado y búsqueda.
 *
 * @param nameOf nombre Unicode del punto de código (en Android y la JVM, `Character::getName`),
 *   o `null` si no está asignado en este dispositivo.
 */
class UnicodeExplorer(
    private val blocks: List<UnicodeBlockInfo> = UnicodeBlocks.all,
    private val nameOf: (Int) -> String? = { cp -> runCatching { Character.getName(cp) }.getOrNull() },
) {
    /** Se calcula una sola vez y bajo demanda (unas 7.000 entradas). */
    private val index: List<CharInfo> by lazy {
        blocks.flatMap { block ->
            block.range.mapNotNull { cp -> nameOf(cp)?.let { CharInfo(cp, it, block) } }
        }
    }

    fun charactersIn(block: UnicodeBlockInfo): List<CharInfo> = index.filter { it.block == block }

    fun info(codePoint: Int): CharInfo? =
        index.firstOrNull { it.codePoint == codePoint }
            ?: nameOf(codePoint)?.let { CharInfo(codePoint, it, UnicodeBlocks.blockOf(codePoint)) }

    /**
     * Acepta:
     * - un código: «U+0301», «u+1f600», «0x0283», «0283»;
     * - un carácter pegado: «ʃ» (o varios: se listan todos);
     * - palabras del nombre en inglés: «small letter esh», «acute».
     */
    fun search(query: String, limit: Int = 200): List<CharInfo> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()

        CODE_PATTERN.matchEntire(trimmed)?.let { match ->
            val cp = match.groupValues[2].toIntOrNull(16)
            val exact = cp?.let(::info)
            // «0283» también podría ser una palabra; si no existe como código, se busca por nombre.
            if (exact != null || match.groupValues[1].isNotEmpty()) return listOfNotNull(exact)
        }

        val codePoints = trimmed.codePoints().toArray()
        val looksLikeCharacters = codePoints.size <= 8 && codePoints.none { Character.isLetterOrDigit(it) && it < 0x80 }
        if (looksLikeCharacters) {
            val found = codePoints.distinct().mapNotNull(::info)
            if (found.isNotEmpty()) return found
        }

        val terms = fold(trimmed).split(' ', '-', '_').filter { it.isNotBlank() }.map { ALIASES[it] ?: it }
        return index.asSequence()
            .filter { info -> terms.all { term -> info.name.contains(term) } }
            .sortedBy { info -> if (terms.all { term -> info.name.split(' ').contains(term) }) 0 else 1 }
            .take(limit)
            .toList()
    }

    private companion object {
        val CODE_PATTERN = Regex("^(U\\+|u\\+|0x|0X)?([0-9A-Fa-f]{2,6})$")

        /** Mayúsculas y sin tildes, como los nombres Unicode. */
        fun fold(text: String): String =
            Normalizer.normalize(text, Normalizer.Form.NFD)
                .filterNot { Character.getType(it) == Character.NON_SPACING_MARK.toInt() }
                .uppercase()

        /** Palabras en español → palabra del nombre Unicode (inglés). */
        val ALIASES = mapOf(
            "AGUDO" to "ACUTE", "GRAVE" to "GRAVE", "TILDE" to "TILDE", "DIERESIS" to "DIAERESIS",
            "CIRCUNFLEJO" to "CIRCUMFLEX", "CEDILLA" to "CEDILLA", "PUNTO" to "DOT", "ANILLO" to "RING",
            "MACRON" to "MACRON", "BREVE" to "BREVE", "CARON" to "CARON", "OGONEK" to "OGONEK",
            "GANCHO" to "HOOK", "BARRA" to "STROKE", "COMBINANTE" to "COMBINING", "ENCIMA" to "ABOVE",
            "DEBAJO" to "BELOW", "DOBLE" to "DOUBLE", "LETRA" to "LETTER", "MINUSCULA" to "SMALL",
            "MAYUSCULA" to "CAPITAL", "LATINA" to "LATIN", "LATIN" to "LATIN", "GRIEGA" to "GREEK",
            "GRIEGO" to "GREEK", "CIRILICA" to "CYRILLIC", "CIRILICO" to "CYRILLIC", "HEBREA" to "HEBREW",
            "HEBREO" to "HEBREW", "ARABE" to "ARABIC", "GEORGIANA" to "GEORGIAN", "GEORGIANO" to "GEORGIAN",
            "MKHEDRULI" to "GEORGIAN", "MJEDRULI" to "GEORGIAN", "MTAVRULI" to "MTAVRULI", "COPTA" to "COPTIC",
            "COPTO" to "COPTIC", "MONEDA" to "SIGN", "SIGNO" to "SIGN", "FLECHA" to "ARROW",
            "SUPERINDICE" to "SUPERSCRIPT", "SUBINDICE" to "SUBSCRIPT", "MODIFICADORA" to "MODIFIER",
            "NUMERO" to "NUMBER", "ROMANO" to "ROMAN", "CIRCULO" to "CIRCLED",
            "ALFA" to "ALPHA", "TETA" to "THETA", "FI" to "PHI", "JI" to "CHI", "RO" to "RHO",
        )
    }
}
