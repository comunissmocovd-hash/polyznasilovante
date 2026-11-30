package com.polyznasilovante.core.model.tab

import com.polyznasilovante.core.model.script.Script
import kotlinx.serialization.Serializable

enum class TabKind {
    /** Letras de un único alfabeto. */
    LETTERS,
    /** Latín + AFI + griego + cirílico + mjedruli con selector rápido. */
    POLYGLOT,
    DIACRITICS,
    NUMBERS,
    SYMBOLS,
    EMOJI,
    CLIPBOARD,
}

/**
 * Pestañas de la barra superior del teclado. El orden y la visibilidad
 * los decide el usuario en ajustes; este es el orden por defecto.
 */
@Serializable
enum class KeyboardTab(
    val kind: TabKind,
    val script: Script?,
    val defaultLabel: String,
    /** Id del JSON de distribución, o `null` si el panel no es una cuadrícula de teclas. */
    val layoutId: String?,
) {
    LATIN(TabKind.LETTERS, Script.LATIN, "ABC", "latin"),
    IPA(TabKind.LETTERS, Script.IPA, "ɐʃ", "ipa"),
    GREEK(TabKind.LETTERS, Script.GREEK, "Ελ", "greek"),
    CYRILLIC(TabKind.LETTERS, Script.CYRILLIC, "Кир", "cyrillic"),
    GEORGIAN(TabKind.LETTERS, Script.GEORGIAN, "ქა", "georgian"),
    POLYGLOT(TabKind.POLYGLOT, null, "⊕", null),
    ARABIC(TabKind.LETTERS, Script.ARABIC, "عر", "arabic"),
    HEBREW(TabKind.LETTERS, Script.HEBREW, "עב", "hebrew"),
    HANGUL(TabKind.LETTERS, Script.HANGUL, "한", "hangul"),
    DIACRITICS(TabKind.DIACRITICS, null, "◌́", null),
    NUMBERS(TabKind.NUMBERS, null, "123", "numbers"),
    SYMBOLS(TabKind.SYMBOLS, null, "∑€", null),
    EMOJI(TabKind.EMOJI, null, "😀", null),
    CLIPBOARD(TabKind.CLIPBOARD, null, "📋", null),
    ;

    val isLetters: Boolean get() = kind == TabKind.LETTERS || kind == TabKind.POLYGLOT

    /** Si la barra de diacríticos tiene sentido en esta pestaña. */
    val acceptsDiacritics: Boolean
        get() = kind == TabKind.POLYGLOT || script?.acceptsDiacritics == true

    companion object {
        fun forScript(script: Script): KeyboardTab? = entries.firstOrNull { it.script == script }
    }
}

/** Subpestañas del panel de símbolos. */
@Serializable
enum class SymbolSection(val defaultLabel: String, val layoutId: String) {
    PUNCTUATION(",.?", "symbols_punctuation"),
    UNITS("m²", "symbols_units"),
    MATH("±∑", "symbols_math"),
    CURRENCY("€$", "symbols_currency"),
    ORDINALS("º§", "symbols_ordinals"),
}
