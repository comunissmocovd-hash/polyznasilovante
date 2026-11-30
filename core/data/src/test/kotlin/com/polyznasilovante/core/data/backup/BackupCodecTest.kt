package com.polyznasilovante.core.data.backup

import com.polyznasilovante.core.layouts.LayoutIndex
import com.polyznasilovante.core.layouts.LayoutLoader
import com.polyznasilovante.core.model.content.TextMacro
import com.polyznasilovante.core.model.layout.KeyRow
import com.polyznasilovante.core.model.result.AppError
import com.polyznasilovante.core.model.result.Outcome
import com.polyznasilovante.core.model.settings.KeyboardSettings
import com.polyznasilovante.core.model.theme.BuiltInThemes
import com.polyznasilovante.core.model.theme.duplicate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupCodecTest {

    private val latin = (LayoutLoader().load("latin") as Outcome.Success).value

    private val sample = BackupFile(
        createdAtMillis = 1L,
        settings = KeyboardSettings(keyGapDp = 7f, perAppMemoryEnabled = false),
        themes = listOf(BuiltInThemes.Codex.duplicate("Pergamino").copy(id = "user_pergamino"), BuiltInThemes.Midnight),
        layouts = listOf(latin, latin.copy(id = "klingon"), latin.copy(rows = listOf(KeyRow(emptyList())))),
        macros = listOf(TextMacro(";sh", "ʃ"), TextMacro("a b", "")),
    )

    @Test
    fun roundTripKeepsEverything() {
        val json = (BackupCodec.encode(sample) as Outcome.Success).value
        assertEquals(sample, (BackupCodec.decode(json) as Outcome.Success).value)
    }

    @Test
    fun planSkipsBrokenItemsButKeepsTheRest() {
        val plan = BackupCodec.plan(sample, LayoutIndex.bundled.toSet())
        assertEquals(listOf("user_pergamino"), plan.themes.map { it.id })
        assertEquals(listOf("latin"), plan.layouts.map { it.id })
        assertEquals(listOf(";sh"), plan.macros.map { it.trigger })
        assertEquals(4, plan.skipped.size) // tema incluido, klingon, latin roto, macro inválida
        assertEquals(7f, plan.settings.keyGapDp)
    }

    @Test
    fun rejectsForeignOrNewerFiles() {
        val foreign = BackupCodec.decode("""{"format":"otra-app","version":1}""")
        assertTrue((foreign as Outcome.Failure).error is AppError.Validation)
        val newer = BackupCodec.decode("""{"format":"polyznasilovante-backup","version":99}""")
        assertTrue((newer as Outcome.Failure).error.message.contains("más nueva"))
        assertTrue(BackupCodec.decode("no es json") is Outcome.Failure)
    }
}
