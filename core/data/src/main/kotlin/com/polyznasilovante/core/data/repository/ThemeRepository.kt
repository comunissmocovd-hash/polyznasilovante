package com.polyznasilovante.core.data.repository

import androidx.datastore.core.DataStore
import com.polyznasilovante.core.data.datastore.CustomThemes
import com.polyznasilovante.core.data.policy.ThemePolicy
import com.polyznasilovante.core.model.result.AppError
import com.polyznasilovante.core.model.result.Outcome
import com.polyznasilovante.core.model.result.flatMap
import com.polyznasilovante.core.model.result.map
import com.polyznasilovante.core.model.serialization.PolyJson
import com.polyznasilovante.core.model.theme.BuiltInThemes
import com.polyznasilovante.core.model.theme.KeyboardTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

interface ThemeRepository {
    /** Incluidos primero, luego los del usuario. */
    val themes: Flow<List<KeyboardTheme>>

    /** El tema elegido; si se borró o no existe, el dinámico. */
    val activeTheme: Flow<KeyboardTheme>

    suspend fun select(id: String): Outcome<Unit>
    suspend fun save(theme: KeyboardTheme): Outcome<KeyboardTheme>
    suspend fun delete(id: String): Outcome<Unit>
    suspend fun exportJson(id: String): Outcome<String>
    suspend fun importJson(json: String): Outcome<KeyboardTheme>
}

@Singleton
class DataStoreThemeRepository @Inject constructor(
    private val store: DataStore<CustomThemes>,
    private val settingsRepository: SettingsRepository,
) : ThemeRepository {

    private val builtInIds = BuiltInThemes.all.map { it.id }.toSet()

    private val custom: Flow<List<KeyboardTheme>> = store.data
        .map { it.themes }
        .catch { cause -> if (cause is IOException) emit(emptyList()) else throw cause }

    override val themes: Flow<List<KeyboardTheme>> = custom.map { BuiltInThemes.all + it }

    override val activeTheme: Flow<KeyboardTheme> =
        combine(themes, settingsRepository.settings.map { it.themeId }) { all, id ->
            all.firstOrNull { it.id == id } ?: BuiltInThemes.Dynamic
        }.distinctUntilChanged()

    override suspend fun select(id: String): Outcome<Unit> {
        if (themes.first().none { it.id == id }) return Outcome.Failure(AppError.NotFound("tema «$id»"))
        return settingsRepository.update { it.copy(themeId = id) }.map { }
    }

    override suspend fun save(theme: KeyboardTheme): Outcome<KeyboardTheme> {
        val otherIds = custom.first().map { it.id }.filterNot { it == theme.id }.toSet()
        return ThemePolicy.prepareForSave(theme, builtInIds, otherIds).flatMap { prepared ->
            storageOutcome {
                store.updateData { current ->
                    val others = current.themes.filterNot { it.id == prepared.id }
                    CustomThemes(others + prepared)
                }
                prepared
            }
        }
    }

    override suspend fun delete(id: String): Outcome<Unit> {
        if (id in builtInIds) {
            return Outcome.Failure(AppError.Validation("tema", listOf("los temas incluidos no se pueden borrar")))
        }
        return storageOutcome {
            store.updateData { current -> CustomThemes(current.themes.filterNot { it.id == id }) }
        }.flatMap {
            // Si era el activo, vuelve al dinámico.
            settingsRepository.update { s -> if (s.themeId == id) s.copy(themeId = BuiltInThemes.Dynamic.id) else s }
        }.map { }
    }

    override suspend fun exportJson(id: String): Outcome<String> {
        val theme = themes.first().firstOrNull { it.id == id }
            ?: return Outcome.Failure(AppError.NotFound("tema «$id»"))
        return PolyJson.encode(KeyboardTheme.serializer(), theme.copy(isBuiltIn = false), pretty = true)
    }

    override suspend fun importJson(json: String): Outcome<KeyboardTheme> =
        PolyJson.decode(KeyboardTheme.serializer(), json, "tema importado").flatMap { save(it) }
}
