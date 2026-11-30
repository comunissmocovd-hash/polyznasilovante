package com.polyznasilovante.core.unicode

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UnicodeExplorerTest {

    private val explorer = UnicodeExplorer()

    @Test
    fun blocksDoNotOverlapAndCoverTheRequiredOnes() {
        val ranges = UnicodeBlocks.all.map { it.range }
        for (i in ranges.indices) for (j in i + 1 until ranges.size) {
            assertTrue("${UnicodeBlocks.all[i].id} ∩ ${UnicodeBlocks.all[j].id}", ranges[i].last < ranges[j].first || ranges[j].last < ranges[i].first)
        }
        for (cp in listOf(0x0301, 0x1DC0, 0x0283, 0x1F00, 0x0461, 0xA640, 0x1C90, 0x2D00, 0x1100, 0x05D0, 0x0750)) {
            assertTrue(Integer.toHexString(cp), UnicodeBlocks.blockOf(cp) != null)
        }
    }

    @Test
    fun searchByCodeCharacterAndName() {
        assertEquals("COMBINING ACUTE ACCENT", explorer.search("U+0301").single().name)
        assertEquals(0x0283, explorer.search("0x283").single().codePoint)
        assertEquals(0x0283, explorer.search("ʃ").single().codePoint)
        assertEquals(listOf(0x0283, 0x03B1), explorer.search("ʃα").map { it.codePoint })

        val esh = explorer.search("small letter esh").map { it.codePoint }
        assertTrue(0x0283 in esh)
        // Nombre oficial: GEORGIAN LETTER AN; «mjedruli» y «letra» son alias en español.
        assertTrue(explorer.search("georgian letter an").any { it.codePoint == 0x10D0 })
        assertTrue(explorer.search("mjedruli letra an").any { it.codePoint == 0x10D0 })
        assertTrue(explorer.search("agudo combinante").any { it.codePoint == 0x0301 })
        assertTrue(explorer.search("letra minúscula griega alfa").any { it.codePoint == 0x03B1 })
        assertTrue(explorer.search("").isEmpty())
        assertTrue(explorer.search("U+FFFFFF").isEmpty())
    }

    @Test
    fun charInfoDetails() {
        val e = explorer.info(0x00E9)!!
        assertEquals("U+00E9", e.codeLabel)
        assertEquals(listOf("e", "́"), e.decomposition)
        assertEquals("Latín-1 suplemento", e.block?.labelEs)
        val acute = explorer.info(0x0301)!!
        assertTrue(acute.isMark)
        assertEquals("◌́", acute.display)
        assertTrue(explorer.charactersIn(UnicodeBlocks.all.first { it.id == "cdm" }).size >= 112)
    }
}
