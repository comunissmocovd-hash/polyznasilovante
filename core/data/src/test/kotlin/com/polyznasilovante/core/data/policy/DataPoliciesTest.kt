package com.polyznasilovante.core.data.policy

import com.polyznasilovante.core.model.content.TextMacro
import com.polyznasilovante.core.model.result.AppError
import com.polyznasilovante.core.model.result.Outcome
import com.polyznasilovante.core.model.theme.BuiltInThemes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DataPoliciesTest {

    @Test
    fun clipboardIgnoresSensitiveBlankAndHuge() {
        assertEquals("hola", ClipboardPolicy.acceptOrNull("hola", historyEnabled = true, isSensitive = false))
        assertNull(ClipboardPolicy.acceptOrNull("clave", historyEnabled = true, isSensitive = true))
        assertNull(ClipboardPolicy.acceptOrNull("hola", historyEnabled = false, isSensitive = false))
        assertNull(ClipboardPolicy.acceptOrNull("   ", historyEnabled = true, isSensitive = false))
        assertNull(ClipboardPolicy.acceptOrNull(null, historyEnabled = true, isSensitive = false))
        assertNull(ClipboardPolicy.acceptOrNull("x".repeat(ClipboardPolicy.MAX_CHARS + 1), true, false))
    }

    @Test
    fun macroValidationAndMatching() {
        assertTrue(MacroPolicy.validate(TextMacro(";sh", "ʃ")) is Outcome.Success)
        val bad = MacroPolicy.validate(TextMacro("a b", "")) as Outcome.Failure
        assertEquals(2, (bad.error as AppError.Validation).problems.size)

        val macros = listOf(TextMacro(";sh", "ʃ"), TextMacro(";zh", "ʒ", enabled = false))
        assertEquals("ʃ", MacroPolicy.match("escribe ;sh", macros)?.expansion)
        assertNull(MacroPolicy.match("escribe ;zh", macros))
        assertNull(MacroPolicy.match("escribe ", macros))
        assertNull(MacroPolicy.match("x;sh", macros))
    }

    @Test
    fun themeIdsNeverCollide() {
        val builtIn = BuiltInThemes.all.map { it.id }.toSet()
        assertEquals("user_mi_tema", ThemePolicy.uniqueId("Mi tema", emptySet()))
        assertEquals("user_mi_tema_2", ThemePolicy.uniqueId("Mi tema", setOf("user_mi_tema")))
        assertEquals("user_tema", ThemePolicy.uniqueId("¿¡!?", emptySet()))

        val imported = BuiltInThemes.Midnight.copy(name = "Medianoche copia")
        val prepared = (ThemePolicy.prepareForSave(imported, builtIn, emptySet()) as Outcome.Success).value
        assertFalse(prepared.isBuiltIn)
        assertFalse(prepared.id in builtIn)
        assertTrue(ThemePolicy.prepareForSave(imported.copy(name = " "), builtIn, emptySet()) is Outcome.Failure)
    }

    @Test
    fun recentsSkipControlCharacters() {
        assertTrue(RecentsPolicy.shouldRecord("😀"))
        assertTrue(RecentsPolicy.shouldRecord("◌́"))
        assertFalse(RecentsPolicy.shouldRecord(" "))
        assertFalse(RecentsPolicy.shouldRecord("\u0007"))
    }
}
