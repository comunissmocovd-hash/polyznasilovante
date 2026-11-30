package com.polyznasilovante.core.data.backup

import com.polyznasilovante.core.data.policy.ThemePolicy
import com.polyznasilovante.core.data.repository.DefaultBackupRepository
import com.polyznasilovante.core.data.repository.LayoutRepository
import com.polyznasilovante.core.data.repository.MacroRepository
import com.polyznasilovante.core.data.repository.SettingsRepository
import com.polyznasilovante.core.data.repository.ThemeRepository
import com.polyznasilovante.core.data.util.Clock
import com.polyznasilovante.core.layouts.LayoutLoader
import com.polyznasilovante.core.layouts.LoadedLayout
import com.polyznasilovante.core.model.content.TextMacro
import com.polyznasilovante.core.model.layout.CharKey
import com.polyznasilovante.core.model.layout.KeyboardLayout
import com.polyznasilovante.core.model.result.Outcome
import com.polyznasilovante.core.model.result.flatMap
import com.polyznasilovante.core.model.settings.KeyboardSettings
import com.polyznasilovante.core.model.theme.BuiltInThemes
import com.polyznasilovante.core.model.theme.KeyboardTheme
import com.polyznasilovante.core.model.theme.duplicate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Un «dispositivo» en memoria con los cuatro repositorios que toca la copia. */
private class Device {
    val settingsState = MutableStateFlow(KeyboardSettings())
    val custom = MutableStateFlow<List<KeyboardTheme>>(emptyList())
    val userLayouts = MutableStateFlow<Map<String, KeyboardLayout>>(emptyMap())
    val macroState = MutableStateFlow<List<TextMacro>>(emptyList())
    private val loader = LayoutLoader()

    val settings = object : SettingsRepository {
        override val settings: Flow<KeyboardSettings> = settingsState
        override suspend fun update(transform: (KeyboardSettings) -> KeyboardSettings): Outcome<KeyboardSettings> {
            settingsState.value = transform(settingsState.value).sanitized(); return Outcome.Success(settingsState.value)
        }
        override suspend fun reset() = update { KeyboardSettings() }
    }
    val themes = object : ThemeRepository {
        override val themes: Flow<List<KeyboardTheme>> = custom.map { BuiltInThemes.all + it }
        override val activeTheme: Flow<KeyboardTheme> = flowOf(BuiltInThemes.Dynamic)
        override suspend fun select(id: String) = Outcome.Success(Unit)
        override suspend fun save(theme: KeyboardTheme): Outcome<KeyboardTheme> =
            ThemePolicy.prepareForSave(theme, BuiltInThemes.all.map { it.id }.toSet(), custom.value.map { it.id }.filterNot { it == theme.id }.toSet())
                .flatMap { prepared -> custom.value = custom.value.filterNot { it.id == prepared.id } + prepared; Outcome.Success(prepared) }
        override suspend fun delete(id: String) = Outcome.Success(Unit)
        override suspend fun exportJson(id: String) = Outcome.Success("")
        override suspend fun importJson(json: String): Outcome<KeyboardTheme> = Outcome.Success(BuiltInThemes.Dynamic)
    }
    val layouts = object : LayoutRepository {
        override fun observe(id: String): Flow<LoadedLayout> = userLayouts.map { m -> m[id]?.let { LoadedLayout(it) } ?: loader.loadOrFallback(id) }
        override suspend fun bundled(id: String) = loader.loadOrFallback(id)
        override val customizedIds: Flow<Set<String>> = userLayouts.map { it.keys }
        override suspend fun saveUserLayout(layout: KeyboardLayout): Outcome<KeyboardLayout> { userLayouts.value = userLayouts.value + (layout.id to layout); return Outcome.Success(layout) }
        override suspend fun resetUserLayout(id: String) = Outcome.Success(Unit)
    }
    val macros = object : MacroRepository {
        override val macros: Flow<List<TextMacro>> = macroState
        override suspend fun save(macro: TextMacro): Outcome<TextMacro> { macroState.value = macroState.value.filterNot { it.trigger == macro.trigger } + macro; return Outcome.Success(macro) }
        override suspend fun delete(trigger: String) = Outcome.Success(Unit)
    }
    val backup = DefaultBackupRepository(settings, themes, layouts, macros, Clock { 42L })
}

class BackupRepositoryTest {

    @Test
    fun exportThenImportOnAnotherDevice() = runTest {
        val phone = Device()
        val saved = (phone.themes.save(BuiltInThemes.Byzantium.duplicate("Mi Bizancio")) as Outcome.Success).value
        phone.settings.update { it.copy(themeId = saved.id, keyGapDp = 9f) }
        val latin = (LayoutLoader().load("latin") as Outcome.Success).value
        val edited = latin.copy(rows = latin.rows.mapIndexed { i, r -> if (i == 0) r.copy(keys = listOf(CharKey(text = "ж")) + r.keys.drop(1)) else r })
        phone.layouts.saveUserLayout(edited)
        phone.macros.save(TextMacro(";zh", "ʒ"))

        val json = (phone.backup.export() as Outcome.Success).value

        // El tablet ya tiene un tema con el mismo id: se renombra y el tema activo se remapea.
        val tablet = Device()
        tablet.custom.value = listOf(BuiltInThemes.Paper.copy(id = saved.id, name = "Otro", isBuiltIn = false))
        val report = (tablet.backup.import(json) as Outcome.Success).value

        assertEquals(1, report.themes)
        assertEquals(1, report.layouts)
        assertEquals(1, report.macros)
        assertTrue(report.skipped.isEmpty())
        assertEquals(9f, tablet.settingsState.value.keyGapDp)
        val active = tablet.custom.value.first { it.id == tablet.settingsState.value.themeId }
        assertEquals("Mi Bizancio", active.name)
        assertEquals("ж", (tablet.userLayouts.value.getValue("latin").rows[0].keys[0] as CharKey).text)
        assertEquals("ʒ", tablet.macroState.value.single().expansion)
    }
}
