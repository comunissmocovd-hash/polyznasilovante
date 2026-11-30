package com.polyznasilovante.core.layouts

import com.polyznasilovante.core.model.layout.ActionKey
import com.polyznasilovante.core.model.layout.CharKey
import com.polyznasilovante.core.model.layout.KeyAction
import com.polyznasilovante.core.model.layout.KeyRow
import com.polyznasilovante.core.model.layout.KeyboardLayout
import com.polyznasilovante.core.model.layout.SpacerKey
import com.polyznasilovante.core.model.script.Script

/**
 * Distribuciones escritas en código. Se usan solo si un JSON falta o está roto,
 * para que el teclado nunca se quede en blanco.
 */
object FallbackLayouts {

    private fun chars(letters: String): List<CharKey> =
        letters.codePoints().toArray().map { CharKey(text = String(Character.toChars(it))) }

    val qwerty: KeyboardLayout = KeyboardLayout(
        id = "fallback_qwerty",
        name = "QWERTY (respaldo)",
        script = Script.LATIN,
        rows = listOf(
            KeyRow(chars("qwertyuiop")),
            KeyRow(listOf(SpacerKey(0.5f)) + chars("asdfghjkl") + SpacerKey(0.5f)),
            KeyRow(
                listOf(ActionKey(KeyAction.SHIFT, width = 1.5f)) +
                    chars("zxcvbnm") +
                    ActionKey(KeyAction.BACKSPACE, width = 1.5f),
            ),
        ),
    )

    val numbers: KeyboardLayout = KeyboardLayout(
        id = "fallback_numbers",
        name = "Números (respaldo)",
        rows = listOf(
            KeyRow(chars("123+")),
            KeyRow(chars("456-")),
            KeyRow(chars("789") + ActionKey(KeyAction.BACKSPACE)),
            KeyRow(chars(",0.=")),
        ),
    )

    fun forId(id: String): KeyboardLayout =
        if (id == "numbers" || id.startsWith("symbols")) numbers else qwerty
}
