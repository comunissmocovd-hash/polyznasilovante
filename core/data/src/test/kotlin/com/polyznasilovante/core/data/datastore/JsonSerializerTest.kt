package com.polyznasilovante.core.data.datastore

import androidx.datastore.core.CorruptionException
import com.polyznasilovante.core.model.settings.KeyboardSettings
import com.polyznasilovante.core.model.theme.BuiltInThemes
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

class JsonSerializerTest {

    @Test
    fun settingsRoundTripAndSanitize() = runTest {
        val out = ByteArrayOutputStream()
        SettingsSerializer.writeTo(KeyboardSettings(keyGapDp = 99f, perAppMemoryEnabled = false), out)
        val back = SettingsSerializer.readFrom(ByteArrayInputStream(out.toByteArray()))
        assertEquals(12f, back.keyGapDp) // recortado al máximo
        assertFalse(back.perAppMemoryEnabled)
    }

    @Test
    fun corruptFileThrowsCorruptionSoTheHandlerCanReplaceIt() = runTest {
        try {
            SettingsSerializer.readFrom(ByteArrayInputStream("{roto".encodeToByteArray()))
            fail("debería lanzar CorruptionException")
        } catch (expected: CorruptionException) {
            // El ReplaceFileCorruptionHandler del módulo DI devolverá los valores por defecto.
        }
    }

    @Test
    fun customThemesAreNeverMarkedBuiltInAndHaveNoDuplicates() = runTest {
        val out = ByteArrayOutputStream()
        val sneaky = BuiltInThemes.Midnight.copy(id = "user_x", isBuiltIn = true)
        CustomThemesSerializer.writeTo(CustomThemes(listOf(sneaky, sneaky)), out)
        val back = CustomThemesSerializer.readFrom(ByteArrayInputStream(out.toByteArray()))
        assertEquals(1, back.themes.size)
        assertFalse(back.themes.single().isBuiltIn)
    }
}
