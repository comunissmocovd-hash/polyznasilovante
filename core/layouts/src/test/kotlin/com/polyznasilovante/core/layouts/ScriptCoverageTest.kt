package com.polyznasilovante.core.layouts

import com.polyznasilovante.core.model.layout.CharKey
import com.polyznasilovante.core.model.layout.KeyboardLayout
import com.polyznasilovante.core.model.result.Outcome
import com.polyznasilovante.core.model.script.Script
import com.polyznasilovante.core.model.tab.KeyboardTab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Comprueba que las distribuciones cubren los bloques Unicode pedidos
 * y que cada alfabeto solo contiene letras de sus propios bloques.
 */
class ScriptCoverageTest {

    private val loader = LayoutLoader()

    private fun load(id: String): KeyboardLayout {
        val result = loader.load(id)
        assertTrue("$id: ${(result as? Outcome.Failure)?.error?.message}", result is Outcome.Success)
        return (result as Outcome.Success).value
    }

    private fun KeyboardLayout.allText(): List<String> = rows.flatMap { row ->
        row.keys.filterIsInstance<CharKey>().flatMap { listOfNotNull(it.text, it.shifted) + it.popup }
    }

    private fun KeyboardLayout.codePoints(): Set<Int> =
        allText().flatMap { it.codePoints().toArray().toList() }.toSet()

    /** Bloques con letras que deben aparecer en alguna distribución (los combinantes van en la fase 5). */
    private val requiredBlocks = mapOf(
        "Latin-1 Supplement" to 0x0080..0x00FF,
        "Latin Extended-A" to 0x0100..0x017F,
        "Latin Extended-B" to 0x0180..0x024F,
        "IPA Extensions" to 0x0250..0x02AF,
        "Spacing Modifier Letters" to 0x02B0..0x02FF,
        "Phonetic Extensions" to 0x1D00..0x1D7F,
        "Phonetic Extensions Supplement" to 0x1D80..0x1DBF,
        "Latin Extended Additional" to 0x1E00..0x1EFF,
        "Latin Extended-C" to 0x2C60..0x2C7F,
        "Latin Extended-D" to 0xA720..0xA7FF,
        "Latin Extended-F" to 0x10780..0x107BF,
        "Latin Extended-G" to 0x1DF00..0x1DFFF,
        "Greek and Coptic" to 0x0370..0x03FF,
        "Greek Extended" to 0x1F00..0x1FFF,
        "Cyrillic" to 0x0400..0x04FF,
        "Cyrillic Supplement" to 0x0500..0x052F,
        "Cyrillic Extended-B" to 0xA640..0xA69F,
        "Cyrillic Extended-C" to 0x1C80..0x1C8F,
        "Arabic" to 0x0600..0x06FF,
        "Arabic Supplement" to 0x0750..0x077F,
        "Hebrew" to 0x0590..0x05FF,
        "Hangul Jamo" to 0x1100..0x11FF,
        "Georgian" to 0x10A0..0x10FF,
        "Georgian Extended" to 0x1C90..0x1CBF,
        "Georgian Supplement" to 0x2D00..0x2D2F,
    )

    /** Rangos permitidos para las letras de cada alfabeto (U+02B9 es la forma NFC del signo numeral griego U+0374). */
    private val allowed: Map<Script, List<IntRange>> = mapOf(
        Script.LATIN to listOf(0x0041..0x024F, 0x0250..0x02FF, 0x1D00..0x1DBF, 0x1E00..0x1EFF, 0x2C60..0x2C7F, 0xA720..0xA7FF, 0xAB30..0xAB6F),
        Script.IPA to listOf(0x0041..0x024F, 0x0250..0x02FF, 0x0370..0x03FF, 0x2070..0x209F, 0x1D00..0x1DBF, 0x2C60..0x2C7F, 0xA700..0xA7FF, 0xAB30..0xAB6F, 0x10780..0x107BF, 0x1DF00..0x1DFFF),
        Script.GREEK to listOf(0x00B5..0x00B5, 0x02B9..0x02B9, 0x0370..0x03FF, 0x1F00..0x1FFF),
        Script.CYRILLIC to listOf(0x0400..0x052F, 0x1C80..0x1C8F, 0xA640..0xA69F),
        Script.GEORGIAN to listOf(0x10A0..0x10FF, 0x1C90..0x1CBF, 0x2D00..0x2D2F),
        Script.ARABIC to listOf(0x0600..0x06FF, 0x0750..0x077F),
        Script.HEBREW to listOf(0x0590..0x05FF, 0xFB1D..0xFB4F),
        Script.HANGUL to listOf(0x1100..0x11FF),
    )

