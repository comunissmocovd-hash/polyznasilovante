package com.polyznasilovante.core.unicode

import com.polyznasilovante.core.model.emoji.EmojiCategory
import com.polyznasilovante.core.model.emoji.SkinTone
import com.polyznasilovante.core.model.result.Outcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EmojiCatalogTest {

    private val catalog = (EmojiCatalog().load() as Outcome.Success).value

    @Test
    fun containsEmoji18() {
        assertEquals("18.0", catalog.emojiVersion)
        val new = catalog.entries.filter { it.version >= 18f }.map { it.value }
        // 9 conceptos nuevos; las 10 variantes de tono de los pulgares van dentro de su emoji base.
        assertEquals(listOf("🫫", "🫹", "🫺", "🫌", "🫝", "🛙", "🪋", "🪌", "🪍").sorted(), new.sorted())
        val thumb = catalog.find("🫹")!!
        assertTrue(thumb.supportsSkinTone)
        assertEquals("🫹🏽", thumb.withTone(SkinTone.MEDIUM))
        assertEquals("faro", catalog.find("🛙")?.localName)
    }

    @Test
    fun everyCategoryHasEmojiAndNoComponents() {
        for (category in EmojiCategory.entries) {
            assertTrue(category.name, catalog.byCategory[category].orEmpty().isNotEmpty())
        }
        // Los tonos sueltos (componentes) no se listan.
        assertTrue(catalog.entries.none { it.value == "🏽" })
        assertTrue(catalog.entries.size > 1900)
    }

    @Test
    fun toneVariantsResolveToTheirBase() {
        assertEquals("👋", catalog.find("👋🏿")?.value)
        assertEquals("❤️", catalog.find("❤")?.value) // sin selector de variación
    }

    @Test
    fun searchInSpanishIgnoresAccentsAndCase() {
        val hearts = catalog.search("Corazon rojo").map { it.value }
        assertTrue(hearts.first(), "❤️" in hearts.take(3))
        assertTrue("🛙" in catalog.search("faro").map { it.value })
        assertTrue("🫝" in catalog.search("pickle").map { it.value }) // también en inglés
        assertTrue(catalog.search("   ").isEmpty())
        assertTrue(catalog.search("zzzzqqq").isEmpty())
    }
}
