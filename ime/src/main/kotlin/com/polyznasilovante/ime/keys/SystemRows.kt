package com.polyznasilovante.ime.keys

import com.polyznasilovante.core.model.layout.ActionKey
import com.polyznasilovante.core.model.layout.CharKey
import com.polyznasilovante.core.model.layout.KeyAction
import com.polyznasilovante.core.model.layout.KeyRow
import com.polyznasilovante.core.model.layout.KeyboardLayout
import com.polyznasilovante.core.model.layout.SpacerKey
import com.polyznasilovante.core.model.script.Script
import com.polyznasilovante.core.model.tab.KeyboardTab

/** Filas que el teclado añade a las distribuciones: números opcionales y fila inferior. */
object SystemRows {

    private val digitPopups = mapOf(
        "1" to listOf("¹", "₁", "½", "⅓", "¼", "⅛"),
        "2" to listOf("²", "₂", "⅔"),
        "3" to listOf("³", "₃", "¾", "⅜"),
        "4" to listOf("⁴", "₄", "⅘"),
        "5" to listOf("⁵", "₅", "⅝"),
        "6" to listOf("⁶", "₆"),
        "7" to listOf("⁷", "₇", "⅞"),
        "8" to listOf("⁸", "₈", "∞"),
        "9" to listOf("⁹", "₉"),
        "0" to listOf("⁰", "₀", "°", "∅"),
    )

    val numberRow: KeyRow = KeyRow(
        keys = (1..9).map { it.toString() }.plus("0").map { digit ->
            CharKey(text = digit, popup = digitPopups[digit].orEmpty(), hint = "")
        },
        height = 0.85f,
    )

    /** Coma propia del alfabeto: la árabe es «،». */
    fun comma(script: Script?): String = if (script == Script.ARABIC) "،" else ","

    /** Variantes de la coma según el alfabeto. */
    fun commaPopup(script: Script?): List<String> = when (script) {
        Script.ARABIC -> listOf("؛", "؟", ",", "«", "»", "٪", "٫", "٬", "؍", "۔")
        Script.HEBREW -> listOf(";", ":", "?", "!", "\"", "'", "׳", "״", "־", "׃")
        Script.GREEK -> listOf("·", ";", ":", "!", "«", "»", "\"", "'", "-")
        else -> listOf(";", ":", "¿", "?", "¡", "!", "\"", "'", "-")
    }

    /** Variantes del punto según el alfabeto. */
    fun periodPopup(script: Script?): List<String> = when (script) {
        // Signos numéricos árabes (van delante de las cifras y se extienden sobre o bajo ellas).
        Script.ARABIC -> listOf("۔", "؟", "…", "!", "\u0600", "\u0601", "\u0602", "\u0603", "\u0604", "\u0605", "\u0890", "\u0891", "\u08E2")
        Script.GREEK -> listOf(";", "·", "…", "!", "/", "@", "#")
        else -> listOf("…", "·", "•", "?", "!", "/", "@", "#")
    }

    /**
     * Fila inferior. En letras, la primera tecla lleva a números; en números, vuelve a letras.
     * La tecla de la izquierda de la coma abre los emoji (pulsación larga: diacríticos).
     */
    fun bottomRow(tab: KeyboardTab, script: Script?): KeyRow {
        val toggle = if (tab == KeyboardTab.NUMBERS) {
            ActionKey(KeyAction.TAB_LETTERS, label = "ABC", width = 1.5f)
        } else {
            ActionKey(KeyAction.TAB_NUMBERS, label = "?123", width = 1.5f)
        }
        val comma = comma(script)
        // En Políglota, una tecla extra recorre los alfabetos (⊕) y el espacio se estrecha.
        val polyglot = tab == KeyboardTab.POLYGLOT
        return KeyRow(
            listOfNotNull(
                toggle,
                if (polyglot) ActionKey(KeyAction.NEXT_SCRIPT, label = "⊕", width = 1f) else null,
                ActionKey(KeyAction.TAB_EMOJI, label = "☺", width = 1f),
                CharKey(text = comma, popup = commaPopup(script)),
                ActionKey(KeyAction.SPACE, width = if (polyglot) 3f else 4f),
                CharKey(text = ".", popup = periodPopup(script)),
                ActionKey(KeyAction.ENTER, width = 1.5f),
            ),
        )
    }

    /** Filas completas que se pintan para una pestaña de teclas. */
    fun compose(layout: KeyboardLayout, tab: KeyboardTab, showNumberRow: Boolean): List<KeyRow> = buildList {
        if (showNumberRow && tab.isLetters) add(numberRow)
        addAll(layout.rows)
        if (layout.includeSystemRow) add(bottomRow(tab, layout.script ?: tab.script))
    }

    /** Teclado de búsqueda de emoji: letras latinas y una fila propia (✕ cerrar, espacio, ✓ terminar). */
    fun emojiSearchLayout(latin: KeyboardLayout): KeyboardLayout = latin.copy(
        id = "emoji_search",
        includeSystemRow = false,
        rows = latin.rows + KeyRow(
            listOf(
                ActionKey(KeyAction.TAB_EMOJI, label = "✕", width = 1.5f),
                ActionKey(KeyAction.SPACE, width = 7f),
                ActionKey(KeyAction.ENTER, label = "✓", width = 1.5f),
            ),
        ),
    )

    /**
     * Teclado partido (horizontal en tablets o móviles grandes): se abre un hueco central en cada fila,
     * justo donde el ancho acumulado pasa de la mitad. La fila inferior no se parte (el espacio la cruza).
     */
    fun split(rows: List<KeyRow>, gapWidth: Float = 2.5f): List<KeyRow> = rows.mapIndexed { index, row ->
        val isBottom = index == rows.lastIndex && row.keys.any { (it as? ActionKey)?.action == KeyAction.SPACE }
        if (isBottom || row.keys.size < 2) return@mapIndexed row
        val total = row.keys.sumOf { it.width.toDouble() }
        var accumulated = 0.0
        var cut = row.keys.size / 2
        for ((i, key) in row.keys.withIndex()) {
            if (accumulated + key.width / 2.0 >= total / 2.0) {
                cut = i
                break
            }
            accumulated += key.width
        }
        row.copy(keys = row.keys.take(cut) + SpacerKey(gapWidth) + row.keys.drop(cut))
    }
}
