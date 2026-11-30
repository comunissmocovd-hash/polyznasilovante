package com.polyznasilovante.core.data.repository

import com.polyznasilovante.core.data.db.AppMemoryDao
import com.polyznasilovante.core.data.db.AppMemoryEntity
import com.polyznasilovante.core.data.db.ClipDao
import com.polyznasilovante.core.data.db.MacroDao
import com.polyznasilovante.core.data.db.MacroEntity
import com.polyznasilovante.core.data.db.RecentDao
import com.polyznasilovante.core.data.policy.ClipboardPolicy
import com.polyznasilovante.core.data.policy.MacroPolicy
import com.polyznasilovante.core.data.policy.RecentsPolicy
import com.polyznasilovante.core.data.util.Clock
import com.polyznasilovante.core.model.content.AppTabMemory
import com.polyznasilovante.core.model.content.ClipItem
import com.polyznasilovante.core.model.content.RecentItem
import com.polyznasilovante.core.model.content.RecentPanel
import com.polyznasilovante.core.model.content.TextMacro
import com.polyznasilovante.core.model.result.AppError
import com.polyznasilovante.core.model.result.Outcome
import com.polyznasilovante.core.model.result.flatMap
import com.polyznasilovante.core.model.result.getOrNull
import com.polyznasilovante.core.model.result.map
import com.polyznasilovante.core.model.tab.KeyboardTab
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

// ───────────────────────────── Recientes ─────────────────────────────

interface RecentsRepository {
    fun observe(panel: RecentPanel): Flow<List<RecentItem>>
    suspend fun record(panel: RecentPanel, value: String): Outcome<Unit>
    suspend fun remove(panel: RecentPanel, value: String): Outcome<Unit>
    suspend fun clear(panel: RecentPanel): Outcome<Unit>
}

@Singleton
class RoomRecentsRepository @Inject constructor(
    private val dao: RecentDao,
    private val settings: SettingsRepository,
    private val clock: Clock,
) : RecentsRepository {

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observe(panel: RecentPanel): Flow<List<RecentItem>> =
        settings.settings.map { it.recentsLimit }.distinctUntilChanged()
            .flatMapLatest { limit -> dao.observe(panel, limit) }
            .map { rows -> rows.map { it.toModel() } }
            .catch { emit(emptyList()) }

    override suspend fun record(panel: RecentPanel, value: String): Outcome<Unit> {
        if (!RecentsPolicy.shouldRecord(value)) return Outcome.Success(Unit)
        val limit = settings.settings.first().recentsLimit
        return storageOutcome { dao.record(panel, value, clock.nowMillis(), limit) }
    }

    override suspend fun remove(panel: RecentPanel, value: String) = storageOutcome { dao.delete(panel, value) }

    override suspend fun clear(panel: RecentPanel) = storageOutcome { dao.clear(panel) }
}

// ───────────────────────────── Portapapeles ─────────────────────────────

interface ClipboardRepository {
    /** Fijados primero y después del más nuevo al más viejo. */
    val items: Flow<List<ClipItem>>

    /** `true` si se guardó; `false` si se ignoró (historial apagado, texto sensible o vacío). */
    suspend fun add(text: String?, isSensitive: Boolean): Outcome<Boolean>
    suspend fun setPinned(id: Long, pinned: Boolean): Outcome<Unit>
    suspend fun delete(id: Long): Outcome<Unit>
    suspend fun clearUnpinned(): Outcome<Unit>
    suspend fun clearAll(): Outcome<Unit>
}

