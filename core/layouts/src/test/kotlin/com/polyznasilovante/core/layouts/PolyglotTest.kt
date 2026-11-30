package com.polyznasilovante.core.layouts

import com.polyznasilovante.core.model.layout.CharKey
import com.polyznasilovante.core.model.layout.LayoutValidator
import com.polyznasilovante.core.model.result.Outcome
import com.polyznasilovante.core.model.script.Script
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PolyglotTest {

    private val members = Script.polyglotMembers

    @Test
    fun homologsAcrossScripts() {
        assertEquals(listOf("ɑ", "α", "а", "ა"), PolyglotHomologs.homologsOf("a", Script.LATIN, members))
        assertTrue("ш" in PolyglotHomologs.homologsOf("ʃ", Script.IPA, members))
        assertTrue("შ" in PolyglotHomologs.homologsOf("ш", Script.CYRILLIC, members))
        // Solo los alfabetos activos.
        assertEquals(listOf("α"), PolyglotHomologs.homologsOf("a", Script.LATIN, listOf(Script.LATIN, Script.GREEK)))
        // Mayúscula de la tecla: se busca por su minúscula.
        assertTrue("α" in PolyglotHomologs.homologsOf("A", Script.LATIN, members))
    }

    @Test
    fun enrichedLayoutsStayValidAndKeepDigitHints() {
        val loader = LayoutLoader()
        for (script in members) {
            val base = (loader.load(PolyglotLayouts.layoutIdFor(script)) as Outcome.Success).value
            val enriched = PolyglotLayouts.enrich(base, script, members)
            assertTrue(script.name, LayoutValidator.validate(enriched) is Outcome.Success)
        }
        val latin = PolyglotLayouts.enrich((loader.load("latin") as Outcome.Success).value, Script.LATIN, members)
        val keys = latin.rows.flatMap { it.keys }.filterIsInstance<CharKey>()
        val q = keys.first { it.text == "q" }
        assertEquals("1", q.popup.first())            // el dígito sigue siendo la pista
        assertTrue("ყ" in q.popup)
        val a = keys.first { it.text == "a" }
        assertEquals(listOf("ɑ", "α", "а", "ა"), a.popup.take(4))
    }
}
