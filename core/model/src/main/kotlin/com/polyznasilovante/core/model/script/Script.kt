package com.polyznasilovante.core.model.script

import kotlinx.serialization.Serializable

enum class TextDirection { LTR, RTL }

/**
 * Alfabetos del teclado.
 *
 * @property isoCode código ISO 15924 (IPA usa Latn con la variante fonética).
 * @property hasCase si Mayús produce otra letra (en georgiano, Mjedruli → Mtavruli).
 * @property acceptsDiacritics si la barra de diacríticos está disponible.
 * @property inPolyglot si puede formar parte del modo Políglota.
 */
@Serializable
enum class Script(
    val isoCode: String,
    val direction: TextDirection,
    val hasCase: Boolean,
    val acceptsDiacritics: Boolean,
    val inPolyglot: Boolean,
    val nativeName: String,
) {
    LATIN("Latn", TextDirection.LTR, hasCase = true, acceptsDiacritics = true, inPolyglot = true, nativeName = "Latina"),
    IPA("Latn-fonipa", TextDirection.LTR, hasCase = false, acceptsDiacritics = true, inPolyglot = true, nativeName = "AFI"),
    GREEK("Grek", TextDirection.LTR, hasCase = true, acceptsDiacritics = true, inPolyglot = true, nativeName = "Ελληνικά"),
    CYRILLIC("Cyrl", TextDirection.LTR, hasCase = true, acceptsDiacritics = true, inPolyglot = true, nativeName = "Кириллица"),
    GEORGIAN("Geor", TextDirection.LTR, hasCase = true, acceptsDiacritics = true, inPolyglot = true, nativeName = "მხედრული"),
    ARABIC("Arab", TextDirection.RTL, hasCase = false, acceptsDiacritics = false, inPolyglot = false, nativeName = "العربية"),
    HEBREW("Hebr", TextDirection.RTL, hasCase = false, acceptsDiacritics = false, inPolyglot = false, nativeName = "עברית"),
    HANGUL("Hang", TextDirection.LTR, hasCase = false, acceptsDiacritics = false, inPolyglot = false, nativeName = "한글 자모"),
    ;

    val isRtl: Boolean get() = direction == TextDirection.RTL

    companion object {
        val polyglotMembers: List<Script> = entries.filter { it.inPolyglot }
    }
}
