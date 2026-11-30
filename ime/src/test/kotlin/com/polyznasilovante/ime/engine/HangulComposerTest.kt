package com.polyznasilovante.ime.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.Normalizer

class HangulComposerTest {

    // Teclas dubeolsik (jamo iniciales y vocales).
    private val keys = mapOf(
        'r' to "ᄀ", 'R' to "ᄁ", 's' to "ᄂ", 'e' to "ᄃ", 'f' to "ᄅ", 'a' to "ᄆ",
        'q' to "ᄇ", 't' to "ᄉ", 'd' to "ᄋ", 'w' to "ᄌ", 'g' to "ᄒ", 'x' to "ᄐ",
        'k' to "ᅡ", 'o' to "ᅢ", 'j' to "ᅥ", 'h' to "ᅩ", 'n' to "ᅮ", 'l' to "ᅵ",
        'm' to "ᅳ", 'u' to "ᅧ", 'p' to "ᅦ",
    )

    private fun typeKeys(sequence: String, compose: Boolean = true): String {
        val text = StringBuilder()
        for (c in sequence) {
            val jamo = keys.getValue(c)
            val edit = HangulComposer.input(text.toString(), jamo, compose)
            text.setLength(text.length - edit.deleteChars)
            text.append(edit.insert)
        }
        return text.toString()
    }

    @Test
    fun composesCommonWords() {
        assertEquals("한글", typeKeys("gksrmf"))
        assertEquals("안녕", typeKeys("dkssud"))
        assertEquals("사과", typeKeys("tkrhk"))     // ㅗ+ㅏ → ㅘ
        assertEquals("닭", typeKeys("ekfr"))        // ㄹ+ㄱ → ㄺ
        assertEquals("닭이", typeKeys("ekfrdl"))    // ㅇ no forma final doble con ㄺ: empieza sílaba
        assertEquals("달기", typeKeys("ekfrl"))     // ㄺ + ㅣ → 달 + 기
        assertEquals("가가", typeKeys("rkrk"))      // la final salta a la sílaba siguiente
        assertEquals("까", typeKeys("Rk"))
    }

    @Test
    fun withoutCompositionKeepsConjoiningJamoInTheBlock() {
        val raw = typeKeys("gksrmf", compose = false)
        assertTrue(raw.codePoints().allMatch { it in 0x1100..0x11FF })
        // L V T L V T: ᄒ ᅡ ᆫ ᄀ ᅳ ᆯ
        assertEquals("한글", raw)
        assertEquals("한글", Normalizer.normalize(raw, Normalizer.Form.NFC))
    }

    @Test
    fun vowelAfterNonHangulOrAloneIsJustAppended() {
        assertEquals("aᅡ", HangulComposer.input("a", "ᅡ", compose = true).let { "a".dropLast(it.deleteChars) + it.insert })
        val alone = HangulComposer.input("", "ᅡ", compose = true)
        assertEquals(0, alone.deleteChars)
        assertEquals("ᅡ", alone.insert)
    }

    @Test
    fun backspaceRemovesOneJamoAtATime() {
        val first = HangulComposer.deleteLastJamo("한")!!
        assertEquals("하", first.insert)
        assertEquals("ᄒ", HangulComposer.deleteLastJamo("하")!!.insert)
        assertEquals("달", HangulComposer.deleteLastJamo("닭")!!.insert)
        assertNull(HangulComposer.deleteLastJamo("a"))
    }

    @Test
    fun handlesOnlySingleInitialOrVowel() {
        assertTrue(HangulComposer.handles("ᄀ"))
        assertTrue(HangulComposer.handles("ᅡ"))
        assertFalse(HangulComposer.handles("ᆨ"))
        assertFalse(HangulComposer.handles("가"))
        assertFalse(HangulComposer.handles("ab"))
    }
}
