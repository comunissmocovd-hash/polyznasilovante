package com.polyznasilovante.ime.ui

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import kotlin.math.ceil
import kotlin.math.floor

/** Rejilla de variantes de la pulsación larga, en coordenadas del teclado. */
data class VariantPopup(
    val variants: List<String>,
    val frame: Rect,
    val columns: Int,
    val rows: Int,
    val cellWidth: Float,
    val cellHeight: Float,
    val selected: Int,
) {
    /** Índice de la variante bajo el dedo; fuera de la rejilla, la más cercana. */
    fun indexAt(point: Offset): Int {
        val column = floor((point.x - frame.left) / cellWidth).toInt().coerceIn(0, columns - 1)
        val row = floor((point.y - frame.top) / cellHeight).toInt().coerceIn(0, rows - 1)
        return (row * columns + column).coerceIn(0, variants.lastIndex)
    }

    companion object {
        /**
         * Coloca la rejilla encima de la tecla, centrada y sin salirse del teclado.
         * Si no cabe encima (fila superior), se superpone a la tecla.
         */
        fun layout(variants: List<String>, anchor: Rect, containerWidth: Float, minCellWidth: Float, finger: Offset): VariantPopup? {
            if (variants.isEmpty() || containerWidth <= 0f || anchor.width <= 0f) return null
            val cellWidth = maxOf(anchor.width, minCellWidth).coerceAtMost(containerWidth)
            val cellHeight = anchor.height
            val fit = floor(containerWidth / cellWidth).toInt().coerceAtLeast(1)
            val columns = minOf(variants.size, fit, MAX_COLUMNS)
            val rows = ceil(variants.size / columns.toFloat()).toInt()
            val width = columns * cellWidth
            val height = rows * cellHeight
            val left = (anchor.center.x - width / 2f).coerceIn(0f, (containerWidth - width).coerceAtLeast(0f))
            val top = (anchor.top - height).coerceAtLeast(0f)
            val frame = Rect(left, top, left + width, top + height)
            val draft = VariantPopup(variants, frame, columns, rows, cellWidth, cellHeight, selected = 0)
            return draft.copy(selected = draft.indexAt(finger))
        }

        const val MAX_COLUMNS = 8
    }
}

data class KeyPreview(val text: String, val anchor: Rect)

/** Estado compartido de las capas flotantes del teclado. */
@Stable
class PopupController {
    var popup by mutableStateOf<VariantPopup?>(null)
        private set
    var preview by mutableStateOf<KeyPreview?>(null)
        private set

    /** Ancho del teclado, para no sacar la rejilla por los lados. */
    var containerWidth: Float = 0f

    fun showPreview(text: String, anchor: Rect) {
        if (popup == null) preview = KeyPreview(text, anchor)
    }

    fun hidePreview() {
        preview = null
    }

    /** Devuelve `false` si no hay variantes que mostrar. */
    fun open(variants: List<String>, anchor: Rect, finger: Offset, minCellWidth: Float): Boolean {
        val laidOut = VariantPopup.layout(variants, anchor, containerWidth, minCellWidth, finger) ?: return false
        preview = null
        popup = laidOut
        return true
    }

    fun moveTo(finger: Offset) {
        val current = popup ?: return
        val index = current.indexAt(finger)
        if (index != current.selected) popup = current.copy(selected = index)
    }

    /** Cierra y devuelve la variante elegida, o `null` si no había rejilla. */
    fun close(): String? {
        val chosen = popup?.let { it.variants.getOrNull(it.selected) }
        popup = null
        preview = null
        return chosen
    }
}
