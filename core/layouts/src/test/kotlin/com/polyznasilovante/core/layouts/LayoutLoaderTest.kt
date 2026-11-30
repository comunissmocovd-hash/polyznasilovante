package com.polyznasilovante.core.layouts

import com.polyznasilovante.core.model.layout.CharKey
import com.polyznasilovante.core.model.layout.LayoutValidator
import com.polyznasilovante.core.model.result.AppError
import com.polyznasilovante.core.model.result.Outcome
import com.polyznasilovante.core.model.script.Script
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LayoutLoaderTest {

    private val loader = LayoutLoader()
    private val source = ClasspathLayoutSource()

    @Test
    fun latinLoadsAndIsValid() {
        val layout = (loader.load("latin") as Outcome.Success).value
        assertEquals(Script.LATIN, layout.script)
        assertEquals(3, layout.rows.size)
        val firstRow = layout.rows.first().keys.filterIsInstance<CharKey>()
        // La fila superior lleva el dígito como primera variante (pista de la esquina).
        assertEquals((1..9).map { it.toString() } + "0", firstRow.map { it.popup.first() })
        assertTrue(layout.rows[1].keys.filterIsInstance<CharKey>().any { it.text == "ñ" })
    }

    @Test
    fun everyBundledLayoutThatExistsIsValid() {
        for (id in LayoutIndex.bundled.filter(source::exists)) {
            val result = loader.load(id)
            assertTrue("$id: ${(result as? Outcome.Failure)?.error?.message}", result is Outcome.Success)
        }
    }

    @Test
    fun missingLayoutFallsBackWithReason() {
        val loaded = loader.loadOrFallback("does_not_exist")
        assertTrue(loaded.isFallback)
        assertTrue(loaded.problem is AppError.NotFound)
        assertTrue(LayoutValidator.validate(loaded.layout) is Outcome.Success)
    }

    @Test
    fun pathTraversalIsRejected() {
        assertTrue((source.read("../etc/passwd") as Outcome.Failure).error is AppError.NotFound)
        assertFalse(source.exists("../latin"))
    }

    @Test
    fun brokenOrMismatchedJsonFallsBack() {
        val broken = LayoutLoader { Outcome.Success("{ \"id\": \"x\", \"rows\": [ ") }
        assertTrue(broken.loadOrFallback("x").problem is AppError.Parse)

        val wrongId = LayoutLoader { Outcome.Success("""{"id":"other","name":"n","rows":[{"keys":[{"type":"char","text":"a"}]}]}""") }
        assertTrue(wrongId.loadOrFallback("x").problem is AppError.Validation)

        val numbersFallback = broken.loadOrFallback("numbers")
        assertEquals("fallback_numbers", numbersFallback.layout.id)
    }

    @Test
    fun fallbacksAreValid() {
        assertTrue(LayoutValidator.validate(FallbackLayouts.qwerty) is Outcome.Success)
        assertTrue(LayoutValidator.validate(FallbackLayouts.numbers) is Outcome.Success)
    }
}