@Singleton
class RoomClipboardRepository @Inject constructor(
    private val dao: ClipDao,
    private val settings: SettingsRepository,
    private val clock: Clock,
) : ClipboardRepository {

    override val items: Flow<List<ClipItem>> = dao.observeAll()
        .map { rows -> rows.map { it.toModel() } }
        .catch { emit(emptyList()) }

    override suspend fun add(text: String?, isSensitive: Boolean): Outcome<Boolean> {
        val current = settings.settings.first()
        val accepted = ClipboardPolicy.acceptOrNull(text, current.clipboardHistoryEnabled, isSensitive)
            ?: return Outcome.Success(false)
        return storageOutcome {
            dao.add(accepted, clock.nowMillis(), current.clipboardHistoryLimit)
            true
        }
    }

    override suspend fun setPinned(id: Long, pinned: Boolean): Outcome<Unit> =
        storageOutcome { dao.setPinned(id, pinned) }.flatMap { changed ->
            if (changed > 0) Outcome.Success(Unit) else Outcome.Failure(AppError.NotFound("elemento del portapapeles $id"))
        }

    override suspend fun delete(id: Long): Outcome<Unit> = storageOutcome { dao.delete(id) }.map { }

    override suspend fun clearUnpinned(): Outcome<Unit> = storageOutcome { dao.clearUnpinned() }

    override suspend fun clearAll(): Outcome<Unit> = storageOutcome { dao.clearAll() }
}

// ───────────────────────────── Macros ─────────────────────────────

interface MacroRepository {
    val macros: Flow<List<TextMacro>>
    suspend fun save(macro: TextMacro): Outcome<TextMacro>
    suspend fun delete(trigger: String): Outcome<Unit>
}

@Singleton
class RoomMacroRepository @Inject constructor(
    private val dao: MacroDao,
) : MacroRepository {

    override val macros: Flow<List<TextMacro>> = dao.observeAll()
        .map { rows -> rows.map { it.toModel() } }
        .catch { emit(emptyList()) }

    override suspend fun save(macro: TextMacro): Outcome<TextMacro> =
        MacroPolicy.validate(macro).flatMap { valid ->
            storageOutcome {
                dao.upsert(MacroEntity.from(valid))
                valid
            }
        }

    override suspend fun delete(trigger: String): Outcome<Unit> = storageOutcome { dao.delete(trigger) }.map { }
}

// ───────────────────────────── Memoria por app ─────────────────────────────

/**
 * Recuerda la última pestaña de letras usada en cada app.
 * Respeta siempre [com.polyznasilovante.core.model.settings.KeyboardSettings.perAppMemoryEnabled]:
 * con la opción apagada no lee ni escribe nada, y al apagarla se borra lo guardado.
 */
interface AppMemoryRepository {
    val enabled: Flow<Boolean>
    val entries: Flow<List<AppTabMemory>>

    suspend fun remember(packageName: String?, tab: KeyboardTab): Outcome<Unit>

    /** Pestaña recordada, o `null` si no hay, la opción está apagada o hubo un error. */
    suspend fun recall(packageName: String?): KeyboardTab?

    suspend fun setEnabled(enabled: Boolean): Outcome<Unit>
    suspend fun forget(packageName: String): Outcome<Unit>
    suspend fun clearAll(): Outcome<Unit>
}

@Singleton
class RoomAppMemoryRepository @Inject constructor(
    private val dao: AppMemoryDao,
    private val settings: SettingsRepository,
    private val clock: Clock,
) : AppMemoryRepository {

    override val enabled: Flow<Boolean> = settings.settings.map { it.perAppMemoryEnabled }.distinctUntilChanged()

    override val entries: Flow<List<AppTabMemory>> = dao.observeAll()
        .map { rows -> rows.map { it.toModel() } }
        .catch { emit(emptyList()) }

    override suspend fun remember(packageName: String?, tab: KeyboardTab): Outcome<Unit> {
        if (packageName.isNullOrBlank() || !tab.isLetters || !enabled.first()) return Outcome.Success(Unit)
        return storageOutcome { dao.upsert(AppMemoryEntity(packageName, tab, clock.nowMillis())) }
    }

    override suspend fun recall(packageName: String?): KeyboardTab? {
        if (packageName.isNullOrBlank() || !enabled.first()) return null
        return storageOutcome { dao.find(packageName)?.tab }.getOrNull()
    }

    override suspend fun setEnabled(enabled: Boolean): Outcome<Unit> =
        settings.update { it.copy(perAppMemoryEnabled = enabled) }
            .flatMap { if (!enabled) clearAll() else Outcome.Success(Unit) }

    override suspend fun forget(packageName: String): Outcome<Unit> = storageOutcome { dao.delete(packageName) }

    override suspend fun clearAll(): Outcome<Unit> = storageOutcome { dao.clearAll() }
}
