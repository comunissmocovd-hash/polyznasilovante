package com.polyznasilovante.core.unicode

import com.polyznasilovante.core.model.result.Outcome
import com.polyznasilovante.core.model.script.Script
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DiacriticsTest {

    private val catalog = (CombiningCatalog().load() as Outcome.Success).value

    @Test
    fun catalogCoversTheRequiredBlocks() {
        val blocks = catalog.marks.map { it.block }.toSet()
        for (required in listOf(
            "COMBINING_DIACRITICAL_MARKS",
            "COMBINING_DIACRITICAL_MARKS_SUPPLEMENT",
            "CYRILLIC_EXTENDED_A",
            "CYRILLIC_EXTENDED_B",
        )) {
            assertTrue("falta $required", required in blocks)
        }
        // Todo el bloque U+0300–036F salvo el CGJ invisible.
        assertEquals(0x70 - 1, catalog.marks.count { it.block == "COMBINING_DIACRITICAL_MARKS" })
        // Todas son marcas combinantes (las de versiones de Unicode más nuevas que la JVM se omiten).
        assertTrue(catalog.marks.filter { Character.isDefined(it.codePoint) }.all { DiacriticComposer.isMark(it.codePoint) })
    }

    @Test
    fun sectionsFollowCombiningClass() {
        assertEquals(MarkSection.ABOVE, catalog.find("́")?.section)   // agudo
        assertEquals(MarkSection.BELOW, catalog.find("̣")?.section)   // punto inferior
        assertEquals(MarkSection.OVERLAY, catalog.find("̵")?.section) // raya corta superpuesta
        assertEquals(MarkSection.DOUBLE, catalog.find("͡")?.section)  // ligadura doble (t͡ʃ)
        assertEquals(MarkSection.CYRILLIC, catalog.find("҃")?.section) // titlo
        assertEquals("◌́", catalog.find("́")?.display)
        assertEquals("◌͡◌", catalog.find("͡")?.display)
    }

    @Test
    fun favoritesExistInCatalog() {
        for (script in Script.polyglotMembers + Script.ARABIC) {
            val missing = DiacriticComposer.favoritesFor(script).filter { catalog.find(it) == null }
            assertTrue("$script: ${missing.map { Integer.toHexString(it.codePointAt(0)) }}", missing.isEmpty())
        }
    }

    @Test
    fun applyAfterComposesWithNfcAndStacks() {
        val e = DiacriticComposer.applyAfter("cafe", "́", normalize = true)
        assertEquals(1, e.deleteChars)
        assertEquals("é", e.insert)

        // Segunda marca sobre una letra ya precompuesta: NFC reordena y recompone.
        val stacked = DiacriticComposer.applyAfter("é", "̣", normalize = true)
        assertEquals("ẹ́", stacked.insert) // ẹ + agudo

        val raw = DiacriticComposer.applyAfter("e", "́", normalize = false)
        assertEquals("é", raw.insert)

        // Griego politónico: α + psili + agudo → ἄ
        assertEquals("ἄ", DiacriticComposer.applyAfter("α", "̓́", normalize = true).insert)
        // Cirílico: е + diéresis → ё
        assertEquals("ё", DiacriticComposer.applyAfter("е", "̈", normalize = true).insert)
    }

    @Test
    fun markWithoutBaseIsWrittenAlone() {
        assertEquals(DiacriticComposer.Edit(0, "́"), DiacriticComposer.applyAfter("", "́", true))
        assertEquals(DiacriticComposer.Edit(0, "́"), DiacriticComposer.applyAfter("hola ", "́", true))
    }

    @Test
    fun deadKeysAndSpacingForms() {
        assertEquals("ñ", DiacriticComposer.applyDead("n", listOf("̃"), normalize = true))
        assertEquals("ǘ", DiacriticComposer.applyDead("u", listOf("̈", "́"), normalize = true))
        assertEquals("´", DiacriticComposer.spacingForm("́"))
        assertEquals(" ̥", DiacriticComposer.spacingForm("̥"))
    }

    @Test
    fun removeLastMarkUndoesEvenPrecomposed() {
        assertEquals("e", DiacriticComposer.removeLastMark("caf" + "é", true)?.insert)
        assertEquals("ẹ", DiacriticComposer.removeLastMark("ẹ́", true)?.insert)
        assertNull(DiacriticComposer.removeLastMark("abc", true))
        assertNull(DiacriticComposer.removeLastMark("", true))
    }

    @Test
    fun arabicMarksIncludingCaronAndCircumflex() {
        val caron = catalog.find("\u065A")!!
        val circumflex = catalog.find("\u065B")!!
        assertEquals(MarkSection.ARABIC, caron.section)
        assertEquals("ARABIC VOWEL SIGN INVERTED SMALL V ABOVE", circumflex.name)
        // Las marcas árabes se muestran sobre tatweel, no sobre el círculo punteado.
        assertEquals("\u0640\u065A", caron.display)
        assertEquals("◌\u0301", DiacriticComposer.displayOf("\u0301"))
        assertTrue(catalog.bySection.getValue(MarkSection.ARABIC).size > 100)
        // Se combinan con la letra anterior como cualquier marca.
        assertEquals("ب\u065A", DiacriticComposer.applyAfter("ب", "\u065A", normalize = true).insert)
    }
}
