package com.polyznasilovante.core.layouts

import com.polyznasilovante.core.model.layout.CharKey
import com.polyznasilovante.core.model.layout.KeyboardLayout
import com.polyznasilovante.core.model.result.AppError
import com.polyznasilovante.core.model.result.Outcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LayoutEditorTest {

    private val latin: KeyboardLayout = (LayoutLoader().load("latin") as Outcome.Success).value
    private fun KeyboardLayout.text(row: Int, index: Int) = (rows[row].keys[index] as CharKey).text
    private fun Outcome<KeyboardLayout>.ok() = (this as Outcome.Success).value

    @Test
    fun swapAndMove() {
        val swapped = LayoutEditor.swap(latin, KeyPosition(0, 0), KeyPosition(1, 0)).ok()
        assertEquals("a", swapped.text(0, 0))
        assertEquals("q", swapped.text(1, 0))

        val moved = LayoutEditor.move(latin, KeyPosition(0, 0), KeyPosition(0, 9)).ok()
        assertEquals("w", moved.text(0, 0))
        assertEquals("q", moved.text(0, 9))
        assertEquals(latin.rows[0].keys.size, moved.rows[0].keys.size)
    }

    @Test
    fun editCharCleansVariants() {
        val edited = LayoutEditor.editChar(latin, KeyPosition(1, 9), "ñ", "Ñ", listOf(" ń ", "", "ñ", "ń", "ŋ")).ok()
        val key = edited.rows[1].keys[9] as CharKey
        assertEquals(listOf("ń", "ŋ"), key.popup)
        assertEquals("Ñ", key.shifted)
    }

    @Test
    fun invalidEditsAreRejectedWithoutChangingTheLayout() {
        val empty = LayoutEditor.editChar(latin, KeyPosition(0, 0), "", null, emptyList())
        assertTrue((empty as Outcome.Failure).error is AppError.Validation)
        val tooWide = LayoutEditor.setWidth(latin, KeyPosition(0, 0), 50f)
        assertTrue(tooWide is Outcome.Failure)
        assertTrue(LayoutEditor.swap(latin, KeyPosition(9, 9), KeyPosition(0, 0)) is Outcome.Failure)
        assertTrue(LayoutEditor.editChar(latin, KeyPosition(2, 0), "x", null, emptyList()) is Outcome.Failure) // es Mayús

        // Vaciar una fila no se permite.
        var row = latin
        repeat(latin.rows[0].keys.size - 1) { row = LayoutEditor.remove(row, KeyPosition(0, 0)).ok() }
        assertTrue(LayoutEditor.remove(row, KeyPosition(0, 0)) is Outcome.Failure)
    }

    @Test
    fun insertAndRows() {
        val inserted = LayoutEditor.insert(latin, KeyPosition(0, 10), CharKey(text = "ç")).ok()
        assertEquals("ç", inserted.text(0, 10))
        val withRow = LayoutEditor.addRow(latin, 0).ok()
        assertEquals(latin.rows.size + 1, withRow.rows.size)
        assertEquals(latin.rows.size, LayoutEditor.removeRow(withRow, 0).ok().rows.size)
    }
}
