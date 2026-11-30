package com.polyznasilovante.core.data.repository

import com.polyznasilovante.core.data.db.AppMemoryDao
import com.polyznasilovante.core.data.db.AppMemoryEntity
import com.polyznasilovante.core.data.util.Clock
import com.polyznasilovante.core.model.result.Outcome
import com.polyznasilovante.core.model.settings.KeyboardSettings
import com.polyznasilovante.core.model.tab.KeyboardTab
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppMemoryRepositoryTest {

    private class FakeSettings(initial: KeyboardSettings = KeyboardSettings()) : SettingsRepository {
        val state = MutableStateFlow(initial)
        override val settings: Flow<KeyboardSettings> = state
        override suspend fun update(transform: (KeyboardSettings) -> KeyboardSettings): Outcome<KeyboardSettings> {
            state.value = transform(state.value).sanitized()
            return Outcome.Success(state.value)
        }
        override suspend fun reset(): Outcome<KeyboardSettings> = update { KeyboardSettings() }
    }

    private class FakeDao : AppMemoryDao() {
        val rows = MutableStateFlow<Map<String, AppMemoryEntity>>(emptyMap())
        override suspend fun find(packageName: String) = rows.value[packageName]
        override fun observeAll(): Flow<List<AppMemoryEntity>> = rows.map { it.values.toList() }
        override suspend fun upsert(entity: AppMemoryEntity) { rows.value = rows.value + (entity.packageName to entity) }
        override suspend fun delete(packageName: String) { rows.value = rows.value - packageName }
        override suspend fun clearAll() { rows.value = emptyMap() }
    }

    private val dao = FakeDao()
    private val settings = FakeSettings()
    private val repo = RoomAppMemoryRepository(dao, settings, Clock { 1_000L })

    @Test
    fun remembersLetterTabsPerApp() = runTest {
        repo.remember("org.telegram", KeyboardTab.CYRILLIC)
        repo.remember("com.whatsapp", KeyboardTab.GREEK)
        assertEquals(KeyboardTab.CYRILLIC, repo.recall("org.telegram"))
        assertEquals(KeyboardTab.GREEK, repo.recall("com.whatsapp"))
        assertNull(repo.recall("com.unknown"))
    }

    @Test
    fun ignoresNonLetterTabsAndMissingPackage() = runTest {
        repo.remember("com.app", KeyboardTab.EMOJI)
        repo.remember(null, KeyboardTab.LATIN)
        repo.remember("  ", KeyboardTab.LATIN)
        assertTrue(dao.rows.value.isEmpty())
        assertNull(repo.recall(null))
    }

    @Test
    fun turningOffStopsReadingWritingAndWipesData() = runTest {
        repo.remember("org.telegram", KeyboardTab.CYRILLIC)
        assertTrue(repo.setEnabled(false) is Outcome.Success)

        assertEquals(false, settings.state.value.perAppMemoryEnabled)
        assertTrue(dao.rows.value.isEmpty())
        repo.remember("org.telegram", KeyboardTab.GEORGIAN)
        assertTrue(dao.rows.value.isEmpty())
        assertNull(repo.recall("org.telegram"))

        repo.setEnabled(true)
        repo.remember("org.telegram", KeyboardTab.GEORGIAN)
        assertEquals(KeyboardTab.GEORGIAN, repo.recall("org.telegram"))
    }
}