    private val letterLayouts = KeyboardTab.entries.filter { it.script != null }.mapNotNull { it.layoutId }

    @Test
    fun everyAlphabetHasItsLayout() {
        assertEquals(8, letterLayouts.size)
        letterLayouts.forEach { load(it) }
        load("numbers")
    }

    @Test
    fun everyCodePointIsAssigned() {
        for (id in letterLayouts + "numbers") {
            // Si la JVM es más antigua que algún bloque (p. ej. JDK 17 = Unicode 13), ese bloque no se puede comprobar aquí.
            val undefined = load(id).codePoints()
                .filter { Character.UnicodeBlock.of(it) != null }
                .filterNot { Character.isDefined(it) }
            assertTrue("$id tiene puntos de código sin asignar: ${undefined.map { Integer.toHexString(it) }}", undefined.isEmpty())
        }
    }

    @Test
    fun requiredBlocksAreCovered() {
        val all = letterLayouts.flatMap { load(it).codePoints() }.toSet()
        val missing = requiredBlocks.filter { (_, range) -> all.none { it in range } }.keys
        assertTrue("Bloques sin ningún carácter: $missing", missing.isEmpty())
    }

    @Test
    fun lettersStayInTheirScriptBlocks() {
        for (tab in KeyboardTab.entries) {
            val script = tab.script ?: continue
            val id = tab.layoutId ?: continue
            val ranges = allowed.getValue(script)
            val letters = load(id).codePoints().filter { Character.isLetter(it) }
            val foreign = letters.filterNot { cp -> ranges.any { cp in it } }
            assertTrue("$id contiene letras ajenas: ${foreign.map { "U+" + Integer.toHexString(it).uppercase() }}", foreign.isEmpty())
        }
    }

    @Test
    fun georgianShiftIsMtavruliAndArabicShiftIsHarakat() {
        val georgian = load("georgian").rows.flatMap { it.keys }.filterIsInstance<CharKey>()
        assertTrue(georgian.all { key -> key.shifted?.codePointAt(0) == key.text.codePointAt(0) - 0x10D0 + 0x1C90 })

        val arabicShifted = load("arabic").rows.flatMap { it.keys }.filterIsInstance<CharKey>().mapNotNull { it.shifted }
        val harakat = 0x064B..0x0655
        assertTrue(arabicShifted.count { it.codePointAt(0) in harakat } >= 10)
        // Carón (v pequeña) y circunflejo (v invertida) árabes en la capa de Mayús.
        assertTrue("\u065A" in arabicShifted && "\u065B" in arabicShifted)
    }

    @Test
    fun everyCyrillicLowercaseLetterIsReachable() {
        // Regresión: la ҩ abjasia (U+04A9) faltaba. Toda minúscula de Cyrillic (U+0400–04FF)
        // y Cyrillic Supplement (U+0500–052F) debe estar en alguna tecla o variante.
        val present = load("cyrillic").codePoints()
        val missing = (0x0400..0x052F).filter { cp ->
            Character.getType(cp) == Character.LOWERCASE_LETTER.toInt() && cp !in present
        }
        assertTrue("Faltan: ${missing.map { String(Character.toChars(it)) }}", missing.isEmpty())
    }
}
