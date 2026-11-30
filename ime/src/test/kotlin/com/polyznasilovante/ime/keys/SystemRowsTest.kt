package com.polyznasilovante.ime.keys

import com.polyznasilovante.core.layouts.LayoutLoader
import com.polyznasilovante.core.model.layout.CharKey
import com.polyznasilovante.core.model.layout.SpacerKey
import com.polyznasilovante.core.model.result.Outcome
import com.polyznasilovante.core.model.tab.KeyboardTab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SystemRowsTest {

    private val latin = (LayoutLoader().load("latin") as Outcome.Success).value

    @Test
    fun splitOpensAGapInTheMiddleOfEachLetterRow() {
        val rows = SystemRows.compose(latin, KeyboardTab.LATIN, showNumberRow = false)
        val split = SystemRows.split(rows)
        // Fila 1: q w e r t | y u i o p
        val first = split[0].keys
        assertTrue(first[5] is SpacerKey)
        assertEquals("t", (first[4] as CharKey).text)
        assertEquals("y", (first[6] as CharKey).text)
        // La fila inferior (con espacio) no se parte.
        assertEquals(rows.last(), split.last())
        assertTrue(split.dropLast(1).all { row -> row.keys.count { it is SpacerKey } >= 1 })
    }
}
