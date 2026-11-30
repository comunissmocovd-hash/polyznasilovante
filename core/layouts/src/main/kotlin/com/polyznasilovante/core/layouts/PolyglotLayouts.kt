package com.polyznasilovante.core.layouts

import com.polyznasilovante.core.model.layout.CharKey
import com.polyznasilovante.core.model.layout.KeyboardLayout
import com.polyznasilovante.core.model.layout.LayoutValidator
import com.polyznasilovante.core.model.script.Script

/**
 * Equivalencias aproximadas (por sonido o por origen) entre los alfabetos del modo Políglota.
 * Cada fila: latín, AFI, griego, cirílico, georgiano; `null` si no hay equivalente claro.
 */
object PolyglotHomologs {

    private val ORDER = listOf(Script.LATIN, Script.IPA, Script.GREEK, Script.CYRILLIC, Script.GEORGIAN)

    private val ROWS: List<List<String?>> = listOf(
        listOf("a", "ɑ", "α", "а", "ა"),
        listOf("b", "b", "β", "б", "ბ"),
        listOf("v", "ʋ", "β", "в", "ვ"),
        listOf("g", "ɡ", "γ", "г", "გ"),
        listOf("d", "d", "δ", "д", "დ"),
        listOf("ð", "ð", "δ", null, null),
        listOf("e", "ɛ", "ε", "е", "ე"),
        listOf("ē", "eː", "η", "ѣ", "ჱ"),
        listOf("z", "z", "ζ", "з", "ზ"),
        listOf("þ", "θ", "θ", "ѳ", "თ"),
        listOf("i", "i", "ι", "и", "ი"),
        listOf("k", "k", "κ", "к", "კ"),
        listOf("l", "l", "λ", "л", "ლ"),
        listOf("m", "m", "μ", "м", "მ"),
        listOf("n", "n", "ν", "н", "ნ"),
        listOf("x", "ks", "ξ", "ѯ", null),
        listOf("o", "ɔ", "ο", "о", "ო"),
        listOf("ō", "oː", "ω", "ѡ", "ჵ"),
        listOf("p", "p", "π", "п", "პ"),
        listOf("r", "ɾ", "ρ", "р", "რ"),
        listOf("s", "s", "σ", "с", "ს"),
        listOf("t", "t", "τ", "т", "ტ"),
        listOf("u", "u", "υ", "у", "უ"),
        listOf("f", "ɸ", "φ", "ф", "ფ"),
        listOf("h", "x", "χ", "х", "ხ"),
        listOf("h", "h", null, "һ", "ჰ"),
        listOf("q", "q", "ϙ", "қ", "ყ"),
        listOf("y", "y", "υ", "ү", "ჳ"),
        listOf("j", "j", "ϳ", "й", "ჲ"),
        listOf("š", "ʃ", "ϣ", "ш", "შ"),
        listOf("ž", "ʒ", null, "ж", "ჟ"),
        listOf("č", "tʃ", null, "ч", "ჩ"),
        listOf("c", "ts", null, "ц", "ც"),
        listOf("ǆ", "dz", "ϫ", "ѕ", "ძ"),
        listOf("ğ", "ɣ", "γ", "ғ", "ღ"),
        listOf("ǰ", "dʒ", null, "џ", "ჯ"),
        listOf("ps", "ps", "ψ", "ѱ", null),
    )

    /** Equivalentes de [text] en los otros alfabetos de [members], sin repetir. */
    fun homologsOf(text: String, script: Script, members: List<Script>): List<String> {
        val column = ORDER.indexOf(script).takeIf { it >= 0 } ?: return emptyList()
        val lower = text.lowercase()
        return ROWS.filter { row -> row.getOrNull(column) == lower }
            .flatMap { row ->
                ORDER.mapIndexedNotNull { index, other ->
                    if (other == script || other !in members) null else row.getOrNull(index)
                }
            }
            .filter { it != lower }
            .distinct()
    }
}

object PolyglotLayouts {

    /**
     * La distribución del alfabeto elegido con los equivalentes de los demás alfabetos activos
     * al principio de cada pulsación larga. Las variantes propias se conservan detrás.
     */
    fun enrich(layout: KeyboardLayout, script: Script, members: List<Script>): KeyboardLayout =
        layout.copy(
            id = layout.id,
            rows = layout.rows.map { row ->
                row.copy(
                    keys = row.keys.map { key ->
                        if (key is CharKey) {
                            val extra = PolyglotHomologs.homologsOf(key.text, script, members)
                            if (extra.isEmpty()) {
                                key
                            } else {
                                // Si hay pista (dígito, letra tradicional) se mantiene la primera.
                                val keepFirst = key.popup.take(if (key.popup.firstOrNull()?.firstOrNull()?.isDigit() == true) 1 else 0)
                                val merged = (keepFirst + extra + key.popup.drop(keepFirst.size))
                                    .distinct()
                                    .filter { it != key.text }
                                    .take(LayoutValidator.MAX_POPUP_VARIANTS)
                                key.copy(popup = merged, hint = key.hint ?: keepFirst.firstOrNull() ?: extra.first())
                            }
                        } else {
                            key
                        }
                    },
                )
            },
        )

    /** Id de la distribución base para cada alfabeto del modo Políglota. */
    fun layoutIdFor(script: Script): String = when (script) {
        Script.LATIN -> "latin"
        Script.IPA -> "ipa"
        Script.GREEK -> "greek"
        Script.CYRILLIC -> "cyrillic"
        Script.GEORGIAN -> "georgian"
        Script.ARABIC -> "arabic"
        Script.HEBREW -> "hebrew"
        Script.HANGUL -> "hangul"
    }
}
