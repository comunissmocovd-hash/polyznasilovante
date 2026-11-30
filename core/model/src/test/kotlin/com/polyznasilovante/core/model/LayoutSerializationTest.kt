package com.polyznasilovante.core.model

import com.polyznasilovante.core.model.layout.ActionKey
import com.polyznasilovante.core.model.layout.CharKey
import com.polyznasilovante.core.model.layout.KeyAction
import com.polyznasilovante.core.model.layout.KeyboardLayout
import com.polyznasilovante.core.model.layout.LayoutValidator
import com.polyznasilovante.core.model.layout.ShiftState
import com.polyznasilovante.core.model.layout.SpacerKey
import com.polyznasilovante.core.model.layout.resolveHint
import com.polyznasilovante.core.model.layout.resolvePopup
import com.polyznasilovante.core.model.layout.resolveText
import com.polyznasilovante.core.model.result.AppError
import com.polyznasilovante.core.model.result.Outcome
import com.polyznasilovante.core.model.script.Script
import com.polyznasilovante.core.model.serialization.PolyJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LayoutSerializationTest {

    private val sample = """
        {
          "id": "test",
          "name": "Prueba",
          "script": "LATIN",
          "futureField": 123,
          "rows": [
            { "keys": [
              { "type": "char", "text": "a", "popup": ["á", "à", "ä"] },
              { "type": "char", "text": "ß", "shifted": "ẞ" },
              { "type": "spacer" },
              { "type": "action", "action": "BACKSPACE", "width": 1.5 }
            ]}
          ]
        }
    """.trimIndent()

    @Test
    fun decodesPolymorphicKeysAndIgnoresUnknownFields() {
        val result = PolyJson.decode(KeyboardLayout.serializer(), sample, "test.json")
        assertTrue(result is Outcome.Success)
        val layout = (result as Outcome.Success).value
        val keys = layout.rows.single().keys
        assertEquals(4, keys.size)
        assertTrue(keys[0] is CharKey)
        assertTrue(keys[2] is SpacerKey)
        assertEquals(0.5f, keys[2].width)
        assertEquals(KeyAction.BACKSPACE, (keys[3] as ActionKey).action)
        assertTrue(LayoutValidator.validate(layout) is Outcome.Success)
    }

    @Test
    fun roundTripKeepsEverything() {
        val layout = (PolyJson.decode(KeyboardLayout.serializer(), sample, "t") as Outcome.Success).value
        val encoded = (PolyJson.encode(KeyboardLayout.serializer(), layout) as Outcome.Success).value
        val again = (PolyJson.decode(KeyboardLayout.serializer(), encoded, "t") as Outcome.Success).value
        assertEquals(layout, again)
    }

    @Test
    fun brokenJsonIsAParseErrorNotACrash() {
        val result = PolyJson.decode(KeyboardLayout.serializer(), "{ \"id\": ", "roto.json")
        assertTrue((result as Outcome.Failure).error is AppError.Parse)
        val empty = PolyJson.decode(KeyboardLayout.serializer(), "   ", "vacio.json")
        assertTrue((empty as Outcome.Failure).error is AppError.Parse)
    }

    @Test
    fun validatorReportsAllProblems() {
        val bad = KeyboardLayout(
            id = "bad", name = "",
            rows = listOf(
                com.polyznasilovante.core.model.layout.KeyRow(emptyList()),
                com.polyznasilovante.core.model.layout.KeyRow(listOf(CharKey(text = "", width = 0f, popup = listOf("")))),
            ),
        )
        val error = (LayoutValidator.validate(bad) as Outcome.Failure).error as AppError.Validation
        assertEquals(5, error.problems.size)
    }

    @Test
    fun shiftRules() {
        val a = CharKey(text = "a", popup = listOf("á", "ä"))
        assertEquals("A", a.resolveText(ShiftState.ONCE, Script.LATIN))
        assertEquals("a", a.resolveText(ShiftState.OFF, Script.LATIN))
        assertEquals(listOf("Á", "Ä"), a.resolvePopup(ShiftState.LOCKED, Script.LATIN))
        assertEquals("á", a.resolveHint())

        // Sin mayúsculas en el alfabeto: se mantiene.
        assertEquals("ʃ", CharKey(text = "ʃ").resolveText(ShiftState.ONCE, Script.IPA))
        // ß → SS cambiaría la longitud: se conserva salvo que el JSON diga otra cosa.
        assertEquals("ß", CharKey(text = "ß").resolveText(ShiftState.ONCE, Script.LATIN))
        assertEquals("ẞ", CharKey(text = "ß", shifted = "ẞ").resolveText(ShiftState.ONCE, Script.LATIN))
        // Griego: sigma final no tiene mayúscula propia, uppercase() da Σ (misma longitud).
        assertEquals("Σ", CharKey(text = "ς").resolveText(ShiftState.ONCE, Script.GREEK))
        assertNull(CharKey(text = "x").resolveHint())

        // Dígrafos abjasios: Mayús de una vez → «Гә»; Bloq Mayús → «ГӘ».
        val ghe = CharKey(text = "г", popup = listOf("ӷ", "гә"))
        assertEquals(listOf("Ӷ", "Гә"), ghe.resolvePopup(ShiftState.ONCE, Script.CYRILLIC))
        assertEquals(listOf("Ӷ", "ГӘ"), ghe.resolvePopup(ShiftState.LOCKED, Script.CYRILLIC))
    }

    @Test
    fun shiftStateMachine() {
        assertEquals(ShiftState.ONCE, ShiftState.OFF.tapped())
        assertEquals(ShiftState.OFF, ShiftState.ONCE.tapped())
        assertEquals(ShiftState.OFF, ShiftState.LOCKED.tapped())
        assertEquals(ShiftState.OFF, ShiftState.ONCE.afterCharacter())
        assertEquals(ShiftState.LOCKED, ShiftState.LOCKED.afterCharacter())
    }
}
