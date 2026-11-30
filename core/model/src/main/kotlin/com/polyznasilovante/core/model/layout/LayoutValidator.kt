package com.polyznasilovante.core.model.layout

import com.polyznasilovante.core.model.result.AppError
import com.polyznasilovante.core.model.result.Outcome

/**
 * Comprueba que una distribución se puede pintar sin sorpresas.
 * Devuelve todos los problemas a la vez, no solo el primero.
 */
object LayoutValidator {

    const val MIN_KEY_WIDTH = 0.1f
    const val MAX_KEY_WIDTH = 10f
    const val MIN_ROW_HEIGHT = 0.3f
    const val MAX_ROW_HEIGHT = 3f
    const val MAX_ROWS = 8
    const val MAX_POPUP_VARIANTS = 32

    fun validate(layout: KeyboardLayout): Outcome<KeyboardLayout> {
        val problems = buildList {
            if (layout.id.isBlank()) add("el id está vacío")
            if (layout.name.isBlank()) add("el nombre está vacío")
            if (layout.rows.isEmpty()) add("no tiene filas")
            if (layout.rows.size > MAX_ROWS) add("tiene ${layout.rows.size} filas (máximo $MAX_ROWS)")

            layout.rows.forEachIndexed { rowIndex, row ->
                val r = rowIndex + 1
                if (row.keys.isEmpty()) add("la fila $r está vacía")
                if (row.height !in MIN_ROW_HEIGHT..MAX_ROW_HEIGHT) add("la fila $r tiene una altura no válida (${row.height})")
                if (row.keys.isNotEmpty() && row.keys.all { it is SpacerKey }) add("la fila $r solo tiene huecos")

                row.keys.forEachIndexed { keyIndex, key ->
                    val where = "fila $r, tecla ${keyIndex + 1}"
                    if (key.width !in MIN_KEY_WIDTH..MAX_KEY_WIDTH) add("$where: ancho no válido (${key.width})")
                    if (key is CharKey) {
                        if (key.text.isEmpty()) add("$where: no escribe nada")
                        if (key.shifted?.isEmpty() == true) add("$where: el texto con Mayús está vacío")
                        if (key.popup.any { it.isEmpty() }) add("$where: hay variantes vacías")
                        if (key.popup.size > MAX_POPUP_VARIANTS) add("$where: demasiadas variantes (${key.popup.size})")
                    }
                }
            }
        }
        return if (problems.isEmpty()) {
            Outcome.Success(layout)
        } else {
            Outcome.Failure(AppError.Validation(source = layout.id.ifBlank { "distribución sin id" }, problems = problems))
        }
    }
}
