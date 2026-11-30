package com.polyznasilovante.core.data.repository

import androidx.datastore.core.DataStore
import com.polyznasilovante.core.model.result.AppError
import com.polyznasilovante.core.model.result.Outcome
import com.polyznasilovante.core.model.result.outcomeOf
import com.polyznasilovante.core.model.settings.KeyboardSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

interface SettingsRepository {
    /** Siempre emite unos ajustes válidos; ante un fallo de disco emite los valores por defecto. */
    val settings: Flow<KeyboardSettings>

    suspend fun update(transform: (KeyboardSettings) -> KeyboardSettings): Outcome<KeyboardSettings>

    suspend fun reset(): Outcome<KeyboardSettings>
}

/** Convierte cualquier fallo de almacenamiento en [AppError.Io]. */
internal inline fun <T> storageOutcome(block: () -> T): Outcome<T> =
    outcomeOf(mapError = { AppError.Io(it.message ?: it::class.simpleName.orEmpty()) }, block = block)

@Singleton
class DataStoreSettingsRepository @Inject constructor(
    private val store: DataStore<KeyboardSettings>,
) : SettingsRepository {

    override val settings: Flow<KeyboardSettings> = store.data
        .map { it.sanitized() }
        .catch { cause -> if (cause is IOException) emit(KeyboardSettings()) else throw cause }
        .distinctUntilChanged()

    override suspend fun update(transform: (KeyboardSettings) -> KeyboardSettings): Outcome<KeyboardSettings> =
        storageOutcome { store.updateData { current -> transform(current).sanitized() } }

    override suspend fun reset(): Outcome<KeyboardSettings> =
        storageOutcome { store.updateData { KeyboardSettings() } }
}
