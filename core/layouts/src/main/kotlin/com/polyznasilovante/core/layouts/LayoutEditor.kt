package com.polyznasilovante.core.layouts

import com.polyznasilovante.core.model.layout.CharKey
import com.polyznasilovante.core.model.layout.KeyRow
import com.polyznasilovante.core.model.layout.KeySpec
import com.polyznasilovante.core.model.layout.KeyboardLayout
import com.polyznasilovante.core.model.layout.LayoutValidator
import com.polyznasilovante.core.model.result.AppError
import com.polyznasilovante.core.model.result.Outcome

/** Posición de una tecla en la distribución. */
data class KeyPosition(val row: Int, val index: Int)

/**
 * Operaciones del editor de teclas. Todas validan el resultado: si una edición dejaría
 * la distribución en mal estado (fila vacía, ancho imposible…) se devuelve el error y
 * la distribución original queda intacta.
 */
object LayoutEditor {

    private fun KeyboardLayout.keyAt(position: KeyPosition): KeySpec? =
        rows.getOrNull(position.row)?.keys?.getOrNull(position.index)

    private fun outOfRange(position: KeyPosition): Outcome.Failure =
        Outcome.Failure(AppError.Validation("editor", listOf("no hay tecla en la fila ${position.row + 1}, posición ${position.index + 1}")))

    private fun KeyboardLayout.mapRows(transform: (Int, List<KeySpec>) -> List<KeySpec>): KeyboardLayout =
        copy(rows = rows.mapIndexed { index, row -> row.copy(keys = transform(index, row.keys)) })

    private fun commit(edited: KeyboardLayout): Outcome<KeyboardLayout> = LayoutValidator.validate(edited)

    /** Intercambia dos teclas (pueden estar en filas distintas). */
    fun swap(layout: KeyboardLayout, a: KeyPosition, b: KeyPosition): Outcome<KeyboardLayout> {
        val keyA = layout.keyAt(a) ?: return outOfRange(a)
        val keyB = layout.keyAt(b) ?: return outOfRange(b)
        if (a == b) return Outcome.Success(layout)
        return commit(
            layout.mapRows { rowIndex, keys ->
                keys.mapIndexed { index, key ->
                    when (KeyPosition(rowIndex, index)) {
                        a -> keyB
                        b -> keyA
                        else -> key
                    }
                }
            },
        )
    }

    /** Mueve una tecla a otra posición (desplazando a las demás). */
    fun move(layout: KeyboardLayout, from: KeyPosition, to: KeyPosition): Outcome<KeyboardLayout> {
        val key = layout.keyAt(from) ?: return outOfRange(from)
        if (to.row !in layout.rows.indices) return outOfRange(to)
        val rows = layout.rows.map { it.keys.toMutableList() }
        rows[from.row].removeAt(from.index)
        val target = to.index.coerceIn(0, rows[to.row].size)
        rows[to.row].add(target, key)
        return commit(layout.copy(rows = layout.rows.mapIndexed { i, row -> row.copy(keys = rows[i]) }))
    }

    fun replace(layout: KeyboardLayout, position: KeyPosition, key: KeySpec): Outcome<KeyboardLayout> {
        layout.keyAt(position) ?: return outOfRange(position)
        return commit(
            layout.mapRows { rowIndex, keys ->
                if (rowIndex != position.row) keys else keys.mapIndexed { i, k -> if (i == position.index) key else k }
            },
        )
    }

    /** Cambia texto, Mayús y variantes de una tecla de letra. Las variantes vacías se descartan. */
    fun editChar(
        layout: KeyboardLayout,
        position: KeyPosition,
        text: String,
        shifted: String?,
        popup: List<String>,
    ): Outcome<KeyboardLayout> {
        val current = layout.keyAt(position) as? CharKey
            ?: return Outcome.Failure(AppError.Validation("editor", listOf("la tecla elegida no es de letra")))
        val cleanPopup = popup.map { it.trim() }.filter { it.isNotEmpty() && it != text }.distinct()
        return replace(
            layout,
            position,
            current.copy(text = text, shifted = shifted?.takeIf { it.isNotEmpty() }, popup = cleanPopup, label = null, hint = null),
        )
    }

    fun setWidth(layout: KeyboardLayout, position: KeyPosition, width: Float): Outcome<KeyboardLayout> {
        val key = layout.keyAt(position) ?: return outOfRange(position)
        val resized: KeySpec = when (key) {
            is CharKey -> key.copy(width = width)
            is com.polyznasilovante.core.model.layout.ActionKey -> key.copy(width = width)
            is com.polyznasilovante.core.model.layout.SpacerKey -> key.copy(width = width)
        }
        return replace(layout, position, resized)
    }

    fun insert(layout: KeyboardLayout, position: KeyPosition, key: KeySpec): Outcome<KeyboardLayout> {
        if (position.row !in layout.rows.indices) return outOfRange(position)
        return commit(
            layout.mapRows { rowIndex, keys ->
                if (rowIndex != position.row) keys else keys.toMutableList().apply { add(position.index.coerceIn(0, size), key) }
            },
        )
    }

    fun remove(layout: KeyboardLayout, position: KeyPosition): Outcome<KeyboardLayout> {
        layout.keyAt(position) ?: return outOfRange(position)
        return commit(
            layout.mapRows { rowIndex, keys ->
                if (rowIndex != position.row) keys else keys.filterIndexed { i, _ -> i != position.index }
            },
        )
    }

    fun addRow(layout: KeyboardLayout, at: Int, row: KeyRow = KeyRow(listOf(CharKey(text = "?")))): Outcome<KeyboardLayout> =
        commit(layout.copy(rows = layout.rows.toMutableList().apply { add(at.coerceIn(0, size), row) }))

    fun removeRow(layout: KeyboardLayout, index: Int): Outcome<KeyboardLayout> {
        if (index !in layout.rows.indices) return outOfRange(KeyPosition(index, 0))
        return commit(layout.copy(rows = layout.rows.filterIndexed { i, _ -> i != index }))
    }
}
